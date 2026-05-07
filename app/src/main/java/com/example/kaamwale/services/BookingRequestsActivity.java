package com.example.kaamwale.services;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kaamwale.R;
import com.example.kaamwale.adapters.BookingAdapter;
import com.example.kaamwale.models.Booking;
import com.example.kaamwale.models.User;
import com.example.kaamwale.utils.NotificationHelper;
import com.firebase.ui.firestore.FirestoreRecyclerOptions;
import com.google.android.material.chip.Chip;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

public class BookingRequestsActivity extends AppCompatActivity implements BookingAdapter.OnBookingActionListener {
    private static final String TAG = "BookingRequestsActivity";

    private RecyclerView rv;
    private LinearLayout emptyStateLayout;
    private BookingAdapter adapter;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String currentProviderName;

    private Chip chipPending, chipAccepted, chipRejected;
    private String currentFilter = "pending";

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_booking_requests);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Booking Requests");
        }

        rv = findViewById(R.id.bookingRequestsRecyclerView);
        emptyStateLayout = findViewById(R.id.emptyStateLayout);
        rv.setLayoutManager(new LinearLayoutManager(this));

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        chipPending = findViewById(R.id.chipPending);
        chipAccepted = findViewById(R.id.chipAccepted);
        chipRejected = findViewById(R.id.chipRejected);

        chipPending.setOnClickListener(v -> filterBookings("pending"));
        chipAccepted.setOnClickListener(v -> filterBookings("accepted"));
        chipRejected.setOnClickListener(v -> filterBookings("rejected"));

        fetchCurrentProviderName();
        loadRequests();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void fetchCurrentProviderName() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            db.collection("users").document(currentUser.getUid()).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        User user = documentSnapshot.toObject(User.class);
                        if (user != null && user.getName() != null && !user.getName().isEmpty()) {
                            currentProviderName = user.getName();
                        } else {
                            currentProviderName = currentUser.getEmail();
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error fetching provider name", e);
                        currentProviderName = currentUser.getEmail();
                    });
        }
    }

    private void filterBookings(String status) {
        currentFilter = status;
        if (adapter != null) {
            adapter.stopListening();
        }
        loadRequests();
    }

    private void loadRequests() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Log.e(TAG, "No provider logged in.");
            Toast.makeText(this, "You must be logged in as a provider to view requests.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        String providerId = currentUser.getUid();
        Log.d(TAG, "Loading requests for provider: " + providerId + ", filter: " + currentFilter);

        Query query = db.collection("bookings")
                .whereEqualTo("providerId", providerId)
                .whereEqualTo("status", currentFilter)
                .orderBy("timestamp", Query.Direction.DESCENDING);

        query.get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                QuerySnapshot snapshot = task.getResult();
                if (snapshot != null && !snapshot.isEmpty()) {
                    Log.d(TAG, "Found " + snapshot.size() + " booking requests");
                    emptyStateLayout.setVisibility(View.GONE);
                    rv.setVisibility(View.VISIBLE);
                } else {
                    Log.d(TAG, "No booking requests found");
                    emptyStateLayout.setVisibility(View.VISIBLE);
                    rv.setVisibility(View.GONE);
                }
            } else {
                Log.e(TAG, "Error loading bookings", task.getException());
                Toast.makeText(this, "Error loading bookings: " +
                                (task.getException() != null ? task.getException().getMessage() : "Unknown error"),
                        Toast.LENGTH_LONG).show();
            }
        });

        FirestoreRecyclerOptions<Booking> options = new FirestoreRecyclerOptions.Builder<Booking>()
                .setQuery(query, Booking.class)
                .build();

        adapter = new BookingAdapter(options, true, this);
        rv.setAdapter(adapter);

        if (adapter != null) {
            adapter.startListening();
        }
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
    public void onAcceptBooking(Booking booking) {
        Log.d(TAG, "Accepting booking: " + booking.getBookingId());
        db.collection("bookings").document(booking.getBookingId())
                .update("status", "accepted")
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(BookingRequestsActivity.this, "Booking accepted!", Toast.LENGTH_SHORT).show();
                    String message = "Your booking with " + (currentProviderName != null ? currentProviderName : "a provider") + " has been ACCEPTED!";
                    NotificationHelper.sendNotification(
                            booking.getCustomerId(),
                            message,
                            booking.getBookingId(),
                            "booking_status_update",
                            booking.getProviderCategory()
                    );
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to accept booking", e);
                    Toast.makeText(BookingRequestsActivity.this,
                            "Failed to accept booking: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onRejectBooking(Booking booking) {
        Log.d(TAG, "Rejecting booking: " + booking.getBookingId());
        db.collection("bookings").document(booking.getBookingId())
                .update("status", "rejected")
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(BookingRequestsActivity.this, "Booking rejected!", Toast.LENGTH_SHORT).show();
                    String message = "Your booking with " + (currentProviderName != null ? currentProviderName : "a provider") + " has been REJECTED.";
                    NotificationHelper.sendNotification(
                            booking.getCustomerId(),
                            message,
                            booking.getBookingId(),
                            "booking_status_update",
                            booking.getProviderCategory()
                    );
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to reject booking", e);
                    Toast.makeText(BookingRequestsActivity.this,
                            "Failed to reject booking: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onCompleteBooking(Booking booking) {
        // Not applicable - customers mark as completed from their side
    }

    @Override
    public void onRateBooking(Booking booking) {
        // Not applicable for provider's booking requests
    }
}