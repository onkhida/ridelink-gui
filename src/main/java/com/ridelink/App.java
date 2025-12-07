package com.ridelink;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.time.LocalDateTime;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.stream.Collectors;

public class App extends Application {

    private RideLinkMatcher matcher = new RideLinkMatcher();
    private ObservableList<Trip> tripObservable = FXCollections.observableArrayList();
    private ObservableList<Driver> driverObservable = FXCollections.observableArrayList();
    private ObservableList<Location> locationObservable = FXCollections.observableArrayList();

    // runtime's singular main user (only a Rider for now)
    private Rider mainUser = null;
    private Label mainUserLabel = new Label("No rider registered");

    // general event log
    private Queue<String> eventLog = new LinkedList<>();
    private ListView<String> eventListView = new ListView<>();

    // user-specific event log
    private Queue<String> userEventLog = new LinkedList<>();

    // reference to the trips ListView so background threads can refresh and
    // preserve selection
    private ListView<Trip> tripsListView;

    // main user current trip and completion timeline
    private Trip mainUserCurrentTrip = null;
    private Timeline mainTripTimeline = null;

    private Timeline npcTimeline;
    private Random rnd = new Random();

    @Override
    public void start(Stage stage) {
        seedDemoData();

        // Left: registration for main rider
        TextField nameFld = new TextField();
        nameFld.setPromptText("Full name");
        TextField contactFld = new TextField();
        contactFld.setPromptText("Contact info");
        TextField ageFld = new TextField();
        ageFld.setPromptText("Age");

        TextField paymentFld = new TextField();
        paymentFld.setPromptText("Payment method");

        Button createUserBtn = new Button("Create Rider");
        createUserBtn.setStyle("-fx-background-color: #2e7d32; -fx-text-fill: white;");

        VBox regForm = new VBox(8,
                new Label("Register (main rider)"),
                nameFld, contactFld, ageFld,
                new Label("Rider fields"), paymentFld,
                createUserBtn,
                new Separator(),
                new Label("Main rider"), mainUserLabel);
        regForm.setPadding(new Insets(10));
        regForm.setMaxWidth(300);
        regForm.setStyle(
                "-fx-background-color: #f1fbf6; -fx-border-color: #cfead3; -fx-border-radius: 6; -fx-background-radius: 6;");

        // Top: quick search for trips (origin / destination + search)
        ChoiceBox<Location> originSearchTop = new ChoiceBox<>(locationObservable);
        ChoiceBox<Location> destSearchTop = new ChoiceBox<>(locationObservable);

        // if the location observable has entries, preselect the first one
        if (!locationObservable.isEmpty()) {
            originSearchTop.setValue(locationObservable.get(0));
            destSearchTop.setValue(locationObservable.get(0));
        }
        Button searchBtn = new Button("Search");
        searchBtn.setStyle("-fx-background-color: #2e7d32; -fx-text-fill: white;");

        HBox topSearch = new HBox(8, new Label("Search trips:"), new Label("Origin"), originSearchTop,
                new Label("Destination"), destSearchTop, searchBtn);
        topSearch.setPadding(new Insets(8));
        topSearch.setAlignment(Pos.CENTER_LEFT);
        topSearch.setStyle(
                "-fx-background-color: #f4fff7; -fx-border-color: #e0f3e4; -fx-border-radius:6; -fx-background-radius:6;");

        // wire search action: show dialog of matching trips and offer to join
        searchBtn.setOnAction(ev -> {
            Location o = originSearchTop.getValue();
            Location d = destSearchTop.getValue();
            if (o == null || d == null) {
                alert("Search", "Select origin and destination");
                return;
            }
            List<Trip> found = matcher.findMatches(o, d, 0.8);
            if (found.isEmpty()) {
                alert("No matches", "No trips found for that route");
                return;
            }
            // choice dialog to pick a trip
            ChoiceDialog<Trip> dialog = new ChoiceDialog<>(found.get(0), found);
            dialog.setTitle("Matching trips");
            dialog.setHeaderText("Select a trip to view details and join");
            dialog.setContentText("Available trips:");
            dialog.showAndWait().ifPresent(selectedTrip -> {
                // highlight in list
                if (tripsListView != null) {
                    refreshTripsList(tripsListView);
                    tripsListView.getSelectionModel().select(selectedTrip);
                }
                // show confirmation to join
                if (mainUser == null) {
                    alert("No rider", "Create a rider first");
                    return;
                }
                if (mainUserCurrentTrip != null) {
                    alert("Busy", "You are already on a trip.");
                    return;
                }
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                confirm.setTitle("Join Trip");
                confirm.setHeaderText(null);
                confirm.setContentText("Join selected trip from " + selectedTrip.getOrigin().getName() + " to "
                        + selectedTrip.getDestination().getName() + "?");
                confirm.showAndWait().ifPresent(resp -> {
                    if (resp == ButtonType.OK) {
                        boolean ok = selectedTrip.addPassenger(mainUser);
                        if (ok) {
                            matcher.addEmissionsSaved(selectedTrip.calculateEmissionsSaved());
                            mainUser.addDistance(selectedTrip.getTripDistanceKm());
                            mainUser.addMoneySaved(selectedTrip.calculateFarePerPerson());
                            pushUserEvent("You joined trip from " + selectedTrip.getOrigin().getName() + " to "
                                    + selectedTrip.getDestination().getName());
                            mainUserCurrentTrip = selectedTrip;
                            scheduleMainUserTripCompletion(selectedTrip);
                            refreshTripsList(tripsListView);
                        } else {
                            alert("Full", "Trip is full");
                        }
                    }
                });
            });
        });

        // Center: trips list + actions for main rider
        ListView<Trip> tripsList = new ListView<>(tripObservable);
        tripsList.setPrefWidth(520);
        // keep a reference for background tasks to update while preserving selection
        this.tripsListView = tripsList;
        refreshTripsList(tripsList);

        // Trip detail pane
        TextArea tripDetail = new TextArea();
        tripDetail.setEditable(false);
        tripDetail.setPrefRowCount(6);

        Button joinBtn = new Button("Join Trip");
        joinBtn.setStyle("-fx-background-color: #2e7d32; -fx-text-fill: white;");
        Button leaveBtn = new Button("Leave Trip");
        leaveBtn.setStyle("-fx-background-color: #b71c1c; -fx-text-fill: white;");

        joinBtn.setOnAction(ev -> {
            Trip t = tripsList.getSelectionModel().getSelectedItem();
            if (t == null) {
                alert("Select", "Select a trip first");
                return;
            }
            if (mainUser == null) {
                alert("No rider", "Create a rider first");
                return;
            }
            if (mainUserCurrentTrip != null) {
                alert("Busy", "You are already on a trip. Leave or wait until it completes.");
                return;
            }
            if (t.hasPassenger(mainUser)) {
                alert("Already on trip", "You are already a passenger on this trip");
                return;
            }
            boolean ok = t.addPassenger(mainUser);
            if (ok) {
                matcher.addEmissionsSaved(t.calculateEmissionsSaved());
                mainUser.addDistance(t.getTripDistanceKm());
                mainUser.addMoneySaved(t.calculateFarePerPerson());
                pushEvent("Rider " + mainUser.getName() + " joined trip " + t.getId());
                pushUserEvent(
                        "You joined trip from " + t.getOrigin().getName() + " to " + t.getDestination().getName());
                // set current trip and schedule completion
                mainUserCurrentTrip = t;
                scheduleMainUserTripCompletion(t);
            } else {
                alert("Full", "Trip is full");
            }
            refreshTripsList(tripsList);
        });

        leaveBtn.setOnAction(ev -> {
            Trip t = tripsList.getSelectionModel().getSelectedItem();
            if (t == null) {
                alert("Select", "Select a trip first");
                return;
            }
            if (mainUser == null) {
                alert("No rider", "Create a rider first");
                return;
            }
            if (!t.hasPassenger(mainUser)) {
                alert("Not on trip", "You are not a passenger on this trip");
                return;
            }
            boolean removed = t.removePassenger(mainUser);
            if (removed) {
                pushUserEvent("You left trip from " + t.getOrigin().getName() + " to " + t.getDestination().getName());
                pushEvent("Rider " + mainUser.getName() + " left trip " + t.getId());
            }
            // cancel scheduled completion if this was the main user's trip
            if (mainUserCurrentTrip != null && mainUserCurrentTrip.getId().equals(t.getId())) {
                if (mainTripTimeline != null)
                    mainTripTimeline.stop();
                mainTripTimeline = null;
                mainUserCurrentTrip = null;
            }
            refreshTripsList(tripsList);
        });

        tripsList.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV == null)
                tripDetail.setText("");
            else
                tripDetail.setText(newV.toString() + "\nPassengers:\n" +
                        newV.getPassengers().stream().map(Rider::toString).collect(Collectors.joining("\n")));
        });

        VBox centerBox = new VBox(10, tripsList, new HBox(8, joinBtn, leaveBtn), tripDetail);
        centerBox.setPadding(new Insets(10));

        // Right: simulation controls and event log
        eventListView.setPrefWidth(320);
        VBox rightBox = new VBox(8,
                new Label("Your events"),
                new Separator(), new Label("Recent user events"), eventListView);
        rightBox.setPadding(new Insets(10));
        rightBox.setStyle(
                "-fx-background-color: #f6fff8; -fx-border-color: #dff4df; -fx-border-radius: 6; -fx-background-radius: 6;");

        // Bottom: profile/stats
        VBox profile = new VBox(6);
        Label profileLabel = new Label("Profile");
        Label statsLbl = new Label("No stats yet");
        profile.getChildren().addAll(profileLabel, statsLbl);
        profile.setPadding(new Insets(10));
        profile.setStyle(
                "-fx-background-color: #ffffffaa; -fx-border-color: #cfead3; -fx-border-radius: 6; -fx-background-radius: 6;");

        HBox bottomBar = new HBox(10, profile);
        bottomBar.setAlignment(Pos.CENTER_LEFT);
        bottomBar.setPadding(new Insets(6));
        bottomBar.setStyle("-fx-background-color: linear-gradient(#e7f9ee,#c8f2d6);");

        // Layout
        BorderPane root = new BorderPane();
        // place the quick search at the top
        root.setTop(topSearch);
        root.setLeft(regForm);
        root.setCenter(centerBox);
        root.setRight(rightBox);
        root.setBottom(bottomBar);
        root.setPadding(new Insets(10));
        root.setStyle("-fx-background-color: linear-gradient(#f7fff7, #eafdf0);");

        Scene scene = new Scene(root, 1200, 700);
        stage.setTitle("RideLink — Carpooling Simulation (Riders only)");
        stage.setScene(scene);
        stage.show();

        // create user action
        createUserBtn.setOnAction(ev -> {
            String name = nameFld.getText().trim();
            if (name.isEmpty()) {
                alert("Invalid", "Name is required");
                return;
            }
            String id = RideLinkMatcher.newId();
            try {
                int age = Integer.parseInt(ageFld.getText().trim());
                Rider r = new Rider(id, name, contactFld.getText(), age, "-", paymentFld.getText());
                mainUser = r;
                matcher.registerUser(r);
                mainUserLabel.setText("Rider: " + r.getName());
                statsLbl.setText("Distance: 0.0 km | Money saved: 0.0");
                // record user joined event
                pushUserEvent("You joined RideLink");
            } catch (NumberFormatException nfe) {
                alert("Invalid number", "Please ensure age is a number");
            }
        });

        // auto-start NPC generator
        startNPCGenerator(stage);

        // update event list periodically (show only user events)
        Timeline uiUpdater = new Timeline(new KeyFrame(Duration.seconds(1), ev -> {
            eventListView.getItems().setAll(userEventLog);
            // update stats
            if (mainUser != null) {
                statsLbl.setText(String.format("Distance: %.2f km | Money saved: %.2f | Rating: %.2f",
                        mainUser.getTotalDistanceCommuted(), mainUser.getTotalMoneySaved(), mainUser.getRating()));
            }
            refreshTripsList(tripsList);
        }));
        uiUpdater.setCycleCount(Timeline.INDEFINITE);
        uiUpdater.play();

        // on close stop timelines
        stage.setOnCloseRequest(ev -> stopNPCGenerator());
    }

    private void stopNPCGenerator() {
        if (npcTimeline != null) {
            npcTimeline.stop();
            npcTimeline = null;
        }
        // also stop the context updater if you started it
        stopContextUpdater();
    }

    private void startNPCGenerator(Stage stage) {
        if (npcTimeline != null)
            return;
        int seconds = 10; // fixed rate for now
        npcTimeline = new Timeline(new KeyFrame(Duration.seconds(seconds), ev -> spawnNPCs()));
        npcTimeline.setCycleCount(Timeline.INDEFINITE);
        npcTimeline.play();

        // start a separate updater that mutates existing trips: join passengers and
        // complete trips
        startContextUpdater();
    }

    private Timeline contextUpdaterTimeline;

    private void startContextUpdater() {
        if (contextUpdaterTimeline != null)
            return;
        int seconds = 15; // update context every 15 seconds
        contextUpdaterTimeline = new Timeline(new KeyFrame(Duration.seconds(seconds), ev -> updateContext()));
        contextUpdaterTimeline.setCycleCount(Timeline.INDEFINITE);
        contextUpdaterTimeline.play();
    }

    private void stopContextUpdater() {
        if (contextUpdaterTimeline != null) {
            contextUpdaterTimeline.stop();
            contextUpdaterTimeline = null;
        }
    }

    private void updateContext() {
        // runs on FX thread because it's created as a Timeline KeyFrame
        // 1) Try to add NPC riders to some open trips
        for (int i = 0; i < 3; i++) { // attempt a few joins
            Trip t = pickRandomOpenTrip();
            if (t == null)
                break;
            // 40% chance an NPC rider will join
            if (rnd.nextDouble() < 0.4) {
                Rider r = randomRider();
                matcher.registerUser(r);
                if (t.addPassenger(r)) {
                    matcher.addEmissionsSaved(t.calculateEmissionsSaved());
                    pushEvent("NPC rider " + r.getName() + " joined trip " + t.getId());
                }
            }
        }

        // 2) Randomly complete some trips (simulate trip finishing)
        for (int i = 0; i < 2; i++) {
            Trip t = pickRandomTrip();
            if (t == null)
                break;
            // only complete that trip if it has at least one passenger or randomly with
            // small prob
            if (t.getPassengerCount() > 0 || rnd.nextDouble() < 0.25) {
                // mark completed
                t.completeTrip();
                matcher.removeTrip(t);
                pushEvent("Trip " + t.getId() + " completed and removed");
            }
        }

        // 3) Refresh UI
        refreshTripsList(tripsListView);
    }

    // pick a random trip from the displayed list that is OPEN and does NOT include
    // the main user
    private Trip pickRandomOpenTrip() {
        List<Trip> list = tripObservable.stream()
                .filter(t -> "OPEN".equals(t.getTripStatus()))
                .filter(t -> mainUser == null || !t.hasPassenger(mainUser))
                .collect(Collectors.toList());
        if (list.isEmpty())
            return null;
        return list.get(rnd.nextInt(list.size()));
    }

    // pick any random trip that does NOT include the main user
    private Trip pickRandomTrip() {
        List<Trip> list = tripObservable.stream()
                .filter(t -> mainUser == null || !t.hasPassenger(mainUser))
                .collect(Collectors.toList());
        if (list.isEmpty())
            return null;
        return list.get(rnd.nextInt(list.size()));
    }

    private void spawnNPCs() {
        int count = 1 + rnd.nextInt(3);
        for (int i = 0; i < count; i++) {
            // only create drivers and trips; riders are passive unless main user
            Driver d = randomDriver();
            matcher.registerUser(d);
            driverObservable.add(d);
            // post a trip
            Location o = randomLocation();
            Location dest = randomLocationDifferent(o);
            double dist = Math.max(1.0, o.distanceTo(dest) * 111);
            Trip t = new Trip(RideLinkMatcher.newId(), d, o, dest, LocalDateTime.now().plusMinutes(15), dist);
            // maybe add a passenger NPC
            if (rnd.nextDouble() < 0.5) {
                Rider r = randomRider();
                matcher.registerUser(r);
                if (t.addPassenger(r)) {
                    matcher.addEmissionsSaved(t.calculateEmissionsSaved());
                    pushEvent("NPC rider " + r.getName() + " joined trip " + t.getId());
                }
            }
            matcher.postTrip(t);
            pushEvent("NPC driver " + d.getName() + " posted trip " + t.getId());
        }
        Platform.runLater(() -> refreshTripsList(tripsListView));
    }

    // record an event only for main user timeline/history
    private void pushUserEvent(String s) {
        if (userEventLog.size() > 100)
            userEventLog.poll();
        userEventLog.add(LocalDateTime.now().toString() + " - " + s);
    }

    // schedule completion of a trip for main user depending on distance
    private void scheduleMainUserTripCompletion(Trip t) {
        // compute seconds proportional to distance, scaled down for simulation
        int seconds = Math.max(5, (int) Math.round(t.getTripDistanceKm() / 10.0));
        if (mainTripTimeline != null) {
            mainTripTimeline.stop();
            mainTripTimeline = null;
        }
        mainTripTimeline = new Timeline(new KeyFrame(Duration.seconds(seconds), ev -> {
            completeMainUserTrip(t);
        }));
        mainTripTimeline.setCycleCount(1);
        mainTripTimeline.play();
    }

    private void completeMainUserTrip(Trip t) {
        // mark completion: remove user if still on trip and record event
        if (mainUser != null && t.hasPassenger(mainUser)) {
            t.removePassenger(mainUser);
            pushUserEvent("You finished trip from " + t.getOrigin().getName() + " to " + t.getDestination().getName());
        }
        mainUserCurrentTrip = null;
        if (mainTripTimeline != null) {
            mainTripTimeline.stop();
            mainTripTimeline = null;
        }
    }

    private void pushEvent(String s) {
        if (eventLog.size() > 50)
            eventLog.poll();
        eventLog.add(LocalDateTime.now().toString() + " - " + s);
    }

    private Driver randomDriver() {
        String name = randomName();
        return new Driver(RideLinkMatcher.newId(), name, name.toLowerCase().replaceAll(" ", "") + "@npc.test",
                25 + rnd.nextInt(30), "-",
                randomCar(), randomPlate(), 2 + rnd.nextInt(3), 1 + rnd.nextInt(10));
    }

    private Rider randomRider() {
        String name = randomName();
        return new Rider(RideLinkMatcher.newId(), name, name.toLowerCase().replaceAll(" ", "") + "@npc.test",
                18 + rnd.nextInt(40), "-", "card");
    }

    private String randomName() {
        String[] names = { "Kwame Mensah", "Ama Serwaa", "Kofi Boateng", "Efua Agyemang", "Yaw Opoku", "Nana Akua",
                "Kojo Asante", "Adwoa Baah" };
        return names[rnd.nextInt(names.length)];
    }

    private String randomCar() {
        String[] cars = { "Toyota Prius", "Honda Civic", "Nissan Almera", "Kia Picanto", "Hyundai Accent" };
        return cars[rnd.nextInt(cars.length)];
    }

    private String randomPlate() {
        return "GHA-" + (100 + rnd.nextInt(900));
    }

    private Location randomLocation() {
        return locationObservable.get(rnd.nextInt(locationObservable.size()));
    }

    private Location randomLocationDifferent(Location l) {
        Location pick = l;
        while (pick == l)
            pick = randomLocation();
        return pick;
    }

    private void refreshTripsList(ListView<Trip> tripsList) {
        // preserve selection across refreshes
        String selectedId = null;
        Trip selected = tripsList.getSelectionModel().getSelectedItem();
        if (selected != null)
            selectedId = selected.getId();

        // show all posted trips
        tripObservable.setAll(
                matcher.findMatches(new Location("ANY", 0, 0, ""), new Location("ANY", 0, 0, ""), Double.MAX_VALUE)
                        .stream().collect(Collectors.toList()));

        // restore selection if possible
        if (selectedId != null) {
            for (Trip t : tripObservable) {
                if (selectedId.equals(t.getId())) {
                    tripsList.getSelectionModel().select(t);
                    break;
                }
            }
        }
    }

    private void alert(String title, String message) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(message);
        a.showAndWait();
    }

    private void seedDemoData() {
        // Ghana locations (approximate coords)
        Location accra = new Location("Accra", 5.6037, -0.1870, "Greater Accra");
        Location kumasi = new Location("Kumasi", 6.6885, -1.6244, "Ashanti");
        Location tamale = new Location("Tamale", 9.4008, -0.8393, "Northern");
        Location takoradi = new Location("Takoradi", 4.8833, -1.7600, "Western");
        Location capeCoast = new Location("Cape Coast", 5.1053, -1.2466, "Central");
        Location koforidua = new Location("Koforidua", 6.0941, -0.2599, "Eastern");
        Location ho = new Location("Ho", 6.6111, 0.4687, "Volta");
        Location sunyani = new Location("Sunyani", 7.3386, -2.3266, "Bono");
        locationObservable.addAll(accra, kumasi, tamale, takoradi, capeCoast, koforidua, ho, sunyani);

        // sample drivers
        Driver d1 = new Driver(RideLinkMatcher.newId(), "Alice Green", "alice@example.com", 32, "F",
                "Toyota Prius", "ABC-123", 3, 5);
        Driver d2 = new Driver(RideLinkMatcher.newId(), "Bob Stone", "bob@example.com", 40, "M",
                "Honda Civic", "XYZ-789", 2, 7);
        matcher.registerUser(d1);
        matcher.registerUser(d2);
        driverObservable.addAll(d1, d2);

        // sample riders
        Rider r1 = new Rider(RideLinkMatcher.newId(), "Charlie", "charlie@example.com", 28, "M", "card");
        Rider r2 = new Rider(RideLinkMatcher.newId(), "Diana", "diana@example.com", 24, "F", "cash");
        matcher.registerUser(r1);
        matcher.registerUser(r2);

        // sample trips
        Trip t1 = new Trip(RideLinkMatcher.newId(), d1, accra, kumasi, LocalDateTime.now().plusHours(1), 250.0);
        t1.addPassenger(r1);
        matcher.postTrip(t1);
        Trip t2 = new Trip(RideLinkMatcher.newId(), d2, kumasi, takoradi, LocalDateTime.now().plusHours(2), 180.0);
        t2.addPassenger(r2);
        matcher.postTrip(t2);

        tripObservable.setAll(t1, t2);
    }

    public static void main(String[] args) {
        launch();
    }

}