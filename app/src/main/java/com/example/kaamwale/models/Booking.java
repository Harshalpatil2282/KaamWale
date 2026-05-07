package com.example.kaamwale.models;

public class Booking {
    private String bookingId;
    private String customerId;
    private String customerName;
    private String customerEmail;
    private String providerId;
    private String providerName;
    private String providerCategory;
    private String bookingDate;
    private String bookingTime;
    private String serviceDescription;
    private long timestamp;
    private String status; // "pending", "accepted", "confirmed", "completed", "rejected"
    private long price;

    // Rating fields
    private float rating; // Customer's rating (0-5)
    private String feedback; // Customer's feedback text
    private boolean isRated; // Whether customer has rated this booking

    public Booking() {}

    public Booking(String bookingId, String customerId, String customerName, String customerEmail,
                   String providerId, String providerName, String providerCategory, String bookingDate,
                   String bookingTime, String serviceDescription, long timestamp, String status) {
        this.bookingId = bookingId;
        this.customerId = customerId;
        this.customerName = customerName;
        this.customerEmail = customerEmail;
        this.providerId = providerId;
        this.providerName = providerName;
        this.providerCategory = providerCategory;
        this.bookingDate = bookingDate;
        this.bookingTime = bookingTime;
        this.serviceDescription = serviceDescription;
        this.timestamp = timestamp;
        this.status = status;
        this.isRated = false; // Default not rated
        this.rating = 0.0f;
    }

    // Getters and Setters
    public String getBookingId() { return bookingId; }
    public void setBookingId(String bookingId) { this.bookingId = bookingId; }

    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getCustomerEmail() { return customerEmail; }
    public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }

    public String getProviderId() { return providerId; }
    public void setProviderId(String providerId) { this.providerId = providerId; }

    public String getProviderName() { return providerName; }
    public void setProviderName(String providerName) { this.providerName = providerName; }

    public String getProviderCategory() { return providerCategory; }
    public void setProviderCategory(String providerCategory) { this.providerCategory = providerCategory; }

    public String getBookingDate() { return bookingDate; }
    public void setBookingDate(String bookingDate) { this.bookingDate = bookingDate; }

    public String getBookingTime() { return bookingTime; }
    public void setBookingTime(String bookingTime) { this.bookingTime = bookingTime; }

    public String getServiceDescription() { return serviceDescription; }
    public void setServiceDescription(String serviceDescription) { this.serviceDescription = serviceDescription; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getPrice() { return price; }
    public void setPrice(long price) { this.price = price; }

    // Rating getters and setters
    public float getRating() { return rating; }
    public void setRating(float rating) { this.rating = rating; }

    public String getFeedback() { return feedback; }
    public void setFeedback(String feedback) { this.feedback = feedback; }

    public boolean isRated() { return isRated; }
    public void setRated(boolean rated) { isRated = rated; }
}