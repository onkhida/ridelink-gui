package com.ridelink;

public abstract class User {
    protected String id;
    protected String name;
    protected String contactInfo;
    protected int age;
    protected String gender;
    protected double rating;
    protected int ratingCount;

    public User(String id, String name, String contactInfo, int age, String gender) {
        this.id = id;
        this.name = name;
        this.contactInfo = contactInfo;
        this.age = age;
        this.gender = gender;
        this.rating = 0.0;
        this.ratingCount = 0;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getContactInfo() {
        return contactInfo;
    }

    public int getAge() {
        return age;
    }

    public String getGender() {
        return gender;
    }

    public double getRating() {
        return rating;
    }

    public void updateRating(double newRating) {
        double total = this.rating * this.ratingCount + newRating;
        this.ratingCount++;
        this.rating = total / this.ratingCount;
    }

    public abstract String getUserType();
}
