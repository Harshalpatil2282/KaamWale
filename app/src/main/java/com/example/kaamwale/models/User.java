package com.example.kaamwale.models;

import com.google.firebase.firestore.GeoPoint;

public class User {
    private String uid;
    private String name;
    private String email;
    private String phone;
    private String role;
    private GeoPoint location;
    private String profilePicUrl;
    private int totalBookings;
    private int totalCompleted;

    public User() {}

    // Updated constructor to include all fields for consistency
    public User(String uid, String name, String email, String phone, String role,
                GeoPoint location, String profilePicUrl) {
        this.uid = uid;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.role = role;
        this.location = location;
        this.profilePicUrl = profilePicUrl;
        this.totalBookings = 0;
        this.totalCompleted = 0;
    }

    // Getters and Setters
    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public GeoPoint getLocation() { return location; }
    public void setLocation(GeoPoint location) { this.location = location; }
    public String getProfilePicUrl() { return profilePicUrl; }
    public void setProfilePicUrl(String profilePicUrl) { this.profilePicUrl = profilePicUrl; }
    public int getTotalBookings() { return totalBookings; }
    public void setTotalBookings(int totalBookings) { this.totalBookings = totalBookings; }
    public int getTotalCompleted() { return totalCompleted; }
    public void setTotalCompleted(int totalCompleted) { this.totalCompleted = totalCompleted; }
}