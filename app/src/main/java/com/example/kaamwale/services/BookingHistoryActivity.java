package com.example.kaamwale.services;

import android.app.Dialog;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kaamwale.R;
import com.example.kaamwale.adapters.BookingAdapter;
import com.example.kaamwale.models.Booking;
import com.example.kaamwale.models.Provider;
import com.example.kaamwale.models.User;
import com.example.kaamwale.utils.NotificationHelper;
import com.firebase.ui.firestore.FirestoreRecyclerOptions;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.HashMap;
import java.util.Map;

public class BookingHistoryActivity extends AppCompatActivity implements BookingAdapter.OnBookingActionListener {
    private static final String TAG = "BookingHistoryActivity";

    private RecyclerView bookingHistoryRecyclerView;
    private LinearLayout emptyStateLayout;
    private TabLayout bookingTabs;
    private BookingAdapter adapter;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    private String currentFilter = "all";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking_history);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("My Bookings");
        }

        bookingHistoryRecyclerView = findViewById(R.id.bookingHistoryRecyclerView);
        emptyStateLayout = findViewById(R.id.emptyStateLayout);
        bookingTabs = findViewById(R.id.bookingTabs);

        bookingHistoryRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        bookingTabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 0: currentFilter = "all"; break;
                    case 1: currentFilter = "pending"; break;
                    case 2: currentFilter = "accepted"; break;
                    case 3: currentFilter = "confirmed"; break;
                    case 4: currentFilter = "completed"; break;
                }
                loadBookingHistory();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        loadBookingHistory();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void loadBookingHistory() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Log.e(TAG, "No user logged in.");
            Toast.makeText(this, "You must be logged in to view your booking history.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        String customerId = currentUser.getUid();
        Log.d(TAG, "Loading bookings for customer: " + customerId + ", filter: " + currentFilter);

        if (adapter != null) {
            adapter.stopListening();
        }

        Query query;
        if ("all".equals(currentFilter)) {
            query = db.collection("bookings")
                    .whereEqualTo("customerId", customerId)
                    .orderBy("timestamp", Query.Direction.DESCENDING);
        } else {
            query = db.collection("bookings")
                    .whereEqualTo("customerId", customerId)
                    .whereEqualTo("status", currentFilter)
                    .orderBy("timestamp", Query.Direction.DESCENDING);
        }

        query.get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                QuerySnapshot snapshot = task.getResult();
                if (snapshot != null && !snapshot.isEmpty()) {
                    Log.d(TAG, "Found " + snapshot.size() + " bookings");
                    emptyStateLayout.setVisibility(View.GONE);
                    bookingHistoryRecyclerView.setVisibility(View.VISIBLE);
                } else {
                    Log.d(TAG, "No bookings found");
                    emptyStateLayout.setVisibility(View.VISIBLE);
                    bookingHistoryRecyclerView.setVisibility(View.GONE);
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

        adapter = new BookingAdapter(options, false, this);
        bookingHistoryRecyclerView.setAdapter(adapter);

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
        // Not applicable for customer
    }

    @Override
    public void onRejectBooking(Booking booking) {
        // Not applicable for customer
    }

    @Override
    public void onCompleteBooking(Booking booking) {
        // Customer marks booking as completed and then rates
        Log.d(TAG, "Customer marking booking as completed: " + booking.getBookingId());

        // Show confirmation dialog
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Mark as Completed")
                .setMessage("Confirm that the service has been completed? You'll be asked to rate the provider next.")
                .setPositiveButton("Yes, Completed", (dialog, which) -> {
                    // Update booking status to completed
                    db.collection("bookings").document(booking.getBookingId())
                            .update("status", "completed")
                            .addOnSuccessListener(aVoid -> {
                                Log.d(TAG, "Booking marked as completed by customer");
                                Toast.makeText(this, "Service marked as completed!", Toast.LENGTH_SHORT).show();

                                // Automatically open rating dialog
                                showRatingDialog(booking);

                                // Send notification to provider
                                db.collection("users").document(booking.getCustomerId()).get()
                                        .addOnSuccessListener(doc -> {
                                            String customerName = "Customer";
                                            if (doc.exists()) {
                                                User user = doc.toObject(User.class);
                                                if (user != null && user.getName() != null) {
                                                    customerName = user.getName();
                                                }
                                            }

                                            String message = customerName + " has marked the service as completed.";
                                            NotificationHelper.sendNotification(
                                                    booking.getProviderId(),
                                                    message,
                                                    booking.getBookingId(),
                                                    "booking_status_update",
                                                    booking.getProviderCategory()
                                            );
                                        });
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Failed to mark booking as completed", e);
                                Toast.makeText(this, "Failed to complete booking: " + e.getMessage(),
                                        Toast.LENGTH_SHORT).show();
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onRateBooking(Booking booking) {
        showRatingDialog(booking);
    }

    private void showRatingDialog(Booking booking) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_rate_provider);
        dialog.setCancelable(true);

        TextView tvProviderName = dialog.findViewById(R.id.tvProviderNameRating);
        RatingBar ratingBar = dialog.findViewById(R.id.ratingBar);
        TextView tvRatingValue = dialog.findViewById(R.id.tvRatingValue);
        TextInputEditText etFeedback = dialog.findViewById(R.id.etFeedback);
        MaterialButton btnCancel = dialog.findViewById(R.id.btnCancelRating);
        MaterialButton btnSubmit = dialog.findViewById(R.id.btnSubmitRating);

        tvProviderName.setText("Rate: " + booking.getProviderName());

        // Update rating value text as user changes rating
        ratingBar.setOnRatingBarChangeListener((ratingBar1, rating, fromUser) -> {
            tvRatingValue.setText(String.format("%.1f / 5.0", rating));
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSubmit.setOnClickListener(v -> {
            float rating = ratingBar.getRating();

            if (rating == 0) {
                Toast.makeText(this, "Please provide a rating", Toast.LENGTH_SHORT).show();
                return;
            }

            String feedback = etFeedback.getText() != null ? etFeedback.getText().toString().trim() : "";

            // Disable button during submission
            btnSubmit.setEnabled(false);
            btnSubmit.setText("Submitting...");

            submitRating(booking, rating, feedback, dialog, btnSubmit);
        });

        dialog.show();
    }

    private void submitRating(Booking booking, float rating, String feedback, Dialog dialog, MaterialButton btnSubmit) {
        Log.d(TAG, "Submitting rating: " + rating + " for booking: " + booking.getBookingId());

        // Update booking with rating
        Map<String, Object> ratingData = new HashMap<>();
        ratingData.put("rating", rating);
        ratingData.put("feedback", feedback);
        ratingData.put("isRated", true);

        db.collection("bookings").document(booking.getBookingId())
                .update(ratingData)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Booking rating updated successfully");

                    // Update provider's rating
                    updateProviderRating(booking.getProviderId(), rating, dialog, btnSubmit);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating booking rating", e);
                    Toast.makeText(this, "Failed to submit rating: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                    btnSubmit.setEnabled(true);
                    btnSubmit.setText("Submit");
                });
    }

    private void updateProviderRating(String providerId, float newRating, Dialog dialog, MaterialButton btnSubmit) {
        db.collection("providers").document(providerId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Provider provider = documentSnapshot.toObject(Provider.class);
                        if (provider != null) {
                            // Calculate new average rating
                            int currentCount = provider.getRatingCount();
                            double currentSum = provider.getTotalRatingSum();

                            int newCount = currentCount + 1;
                            double newSum = currentSum + newRating;
                            double newAverage = newSum / newCount;

                            // Update provider document
                            Map<String, Object> updates = new HashMap<>();
                            updates.put("rating", newAverage);
                            updates.put("ratingCount", newCount);
                            updates.put("totalRatingSum", newSum);

                            db.collection("providers").document(providerId)
                                    .update(updates)
                                    .addOnSuccessListener(aVoid2 -> {
                                        Log.d(TAG, "Provider rating updated: " + newAverage);
                                        Toast.makeText(this, "Thank you for your feedback!",
                                                Toast.LENGTH_SHORT).show();
                                        dialog.dismiss();
                                    })
                                    .addOnFailureListener(e -> {
                                        Log.e(TAG, "Error updating provider rating", e);
                                        Toast.makeText(this, "Rating saved but provider update failed",
                                                Toast.LENGTH_SHORT).show();
                                        dialog.dismiss();
                                    });
                        }
                    } else {
                        Toast.makeText(this, "Provider not found", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching provider", e);
                    Toast.makeText(this, "Error updating provider rating", Toast.LENGTH_SHORT).show();
                    btnSubmit.setEnabled(true);
                    btnSubmit.setText("Submit");
                });
    }
}