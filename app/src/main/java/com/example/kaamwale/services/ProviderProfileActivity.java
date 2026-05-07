package com.example.kaamwale.services;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.kaamwale.R;
import com.example.kaamwale.chat.ChatActivity;
import com.example.kaamwale.models.Provider;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProviderProfileActivity extends AppCompatActivity {
    private static final String TAG = "ProviderProfileActivity";

    private TextView tvProviderName, tvProviderCategory, tvProviderRating, tvProviderPrice, tvProviderDescription;
    private MaterialButton btnBookNow, btnChat, btnCall;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String providerUid, providerName, serviceCategory;
    private double providerRatingValue;
    private long providerPriceValue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_provider_profile);
        Log.d(TAG, "onCreate: Activity created.");

        // Setup Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Provider Profile");
        }

        tvProviderName = findViewById(R.id.tvProviderName);
        tvProviderCategory = findViewById(R.id.tvProviderCategory);
        tvProviderRating = findViewById(R.id.tvProviderRating);
        tvProviderPrice = findViewById(R.id.tvProviderPrice);
        tvProviderDescription = findViewById(R.id.tvProviderDescription);
        btnBookNow = findViewById(R.id.btnBookNow);
        btnChat = findViewById(R.id.btnChat);
        btnCall = findViewById(R.id.btnCall);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        providerUid = getIntent().getStringExtra("providerUid");

        if (providerUid == null || providerUid.isEmpty()) {
            Toast.makeText(this, "Provider ID missing!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadProviderProfile(providerUid);

        btnBookNow.setOnClickListener(v -> {
            Intent intent = new Intent(this, BookingActivity.class);
            intent.putExtra("providerUid", providerUid);
            intent.putExtra("providerName", providerName);
            intent.putExtra("providerCategory", serviceCategory);
            intent.putExtra("providerRating", providerRatingValue);
            intent.putExtra("providerPrice", providerPriceValue);
            startActivity(intent);
        });

        btnChat.setOnClickListener(v -> {
            FirebaseUser currentUser = mAuth.getCurrentUser();
            if (currentUser == null) {
                Toast.makeText(this, "Please log in to chat.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (currentUser.getUid().equals(providerUid)) {
                Toast.makeText(this, "Cannot chat with yourself.", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent chatIntent = new Intent(this, ChatActivity.class);
            chatIntent.putExtra("otherUserId", providerUid);
            chatIntent.putExtra("otherUserName", providerName);
            startActivity(chatIntent);
        });

        btnCall.setOnClickListener(v -> {
            Toast.makeText(this, "In-app calling feature coming soon!", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProviderProfile(providerUid);
    }

    private void loadProviderProfile(String uid) {
        Log.d(TAG, "Loading profile for UID: " + uid);
        db.collection("providers").document(uid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Provider provider = documentSnapshot.toObject(Provider.class);
                        if (provider != null) {
                            providerName = provider.getName();
                            serviceCategory = provider.getCategory();
                            providerRatingValue = provider.getRating();
                            providerPriceValue = provider.getPrice();

                            tvProviderName.setText(providerName != null ? providerName : "N/A");
                            tvProviderCategory.setText(serviceCategory != null ? serviceCategory : "N/A");
                            tvProviderRating.setText(String.format("%.1f", providerRatingValue));
                            tvProviderPrice.setText(String.format("₹%d", providerPriceValue));
                            tvProviderDescription.setText(provider.getDescription() != null
                                    ? provider.getDescription()
                                    : "No description available.");
                        } else {
                            Toast.makeText(this, "Provider data is incomplete.", Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    } else {
                        Toast.makeText(this, "Provider profile not found.", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error loading provider profile", e);
                    Toast.makeText(this, "Error loading provider profile.", Toast.LENGTH_SHORT).show();
                    finish();
                });
    }
}