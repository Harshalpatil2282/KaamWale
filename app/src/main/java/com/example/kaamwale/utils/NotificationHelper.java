package com.example.kaamwale.utils;

import android.util.Log;

import com.example.kaamwale.models.Notification;
import com.google.firebase.firestore.FirebaseFirestore;

public class NotificationHelper {
    private static final String TAG = "NotificationHelper";
    private static final String NOTIFICATIONS_COLLECTION = "notifications";

    public static void sendNotification(String userId, String message, String bookingId, String type) {
        sendNotification(userId, message, bookingId, type, null); // Call overloaded method
    }

    public static void sendNotification(String userId, String message, String bookingId, String type, String serviceName) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        String notificationId = db.collection(NOTIFICATIONS_COLLECTION).document().getId();

        // Append service name to message if available and relevant
        String finalMessage = message;
        if (serviceName != null && !serviceName.isEmpty() && type.equals("booking_status_update")) {
            // Modify message to include service name, e.g., "Your booking for Plumber has been ACCEPTED!"
            if (message.contains("ACCEPTED")) {
                 finalMessage = "Your " + serviceName + " booking has been ACCEPTED!";
            } else if (message.contains("REJECTED")) {
                finalMessage = "Your " + serviceName + " booking has been REJECTED.";
            } else {
                finalMessage = serviceName + ": " + message; // Fallback or other types
            }
        }

        Notification notification = new Notification(
                notificationId,
                userId,
                finalMessage,
                System.currentTimeMillis(),
                false, // unread by default
                bookingId,
                type
        );

        // Create a final variable for logging purposes inside the lambda
        final String logMessage = finalMessage;

        db.collection(NOTIFICATIONS_COLLECTION).document(notificationId).set(notification)
                .addOnSuccessListener(aVoid -> Log.d(TAG, "Notification sent to " + userId + ": " + logMessage))
                .addOnFailureListener(e -> Log.e(TAG, "Error sending notification to " + userId, e));
    }
}
