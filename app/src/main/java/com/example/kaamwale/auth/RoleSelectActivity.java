
// RoleSelectActivity.java
package com.example.kaamwale.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.example.kaamwale.R;
import com.example.kaamwale.dashboard.HomeActivity;
import com.example.kaamwale.models.Provider;
import com.example.kaamwale.models.User;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;

public class RoleSelectActivity extends AppCompatActivity {
    private static final String TAG = "RoleSelectActivity";

    private MaterialButton btnCustomer, btnProvider;
    private CardView cardCustomer, cardProvider;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    private GeoPoint initialLocation;
    private String userName = "Default Name";
    private String userPhone = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_role_select);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        // Initialize views
        btnCustomer = findViewById(R.id.btnCustomer);
        btnProvider = findViewById(R.id.btnProvider);
        cardCustomer = findViewById(R.id.cardCustomer);
        cardProvider = findViewById(R.id.cardProvider);

        // Get user info from intent (from SignupActivity)
        if (getIntent().hasExtra("name")) {
            userName = getIntent().getStringExtra("name");
        }
        if (getIntent().hasExtra("phone")) {
            userPhone = getIntent().getStringExtra("phone");
        }

        // Get location if passed from HomeActivity
        if (getIntent().hasExtra("latitude") && getIntent().hasExtra("longitude")) {
            double lat = getIntent().getDoubleExtra("latitude", 0.0);
            double lon = getIntent().getDoubleExtra("longitude", 0.0);
            initialLocation = new GeoPoint(lat, lon);
            Log.d(TAG, "Received initial location: " + lat + ", " + lon);
        }

        // Set click listeners for both buttons and cards
        btnCustomer.setOnClickListener(v -> saveRole("customer"));
        cardCustomer.setOnClickListener(v -> saveRole("customer"));

        btnProvider.setOnClickListener(v -> saveRole("provider"));
        cardProvider.setOnClickListener(v -> saveRole("provider"));
    }

    private void saveRole(String role) {
        FirebaseUser firebaseUser = mAuth.getCurrentUser();
        if (firebaseUser == null) {
            Toast.makeText(this, "Error: Not logged in!", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        String uid = firebaseUser.getUid();
        String email = firebaseUser.getEmail();

        // Disable buttons to prevent multiple clicks
        btnCustomer.setEnabled(false);
        btnProvider.setEnabled(false);
        cardCustomer.setEnabled(false);
        cardProvider.setEnabled(false);

        // Create user object with provided name and phone
        User user = new User(
                uid,
                userName,
                email,
                userPhone,
                role,
                initialLocation != null ? initialLocation : new GeoPoint(0, 0),
                ""
        );

        db.collection("users").document(uid).set(user)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "User document created for UID: " + uid);
                    if (role.equals("provider")) {
                        createProviderDocument(uid, userName, initialLocation);
                    } else {
                        navigateToHome();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating user document", e);
                    Toast.makeText(RoleSelectActivity.this,
                            "Error: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();

                    // Re-enable buttons
                    btnCustomer.setEnabled(true);
                    btnProvider.setEnabled(true);
                    cardCustomer.setEnabled(true);
                    cardProvider.setEnabled(true);
                });
    }

    private void createProviderDocument(String uid, String name, GeoPoint location) {
        Provider provider = new Provider(
                uid,
                name,
                "Uncategorized",
                0.0,
                0,
                "No description",
                true,
                location != null ? location : new GeoPoint(0, 0)
        );

        db.collection("providers").document(uid).set(provider)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Provider document created for UID: " + uid);
                    navigateToHome();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating provider document", e);
                    Toast.makeText(RoleSelectActivity.this,
                            "Error creating provider profile: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();

                    // Re-enable buttons
                    btnCustomer.setEnabled(true);
                    btnProvider.setEnabled(true);
                    cardCustomer.setEnabled(true);
                    cardProvider.setEnabled(true);
                });
    }

    private void navigateToHome() {
        Toast.makeText(this, "Welcome to KaamWale!", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(RoleSelectActivity.this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}