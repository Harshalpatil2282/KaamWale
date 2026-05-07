package com.example.kaamwale.models;

public class Notification {
    private String notificationId;
    private String userId; // The ID of the user who receives the notification
    private String message;
    private long timestamp;
    private boolean read; // Whether the user has read the notification
    private String bookingId; // Optional: Link to a specific booking
    private String type; // e.g., "booking_status_update", "chat_message"

    public Notification() {}

    public Notification(String notificationId, String userId, String message, long timestamp, boolean read, String bookingId, String type) {
        this.notificationId = notificationId;
        this.userId = userId;
        this.message = message;
        this.timestamp = timestamp;
        this.read = read;
        this.bookingId = bookingId;
        this.type = type;
    }

    public String getNotificationId() { return notificationId; }
    public void setNotificationId(String notificationId) { this.notificationId = notificationId; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public String getBookingId() { return bookingId; }
    public void setBookingId(String bookingId) { this.bookingId = bookingId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
}
