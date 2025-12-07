package com.ridelink;

public class Rider extends User {
    private String preferredPaymentMethod;
    private double totalMoneySaved;
    private double totalDistanceCommuted;

    public Rider(String id, String name, String contactInfo, int age, String gender, String preferredPaymentMethod) {
        super(id, name, contactInfo, age, gender);
        this.preferredPaymentMethod = preferredPaymentMethod;
        this.totalMoneySaved = 0.0;
        this.totalDistanceCommuted = 0.0;
    }

    public String getPreferredPaymentMethod() {
        return preferredPaymentMethod;
    }

    public double getTotalMoneySaved() {
        return totalMoneySaved;
    }

    public double getTotalDistanceCommuted() {
        return totalDistanceCommuted;
    }

    public void addMoneySaved(double amount) {
        this.totalMoneySaved += amount;
    }

    public void addDistance(double dist) {
        this.totalDistanceCommuted += dist;
    }

    @Override
    public String getUserType() {
        return "Rider";
    }

    @Override
    public String toString() {
        return String.format("Rider[%s %s]", id, name);
    }
}
