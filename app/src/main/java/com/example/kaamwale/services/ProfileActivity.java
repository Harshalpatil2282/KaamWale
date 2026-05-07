package com.example.kaamwale.services;

import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.kaamwale.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class ProfileActivity extends AppCompatActivity {
    private static final String TAG = "ProfileActivity";

    private TextInputEditText etProfileName, etProfilePrice, etProfileDescription;
    private AutoCompleteTextView spinnerCategory; // Changed from EditText to AutoCompleteTextView
    private MaterialButton btnSaveProfile;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    // Category options matching HomeActivity
    private static final String[] CATEGORIES = {
            "Electrician",
            "Plumber",
            "Mechanic",
            "Tutor",
            "Carpenter",
            "Cleaner",
            "Technician"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        // Setup Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        // Initialize Views
        etProfileName = findViewById(R.id.etProfileName);
        spinnerCategory = findViewById(R.id.spinnerCategory); // AutoCompleteTextView
        etProfilePrice = findViewById(R.id.etProfilePrice);
        etProfileDescription = findViewById(R.id.etProfileDescription);
        btnSaveProfile = findViewById(R.id.btnSaveProfile);

        // Setup Category Dropdown
        setupCategoryDropdown();

        // Load existing profile data
        loadProviderProfile();

        // Save Profile Button
        btnSaveProfile.setOnClickListener(v -> saveProviderProfile());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void setupCategoryDropdown() {
        // Create adapter with category list
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                CATEGORIES
        );

        // Set adapter to AutoCompleteTextView
        spinnerCategory.setAdapter(adapter);

        // Show dropdown when clicked
        spinnerCategory.setOnClickListener(v -> spinnerCategory.showDropDown());

        // Optional: Set threshold to 0 so it shows all items immediately
        spinnerCategory.setThreshold(0);

        Log.d(TAG, "Category dropdown setup with " + CATEGORIES.length + " categories");
    }

    private void loadProviderProfile() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String uid = currentUser.getUid();
        Log.d(TAG, "Loading profile for provider: " + uid);

        // Disable save button while loading
        btnSaveProfile.setEnabled(false);
        btnSaveProfile.setText("Loading...");

        // Load from providers collection
        db.collection("providers").document(uid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        // Provider document exists, populate fields
                        String name = documentSnapshot.getString("name");
                        String category = documentSnapshot.getString("category");
                        Long price = documentSnapshot.getLong("price");
                        String description = documentSnapshot.getString("description");

                        if (name != null) etProfileName.setText(name);
                        if (category != null) {
                            spinnerCategory.setText(category, false); // false = don't filter
                            Log.d(TAG, "Set category to: " + category);
                        }
                        if (price != null) etProfilePrice.setText(String.valueOf(price));
                        if (description != null) etProfileDescription.setText(description);

                        Log.d(TAG, "Profile loaded successfully");
                    } else {
                        // Provider document doesn't exist, load name from users collection
                        Log.d(TAG, "Provider document not found, loading from users collection");
                        loadNameFromUsers(uid);
                    }

                    // Re-enable save button
                    btnSaveProfile.setEnabled(true);
                    btnSaveProfile.setText("Save Changes");
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error loading provider profile", e);

                    // Try loading name from users collection
                    loadNameFromUsers(uid);

                    // Re-enable save button
                    btnSaveProfile.setEnabled(true);
                    btnSaveProfile.setText("Save Changes");
                });
    }

    private void loadNameFromUsers(String uid) {
        db.collection("users").document(uid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String name = documentSnapshot.getString("name");
                        if (name != null) {
                            etProfileName.setText(name);
                            Log.d(TAG, "Loaded name from users: " + name);
                        }
                    }
                })
                .addOnFailureListener(e ->
                        Log.e(TAG, "Error loading name from users", e));
    }

    private void saveProviderProfile() {
        // Get input values
        String name = etProfileName.getText() != null ?
                etProfileName.getText().toString().trim() : "";
        String categoryInput = spinnerCategory.getText().toString().trim();
        String priceStr = etProfilePrice.getText() != null ?
                etProfilePrice.getText().toString().trim() : "";
        String description = etProfileDescription.getText() != null ?
                etProfileDescription.getText().toString().trim() : "";

        // Validation
        if (name.isEmpty()) {
            etProfileName.setError("Name is required");
            etProfileName.requestFocus();
            return;
        }

        if (categoryInput.isEmpty()) {
            Toast.makeText(this, "Please select a service category", Toast.LENGTH_SHORT).show();
            spinnerCategory.requestFocus();
            return;
        }

        // Validate category is from the list and get the exact category name
        String finalCategory = null;
        for (String cat : CATEGORIES) {
            if (cat.equalsIgnoreCase(categoryInput)) {
                finalCategory = cat; // Use the exact category name from list
                break;
            }
        }

        if (finalCategory == null) {
            Toast.makeText(this, "Please select a valid category from the list",
                    Toast.LENGTH_SHORT).show();
            spinnerCategory.requestFocus();
            return;
        }

        if (priceStr.isEmpty()) {
            etProfilePrice.setError("Price is required");
            etProfilePrice.requestFocus();
            return;
        }

        long price;
        try {
            price = Long.parseLong(priceStr);
            if (price <= 0) {
                etProfilePrice.setError("Price must be greater than 0");
                etProfilePrice.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            etProfilePrice.setError("Invalid price format");
            etProfilePrice.requestFocus();
            return;
        }

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        String uid = currentUser.getUid();

        // Disable button during save
        btnSaveProfile.setEnabled(false);
        btnSaveProfile.setText("Saving...");

        // Prepare provider data
        Map<String, Object> providerData = new HashMap<>();
        providerData.put("uid", uid);
        providerData.put("name", name);
        providerData.put("category", finalCategory);
        providerData.put("price", price);
        providerData.put("description", description);
        providerData.put("available", true);

        // Initialize rating fields if not exists
        providerData.put("rating", 0.0);
        providerData.put("ratingCount", 0);
        providerData.put("totalRatingSum", 0.0);

        Log.d(TAG, "Saving provider profile: " + finalCategory);

        // Final variables for lambda
        final String finalName = name;
        final String finalCategoryForLambda = finalCategory;

        // Save to providers collection (create or update)
        db.collection("providers").document(uid)
                .set(providerData, SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Provider profile saved successfully");

                    // Also update category in users collection
                    db.collection("users").document(uid)
                            .update("name", finalName, "category", finalCategoryForLambda)
                            .addOnSuccessListener(aVoid2 -> {
                                Toast.makeText(ProfileActivity.this,
                                        "Profile updated successfully!", Toast.LENGTH_SHORT).show();
                                btnSaveProfile.setEnabled(true);
                                btnSaveProfile.setText("Save Changes");
                                finish();
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Error updating user category", e);
                                // Still show success since provider data was saved
                                Toast.makeText(ProfileActivity.this,
                                        "Profile updated successfully!", Toast.LENGTH_SHORT).show();
                                btnSaveProfile.setEnabled(true);
                                btnSaveProfile.setText("Save Changes");
                                finish();
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error saving provider profile", e);
                    Toast.makeText(ProfileActivity.this,
                            "Failed to update profile: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    btnSaveProfile.setEnabled(true);
                    btnSaveProfile.setText("Save Changes");
                });
    }
}