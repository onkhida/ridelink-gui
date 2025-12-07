package com.ridelink;

public class Driver extends User {
    private String carModel;
    private String carPlateNumber;
    private int carCapacity;
    private int yearsExperience;
    private double totalCO2Saved;

    public Driver(String id, String name, String contactInfo, int age, String gender,
            String carModel, String carPlateNumber, int carCapacity, int yearsExperience) {
        super(id, name, contactInfo, age, gender);
        this.carModel = carModel;
        this.carPlateNumber = carPlateNumber;
        this.carCapacity = carCapacity;
        this.yearsExperience = yearsExperience;
        this.totalCO2Saved = 0.0;
    }

    public String getCarModel() {
        return carModel;
    }

    public String getCarPlateNumber() {
        return carPlateNumber;
    }

    public int getCarCapacity() {
        return carCapacity;
    }

    public int getYearsExperience() {
        return yearsExperience;
    }

    public void addToCO2Saved(double amount) {
        this.totalCO2Saved += amount;
    }

    public double getTotalCO2Saved() {
        return totalCO2Saved;
    }

    @Override
    public String getUserType() {
        return "Driver";
    }

    @Override
    public String toString() {
        return String.format("Driver[%s %s, car=%s(%s), cap=%d]", id, name, carModel, carPlateNumber, carCapacity);
    }
}
