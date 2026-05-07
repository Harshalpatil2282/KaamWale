package com.example.kaamwale.models;

import com.google.firebase.firestore.GeoPoint;

public class Provider {
    private String uid;
    private String name;
    private String category;
    private double rating; // Average rating
    private int ratingCount; // Total number of ratings
    private double totalRatingSum; // Sum of all ratings (for calculating average)
    private long price;
    private String description;
    private boolean isAvailable;
    private GeoPoint location;
    private Float distance; // For distance sorting

    public Provider() {}

    public Provider(String uid, String name, String category, double rating, long price,
                    String description, boolean isAvailable, GeoPoint location) {
        this.uid = uid;
        this.name = name;
        this.category = category;
        this.rating = rating;
        this.ratingCount = 0; // Initialize
        this.totalRatingSum = 0.0; // Initialize
        this.price = price;
        this.description = description;
        this.isAvailable = isAvailable;
        this.location = location;
    }

    // Getters and Setters
    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }

    public int getRatingCount() { return ratingCount; }
    public void setRatingCount(int ratingCount) { this.ratingCount = ratingCount; }

    public double getTotalRatingSum() { return totalRatingSum; }
    public void setTotalRatingSum(double totalRatingSum) { this.totalRatingSum = totalRatingSum; }

    public long getPrice() { return price; }
    public void setPrice(long price) { this.price = price; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public boolean isAvailable() { return isAvailable; }
    public void setAvailable(boolean available) { isAvailable = available; }

    public GeoPoint getLocation() { return location; }
    public void setLocation(GeoPoint location) { this.location = location; }

    public Float getDistance() { return distance; }
    public void setDistance(Float distance) { this.distance = distance; }
}