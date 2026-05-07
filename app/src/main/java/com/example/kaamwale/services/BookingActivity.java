package com.example.kaamwale.services;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.kaamwale.R;
import com.example.kaamwale.models.Booking;
import com.example.kaamwale.models.User;
import com.example.kaamwale.utils.NotificationHelper;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class BookingActivity extends AppCompatActivity {
    private static final String TAG = "BookingActivity";

    private TextView tvProviderName, tvProviderCategory, tvSelectedDateTime;
    private MaterialButton btnSelectDateTime, btnConfirmBooking;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    private String providerUid, providerName, providerCategory;
    private double providerRatingValue;
    private long providerPrice;
    private Calendar selectedDateTime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking);
        Log.d(TAG, "onCreate: Activity created.");

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Book Service");
        }

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        // Get provider details from intent
        providerUid = getIntent().getStringExtra("providerUid");
        providerName = getIntent().getStringExtra("providerName");
        providerCategory = getIntent().getStringExtra("providerCategory");
        providerRatingValue = getIntent().getDoubleExtra("providerRating", 0.0);
        providerPrice = getIntent().getLongExtra("providerPrice", 0L);

        if (providerUid == null || providerName == null) {
            Toast.makeText(this, "Error: Provider details missing.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        Log.d(TAG, "onCreate: Received providerUid: " + providerUid);

        // Initialize UI elements
        tvProviderName = findViewById(R.id.tvBookingProviderName);
        tvProviderCategory = findViewById(R.id.tvBookingService);
        btnSelectDateTime = findViewById(R.id.btnSelectDateTime);
        tvSelectedDateTime = findViewById(R.id.tvSelectedDateTime);
        btnConfirmBooking = findViewById(R.id.btnConfirmBooking);

        // Set provider details
        tvProviderName.setText("Provider: " + providerName);
        tvProviderCategory.setText("Service: " + providerCategory);

        selectedDateTime = Calendar.getInstance();
        updateSelectedDateTimeLabel();

        btnSelectDateTime.setOnClickListener(v -> showDatePicker());
        btnConfirmBooking.setOnClickListener(v -> confirmBooking());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void showDatePicker() {
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    selectedDateTime.set(Calendar.YEAR, year);
                    selectedDateTime.set(Calendar.MONTH, month);
                    selectedDateTime.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    showTimePicker();
                },
                selectedDateTime.get(Calendar.YEAR),
                selectedDateTime.get(Calendar.MONTH),
                selectedDateTime.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        datePickerDialog.show();
        Log.d(TAG, "showDatePicker: Date picker displayed.");
    }

    private void showTimePicker() {
        TimePickerDialog timePickerDialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    selectedDateTime.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    selectedDateTime.set(Calendar.MINUTE, minute);
                    updateSelectedDateTimeLabel();
                },
                selectedDateTime.get(Calendar.HOUR_OF_DAY),
                selectedDateTime.get(Calendar.MINUTE),
                false
        );
        timePickerDialog.show();
        Log.d(TAG, "showTimePicker: Time picker displayed.");
    }

    private void updateSelectedDateTimeLabel() {
        String format = "dd/MM/yyyy hh:mm a";
        SimpleDateFormat sdf = new SimpleDateFormat(format, Locale.getDefault());
        tvSelectedDateTime.setText(sdf.format(selectedDateTime.getTime()));
        Log.d(TAG, "updateSelectedDateTimeLabel: Selected date/time: " + tvSelectedDateTime.getText());
    }

    private void confirmBooking() {
        Log.d(TAG, "confirmBooking: Confirm booking button clicked.");
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "You need to be logged in to book a service.", Toast.LENGTH_SHORT).show();
            return;
        }

        String bookingDate = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(selectedDateTime.getTime());
        String bookingTime = new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(selectedDateTime.getTime());

        if (tvSelectedDateTime.getText().toString().equals("No date/time selected")) {
            Toast.makeText(this, "Please select booking date and time.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedDateTime.getTimeInMillis() < System.currentTimeMillis()) {
            Toast.makeText(this, "Booking date/time cannot be in the past.", Toast.LENGTH_SHORT).show();
            return;
        }

        String customerUid = currentUser.getUid();
        String customerName = currentUser.getDisplayName() != null ? currentUser.getDisplayName() : "Customer";
        String customerEmail = currentUser.getEmail();

        // Disable button during processing
        btnConfirmBooking.setEnabled(false);
        btnConfirmBooking.setText("Processing...");

        // Fetch customer name from Firestore
        db.collection("users").document(customerUid).get().addOnSuccessListener(documentSnapshot -> {
            String fetchedCustomerName = customerName;
            if (documentSnapshot.exists()) {
                User user = documentSnapshot.toObject(User.class);
                if (user != null && user.getName() != null) {
                    fetchedCustomerName = user.getName();
                }
            }
            saveBooking(customerUid, fetchedCustomerName, customerEmail, bookingDate, bookingTime, "");
        }).addOnFailureListener(e -> {
            Log.e(TAG, "confirmBooking: Error fetching customer name: ", e);
            saveBooking(customerUid, customerName, customerEmail, bookingDate, bookingTime, "");
        });
    }

    private void saveBooking(String customerUid, String customerName, String customerEmail,
                             String bookingDate, String bookingTime, String serviceDescription) {
        String bookingId = db.collection("bookings").document().getId();
        Booking booking = new Booking(
                bookingId,
                customerUid,
                customerName,
                customerEmail,
                providerUid,
                providerName,
                providerCategory,
                bookingDate,
                bookingTime,
                serviceDescription,
                System.currentTimeMillis(),
                "pending"
        );

        db.collection("bookings").document(bookingId).set(booking)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(BookingActivity.this, "Booking confirmed!", Toast.LENGTH_SHORT).show();
                    Log.d(TAG, "saveBooking: Booking saved successfully: " + bookingId);

                    // Send notifications
                    NotificationHelper.sendNotification(
                            providerUid,
                            "New booking request from " + customerName + " for " + providerCategory,
                            bookingId,
                            "new_booking_request",
                            providerCategory
                    );

                    NotificationHelper.sendNotification(
                            customerUid,
                            "Your booking with " + providerName + " for " + providerCategory + " is pending.",
                            bookingId,
                            "booking_status_update",
                            providerCategory
                    );

                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(BookingActivity.this, "Failed to confirm booking: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "saveBooking: Error saving booking: ", e);

                    // Re-enable button on failure
                    btnConfirmBooking.setEnabled(true);
                    btnConfirmBooking.setText("Confirm Booking");
                });
    }
}