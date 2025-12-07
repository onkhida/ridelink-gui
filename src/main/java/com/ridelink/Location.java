package com.ridelink;

public class Location {
    private String name;
    private double latitude;
    private double longitude;
    private String zone;
    private double safetyRating;

    public Location(String name, double latitude, double longitude, String zone) {
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
        this.zone = zone;
        this.safetyRating = 0.0;
    }

    public String getName() {
        return name;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public String getZone() {
        return zone;
    }

    public double getSafetyRating() {
        return safetyRating;
    }

    public double distanceTo(Location other) {
        double dx = this.latitude - other.latitude;
        double dy = this.longitude - other.longitude;
        return Math.sqrt(dx * dx + dy * dy);
    }

    @Override
    public String toString() {
        return String.format("%s(%.4f,%.4f)", name, latitude, longitude);
    }
}
