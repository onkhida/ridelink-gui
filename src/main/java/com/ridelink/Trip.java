package com.ridelink;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Trip {
    private String id;
    private Driver driver;
    private List<Rider> passengers;
    private int passengerCount;
    private Location origin;
    private Location destination;
    private LocalDateTime departureTime;
    private double tripDistanceKm;
    private String tripStatus;

    public Trip(String id, Driver driver, Location origin, Location destination, LocalDateTime departureTime,
            double tripDistanceKm) {
        this.id = id;
        this.driver = driver;
        this.origin = origin;
        this.destination = destination;
        this.departureTime = departureTime;
        this.tripDistanceKm = tripDistanceKm;
        this.passengers = new ArrayList<>();
        this.passengerCount = 0;
        this.tripStatus = "OPEN";
    }

    public String getId() {
        return id;
    }

    public Driver getDriver() {
        return driver;
    }

    public List<Rider> getPassengers() {
        return passengers;
    }

    public int getPassengerCount() {
        return passengerCount;
    }

    public Location getOrigin() {
        return origin;
    }

    public Location getDestination() {
        return destination;
    }

    public LocalDateTime getDepartureTime() {
        return departureTime;
    }

    public double getTripDistanceKm() {
        return tripDistanceKm;
    }

    public String getTripStatus() {
        return tripStatus;
    }

    public boolean addPassenger(Rider r) {
        if (passengerCount < driver.getCarCapacity()) {
            passengers.add(r);
            passengerCount++;
            return true;
        }
        return false;
    }

    public boolean removePassenger(Rider r) {
        boolean removed = passengers.remove(r);
        if (removed) {
            passengerCount = Math.max(0, passengerCount - 1);
        }
        return removed;
    }

    public boolean hasPassenger(Rider r) {
        return passengers.contains(r);
    }

    public void startTrip() {
        tripStatus = "IN_PROGRESS";
    }

    public void completeTrip() {
        tripStatus = "COMPLETED";
    }

    public double calculateFarePerPerson() {
        if (passengerCount == 0)
            return 0.0;
        double base = 1.2 * tripDistanceKm; // simple rate
        return base / (passengerCount + 1); // include driver? assume split among all occupants
    }

    public double calculateEmissionsSaved() {
        // very simple placeholder: saved = distance * 0.2 * passengers
        return tripDistanceKm * 0.2 * passengerCount;
    }

    @Override
    public String toString() {
        return String.format("Trip[%s %s -> %s at %s, dist=%.2fkm, seats=%d/%d]",
                id, origin.getName(), destination.getName(), departureTime.toString(), tripDistanceKm, passengerCount,
                driver.getCarCapacity());
    }
}
