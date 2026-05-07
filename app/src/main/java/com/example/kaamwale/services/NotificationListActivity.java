package com.example.kaamwale.services;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kaamwale.R;
import com.example.kaamwale.adapters.NotificationAdapter;
import com.example.kaamwale.chat.ChatActivity;
import com.example.kaamwale.models.Notification;
import com.example.kaamwale.models.User;
import com.firebase.ui.firestore.FirestoreRecyclerOptions;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

public class NotificationListActivity extends AppCompatActivity implements NotificationAdapter.OnNotificationClickListener {
    private static final String TAG = "NotificationListActivity";

    private RecyclerView notificationsRecyclerView;
    private LinearLayout emptyStateLayout;
    private TabLayout notificationTabs;
    private TextView tvNotificationCount;
    private FloatingActionButton fabMarkAllRead;
    private NotificationAdapter adapter;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    private String currentFilter = "all"; // "all" or "unread"
    private int unreadCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification_list);

        // Setup Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Notifications");
        }

        notificationsRecyclerView = findViewById(R.id.notificationsRecyclerView);
        emptyStateLayout = findViewById(R.id.emptyStateLayout);
        notificationTabs = findViewById(R.id.notificationTabs);
        tvNotificationCount = findViewById(R.id.tvNotificationCount);
        fabMarkAllRead = findViewById(R.id.fabMarkAllRead);

        notificationsRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        // Setup tab listener
        notificationTabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentFilter = tab.getPosition() == 0 ? "all" : "unread";
                loadNotifications();
                updateFabVisibility();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        // Setup FAB for marking all as read
        fabMarkAllRead.setOnClickListener(v -> markAllAsRead());

        loadNotifications();
        updateUnreadCount();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void loadNotifications() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Log.e(TAG, "No user logged in.");
            Toast.makeText(this, "You must be logged in to view notifications.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        String userId = currentUser.getUid();
        Log.d(TAG, "Loading notifications for user: " + userId + ", filter: " + currentFilter);

        // Stop previous adapter
        if (adapter != null) {
            adapter.stopListening();
        }

        // Build query based on filter
        Query query;
        if ("all".equals(currentFilter)) {
            query = db.collection("notifications")
                    .whereEqualTo("userId", userId)
                    .orderBy("timestamp", Query.Direction.DESCENDING);
        } else {
            // Unread only
            query = db.collection("notifications")
                    .whereEqualTo("userId", userId)
                    .whereEqualTo("read", false)
                    .orderBy("timestamp", Query.Direction.DESCENDING);
        }

        // Check if data exists
        query.get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                QuerySnapshot snapshot = task.getResult();
                if (snapshot != null && !snapshot.isEmpty()) {
                    Log.d(TAG, "Found " + snapshot.size() + " notifications");
                    emptyStateLayout.setVisibility(View.GONE);
                    notificationsRecyclerView.setVisibility(View.VISIBLE);
                } else {
                    Log.d(TAG, "No notifications found");
                    emptyStateLayout.setVisibility(View.VISIBLE);
                    notificationsRecyclerView.setVisibility(View.GONE);
                }
            } else {
                Log.e(TAG, "Error loading notifications", task.getException());
                Toast.makeText(this, "Error loading notifications: " +
                                (task.getException() != null ? task.getException().getMessage() : "Unknown error"),
                        Toast.LENGTH_LONG).show();
            }
        });

        FirestoreRecyclerOptions<Notification> options = new FirestoreRecyclerOptions.Builder<Notification>()
                .setQuery(query, Notification.class)
                .build();

        adapter = new NotificationAdapter(options, this);
        notificationsRecyclerView.setAdapter(adapter);

        if (adapter != null) {
            adapter.startListening();
        }
    }

    private void updateUnreadCount() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) return;

        db.collection("notifications")
                .whereEqualTo("userId", currentUser.getUid())
                .whereEqualTo("read", false)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    unreadCount = querySnapshot.size();
                    updateNotificationCountText();
                    updateFabVisibility();
                })
                .addOnFailureListener(e -> Log.e(TAG, "Error counting unread notifications", e));
    }

    private void updateNotificationCountText() {
        if (unreadCount > 0) {
            tvNotificationCount.setText("You have " + unreadCount + " unread notification" + (unreadCount > 1 ? "s" : ""));
        } else {
            tvNotificationCount.setText("You're all caught up!");
        }
    }

    private void updateFabVisibility() {
        // Show FAB only when on "All" tab and there are unread notifications
        if ("all".equals(currentFilter) && unreadCount > 0) {
            fabMarkAllRead.show();
        } else {
            fabMarkAllRead.hide();
        }
    }

    private void markAllAsRead() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) return;

        db.collection("notifications")
                .whereEqualTo("userId", currentUser.getUid())
                .whereEqualTo("read", false)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (querySnapshot.isEmpty()) {
                        Toast.makeText(this, "No unread notifications", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // Batch update all unread notifications
                    int totalToUpdate = querySnapshot.size();
                    final int[] updatedCount = {0};

                    querySnapshot.forEach(document -> {
                        document.getReference().update("read", true)
                                .addOnSuccessListener(aVoid -> {
                                    updatedCount[0]++;
                                    if (updatedCount[0] == totalToUpdate) {
                                        Toast.makeText(NotificationListActivity.this,
                                                "All notifications marked as read", Toast.LENGTH_SHORT).show();
                                        updateUnreadCount();
                                        // Refresh the list
                                        loadNotifications();
                                    }
                                })
                                .addOnFailureListener(e ->
                                        Log.e(TAG, "Error marking notification as read", e));
                    });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching unread notifications", e);
                    Toast.makeText(this, "Error marking all as read", Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (adapter != null) {
            adapter.startListening();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (adapter != null) {
            adapter.stopListening();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateUnreadCount();
    }

    @Override
    public void onNotificationClick(Notification notification) {
        // Mark notification as read
        if (!notification.isRead()) {
            db.collection("notifications").document(notification.getNotificationId())
                    .update("read", true)
                    .addOnSuccessListener(aVoid -> {
                        Log.d(TAG, "Notification marked as read");
                        updateUnreadCount(); // Update count after marking as read
                    })
                    .addOnFailureListener(e -> Log.e(TAG, "Error marking notification as read", e));
        }

        // Handle navigation based on notification type
        String notificationType = notification.getType();
        if (notificationType != null) {
            switch (notificationType) {
                case "new_chat_message":
                    handleNewChatMessageNotification(notification);
                    break;
                case "booking_status_update":
                case "new_booking_request":
                    handleBookingNotification(notification);
                    break;
                default:
                    Toast.makeText(this, notification.getMessage(), Toast.LENGTH_SHORT).show();
                    break;
            }
        } else {
            Toast.makeText(this, notification.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void handleBookingNotification(Notification notification) {
        String message = notification.getMessage();
        String type = notification.getType();

        // Show appropriate message
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();

        // Navigate to appropriate screen based on type
        if ("new_booking_request".equals(type)) {
            // Provider: Open booking requests
            Intent intent = new Intent(this, BookingRequestsActivity.class);
            startActivity(intent);
        } else if ("booking_status_update".equals(type)) {
            // Customer: Open booking history
            Intent intent = new Intent(this, BookingHistoryActivity.class);
            startActivity(intent);
        }
    }

    private void handleNewChatMessageNotification(Notification notification) {
        String chatId = notification.getBookingId(); // Chat ID stored in bookingId field
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (chatId == null || currentUser == null) {
            Log.e(TAG, "handleNewChatMessageNotification: Chat ID or current user is null.");
            Toast.makeText(this, "Could not open chat. Invalid notification data.", Toast.LENGTH_SHORT).show();
            return;
        }

        String currentUserId = currentUser.getUid();
        String otherUserId = null;

        // Extract otherUserId from chatId (format: UID1_UID2)
        String[] uids = chatId.split("_");
        if (uids.length == 2) {
            otherUserId = uids[0].equals(currentUserId) ? uids[1] : uids[0];
        }

        if (otherUserId == null) {
            Log.e(TAG, "Could not determine other user ID from chatId: " + chatId);
            Toast.makeText(this, "Could not open chat. Invalid chat ID format.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Fetch the other user's name
        String finalOtherUserId = otherUserId;
        db.collection("users").document(otherUserId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        User otherUser = documentSnapshot.toObject(User.class);
                        if (otherUser != null && otherUser.getName() != null) {
                            Intent chatIntent = new Intent(NotificationListActivity.this, ChatActivity.class);
                            chatIntent.putExtra("otherUserId", finalOtherUserId);
                            chatIntent.putExtra("otherUserName", otherUser.getName());
                            startActivity(chatIntent);
                        } else {
                            Toast.makeText(this, "Could not open chat. User data incomplete.",
                                    Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(this, "Could not open chat. User not found.",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching other user's name: ", e);
                    Toast.makeText(this, "Error opening chat: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }
}