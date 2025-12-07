package com.ridelink;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class RideLinkMatcher {
    private List<Trip> availableTrips;
    private List<User> allUsers;
    private double systemTotalEmissionsSaved;

    public RideLinkMatcher() {
        availableTrips = new ArrayList<>();
        allUsers = new ArrayList<>();
        systemTotalEmissionsSaved = 0.0;
    }

    public void registerUser(User u) {
        allUsers.add(u);
    }

    public Trip postTrip(Trip t) {
        availableTrips.add(t);
        return t;
    }

    public List<Trip> findMatches(Location origin, Location destination, double maxDistanceDeltaKm) {
        return availableTrips.stream()
                .filter(t -> t.getOrigin().distanceTo(origin) <= maxDistanceDeltaKm)
                .filter(t -> t.getDestination().distanceTo(destination) <= maxDistanceDeltaKm)
                .collect(Collectors.toList());
    }

    public String getSystemImpactReport() {
        return String.format("Trips=%d, Users=%d, CO2Saved=%.2fkg", availableTrips.size(), allUsers.size(),
                systemTotalEmissionsSaved);
    }

    public void addEmissionsSaved(double e) {
        systemTotalEmissionsSaved += e;
    }

    // helper to remove a trip when completed or cancelled
    public boolean removeTrip(Trip t) {
        return availableTrips.remove(t);
    }

    // helper to create ids
    public static String newId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
