package com.example.kaamwale.services;

import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kaamwale.R;
import com.example.kaamwale.adapters.ProviderAdapter; // FirestoreRecyclerAdapter
import com.example.kaamwale.adapters.ProviderListAdapter; // Custom ListAdapter
import com.example.kaamwale.models.Provider;
import com.firebase.ui.firestore.FirestoreRecyclerOptions;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ServiceListActivity extends AppCompatActivity {

    private static final String TAG = "ServiceListActivity";
    private RecyclerView recyclerView;
    private ProviderAdapter firestoreAdapter; // Renamed to clarify it's for Firestore queries
    private ProviderListAdapter listAdapter; // New adapter for in-memory lists
    private FirebaseFirestore db;
    private Spinner spinnerSortBy;

    private GeoPoint currentUserLocation; // Store user's location
    private String currentCategory; // Store the category from intent
    private String currentSearchQuery; // Store the search query from intent
    private String currentSortOption = "Recommended"; // Default sort option
    private List<String> ALL_CATEGORIES = Arrays.asList("Electrician", "Plumber", "Mechanic", "Tutor", "Carpenter", "Cleaner", "Technician");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_service_list);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Services");
        }

        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        db = FirebaseFirestore.getInstance();

        currentCategory = getIntent().getStringExtra("category");
        currentSearchQuery = getIntent().getStringExtra("searchQuery");

        Log.d(TAG, "onCreate: currentCategory = " + currentCategory + ", currentSearchQuery = " + currentSearchQuery);

        if (getSupportActionBar() != null) {
            if (currentCategory != null && !currentCategory.isEmpty()) {
                getSupportActionBar().setTitle(currentCategory + " Services");
            } else if (currentSearchQuery != null && !currentSearchQuery.isEmpty()) {
                getSupportActionBar().setTitle("Search Results for '" + currentSearchQuery + "'");
            } else {
                getSupportActionBar().setTitle("All Services");
            }
        }

        // Retrieve user's location if passed
        if (getIntent().hasExtra("userLat") && getIntent().hasExtra("userLon")) {
            double lat = getIntent().getDoubleExtra("userLat", 0.0);
            double lon = getIntent().getDoubleExtra("userLon", 0.0);
            currentUserLocation = new GeoPoint(lat, lon);
            Log.d(TAG, "onCreate: Received user location: " + lat + ", " + lon);
        } else {
            Log.w(TAG, "onCreate: No user location received. Distance sorting/display will not work.");
            currentUserLocation = null;
        }

        // Setup Spinner for sorting
        spinnerSortBy = findViewById(R.id.spinnerSortBy);
        ArrayAdapter<CharSequence> spinnerAdapter = ArrayAdapter.createFromResource(this,
                R.array.sort_options, android.R.layout.simple_spinner_item);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSortBy.setAdapter(spinnerAdapter);

        spinnerSortBy.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                currentSortOption = parent.getItemAtPosition(position).toString();
                Log.d(TAG, "onItemSelected: Sort option selected: " + currentSortOption);
                loadProviders(currentSortOption);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Do nothing
            }
        });

        // Initial load of providers
        loadProviders(currentSortOption);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish(); // Handle the back button in the toolbar
        return true;
    }

    private void loadProviders(String sortOption) {
        Log.d(TAG, "loadProviders: Called with sortOption = " + sortOption + ", category = " + currentCategory + ", searchQuery = " + currentSearchQuery);

        Query baseQuery = db.collection("providers"); // Initialize baseQuery here
        boolean isNameSearchQuery = false; // Track if this is a name-based search

        if (currentCategory != null && !currentCategory.isEmpty()) {
            baseQuery = db.collection("providers").whereEqualTo("category", currentCategory);
            Log.d(TAG, "loadProviders: Base query for category: " + currentCategory);
        } else if (currentSearchQuery != null && !currentSearchQuery.isEmpty()) {
            // NEW SEARCH LOGIC: Prioritize category match, then fallback to name search
            String normalizedSearchQuery = currentSearchQuery.toLowerCase();
            boolean isCategorySearch = false;
            for (String category : ALL_CATEGORIES) {
                if (category.toLowerCase().equals(normalizedSearchQuery)) {
                    baseQuery = db.collection("providers").whereEqualTo("category", category);
                    Log.d(TAG, "loadProviders: Search query matched category: " + category);
                    isCategorySearch = true;
                    break;
                }
            }
            if (!isCategorySearch) {
                // Name-based search - set flag and handle specially
                isNameSearchQuery = true;
                Log.d(TAG, "loadProviders: Name-based search detected: " + currentSearchQuery);
            }
        } else {
            Log.d(TAG, "loadProviders: Base query for all providers.");
        }

        // Stop any active Firestore listener before potentially switching adapters
        if (firestoreAdapter != null) {
            firestoreAdapter.stopListening();
            firestoreAdapter = null; // Clear reference
            Log.d(TAG, "loadProviders: Stopped and cleared existing firestoreAdapter listener.");
        }
        if (listAdapter != null) {
            listAdapter = null; // Clear reference
            Log.d(TAG, "loadProviders: Cleared existing listAdapter reference.");
        }

        // Handle name-based search queries with in-memory filtering
        if (isNameSearchQuery) {
            Log.d(TAG, "loadProviders: Fetching all providers for name-based search filtering.");
            fetchAndFilterByName(currentSearchQuery, sortOption);
            return;
        }

        // Apply sorting based on selected option (for category or all providers)
        switch (sortOption) {
            case "Rating (Highest)":
                baseQuery = baseQuery.orderBy("rating", Query.Direction.DESCENDING);
                Log.d(TAG, "loadProviders: Sorting by Rating (Highest).");
                setupFirestoreAdapter(baseQuery);
                break;
            case "Price (Lowest)":
                baseQuery = baseQuery.orderBy("price", Query.Direction.ASCENDING);
                Log.d(TAG, "loadProviders: Sorting by Price (Lowest).");
                setupFirestoreAdapter(baseQuery);
                break;
            case "Distance (Nearest)":
                Log.d(TAG, "loadProviders: Sorting by Distance (Nearest) - fetching all for in-memory sort.");
                fetchAndSortProvidersByDistance(baseQuery);
                break;
            case "Recommended":
            default:
                baseQuery = baseQuery.orderBy("name", Query.Direction.ASCENDING);
                Log.d(TAG, "loadProviders: Sorting by Recommended (default: Name Ascending).");
                setupFirestoreAdapter(baseQuery);
                break;
        }
    }

    // NEW METHOD: Fetch all providers and filter by name in-memory
    private void fetchAndFilterByName(String searchQuery, String sortOption) {
        Log.d(TAG, "fetchAndFilterByName: Fetching all providers for name filtering with query: " + searchQuery);

        db.collection("providers").get().addOnSuccessListener(queryDocumentSnapshots -> {
            List<Provider> providers = new ArrayList<>();
            String lowerSearchQuery = searchQuery.toLowerCase();

            for (var document : queryDocumentSnapshots) {
                Provider provider = document.toObject(Provider.class);
                if (provider != null && provider.getName() != null) {
                    // Case-insensitive name filtering (contains or startsWith)
                    String providerName = provider.getName().toLowerCase();
                    if (providerName.startsWith(lowerSearchQuery) || providerName.contains(lowerSearchQuery)) {
                        providers.add(provider);
                        Log.d(TAG, "fetchAndFilterByName: Matched provider: " + provider.getName());
                    }
                }
            }

            Log.d(TAG, "fetchAndFilterByName: Found " + providers.size() + " providers matching '" + searchQuery + "'");

            if (providers.isEmpty()) {
                Toast.makeText(this, "No providers found matching '" + searchQuery + "'", Toast.LENGTH_SHORT).show();
            }

            // Apply the current sort option
            applyInMemorySorting(providers, sortOption);

        }).addOnFailureListener(e -> {
            Log.e(TAG, "fetchAndFilterByName: Error fetching providers", e);
            Toast.makeText(this, "Error searching providers.", Toast.LENGTH_SHORT).show();
        });
    }

    // NEW METHOD: Apply sorting to in-memory provider list
    private void applyInMemorySorting(List<Provider> providers, String sortOption) {
        Log.d(TAG, "applyInMemorySorting: Sorting " + providers.size() + " providers by: " + sortOption);

        switch (sortOption) {
            case "Rating (Highest)":
                Collections.sort(providers, (p1, p2) -> Double.compare(p2.getRating(), p1.getRating()));
                Log.d(TAG, "applyInMemorySorting: Sorted by rating descending");
                break;

            case "Price (Lowest)":
                Collections.sort(providers, (p1, p2) -> Double.compare(p1.getPrice(), p2.getPrice()));
                Log.d(TAG, "applyInMemorySorting: Sorted by price ascending");
                break;

            case "Distance (Nearest)":
                if (currentUserLocation != null) {
                    // Calculate distances first
                    for (Provider provider : providers) {
                        if (provider.getLocation() != null) {
                            float[] results = new float[1];
                            Location.distanceBetween(
                                    currentUserLocation.getLatitude(),
                                    currentUserLocation.getLongitude(),
                                    provider.getLocation().getLatitude(),
                                    provider.getLocation().getLongitude(),
                                    results
                            );
                            provider.setDistance(results[0]);
                        }
                    }
                    // Sort by distance
                    Collections.sort(providers, (p1, p2) -> {
                        if (p1.getDistance() == null && p2.getDistance() == null) return 0;
                        if (p1.getDistance() == null) return 1;
                        if (p2.getDistance() == null) return -1;
                        return Float.compare(p1.getDistance(), p2.getDistance());
                    });
                    Log.d(TAG, "applyInMemorySorting: Sorted by distance");
                } else {
                    Toast.makeText(this, "Location not available for distance sorting.", Toast.LENGTH_SHORT).show();
                    // Fall through to default (name) sorting
                    Collections.sort(providers, (p1, p2) -> {
                        String n1 = p1.getName() != null ? p1.getName() : "";
                        String n2 = p2.getName() != null ? p2.getName() : "";
                        return n1.compareToIgnoreCase(n2);
                    });
                }
                break;

            case "Recommended":
            default:
                Collections.sort(providers, (p1, p2) -> {
                    String n1 = p1.getName() != null ? p1.getName() : "";
                    String n2 = p2.getName() != null ? p2.getName() : "";
                    return n1.compareToIgnoreCase(n2);
                });
                Log.d(TAG, "applyInMemorySorting: Sorted by name ascending");
                break;
        }

        setupProviderListAdapter(providers);
    }

    private void setupFirestoreAdapter(Query query) {
        Log.d(TAG, "setupFirestoreAdapter: Setting up Firestore adapter.");
        FirestoreRecyclerOptions<Provider> options = new FirestoreRecyclerOptions.Builder<Provider>()
                .setQuery(query, Provider.class)
                .build();

        if (firestoreAdapter == null) {
            firestoreAdapter = new ProviderAdapter(options, currentUserLocation, provider -> {
                Log.d(TAG, "Provider clicked (Firestore Adapter): " + provider.getName() + ", UID: " + provider.getUid());
                Intent intent = new Intent(ServiceListActivity.this, ProviderProfileActivity.class);
                intent.putExtra("providerUid", provider.getUid());
                startActivity(intent);
            });
            recyclerView.setAdapter(firestoreAdapter);
            Log.d(TAG, "setupFirestoreAdapter: New FirestoreAdapter created and set.");
        } else {
            firestoreAdapter.updateOptions(options);
            Log.d(TAG, "setupFirestoreAdapter: Existing FirestoreAdapter updated.");
        }
        firestoreAdapter.startListening();
        Log.d(TAG, "setupFirestoreAdapter: FirestoreAdapter started listening.");
        // Ensure the other adapter is null/not active if this one is.
        if (listAdapter != null) {
            listAdapter = null; // Clear reference if not used
            Log.d(TAG, "setupFirestoreAdapter: Cleared listAdapter reference.");
        }
    }

    private void setupProviderListAdapter(List<Provider> providers) {
        Log.d(TAG, "setupProviderListAdapter: Setting up List adapter with " + providers.size() + " providers.");
        if (listAdapter == null) {
            listAdapter = new ProviderListAdapter(providers, currentUserLocation, provider -> {
                Log.d(TAG, "Provider clicked (List Adapter): " + provider.getName() + ", UID: " + provider.getUid());
                Intent intent = new Intent(ServiceListActivity.this, ProviderProfileActivity.class);
                intent.putExtra("providerUid", provider.getUid());
                startActivity(intent);
            });
            recyclerView.setAdapter(listAdapter);
            Log.d(TAG, "setupProviderListAdapter: New ProviderListAdapter created and set.");
        } else {
            listAdapter.updateList(providers);
            Log.d(TAG, "setupProviderListAdapter: Existing ProviderListAdapter updated.");
        }
        // Ensure the other adapter is null/not active if this one is.
        if (firestoreAdapter != null) {
            firestoreAdapter.stopListening(); // Stop listening explicitly
            firestoreAdapter = null; // Clear reference if not used
            Log.d(TAG, "setupProviderListAdapter: Stopped firestoreAdapter and cleared reference.");
        }
    }

    private void fetchAndSortProvidersByDistance(Query baseQuery) {
        Log.d(TAG, "fetchAndSortProvidersByDistance: Fetching providers from Firestore for distance calculation.");
        if (currentUserLocation == null) {
            Toast.makeText(this, "Cannot sort by distance: Location not available.", Toast.LENGTH_SHORT).show();
            Log.w(TAG, "fetchAndSortProvidersByDistance: User location is null, falling back to default sort.");
            setupFirestoreAdapter(baseQuery.orderBy("name")); // Fallback to default sort
            return;
        }

        baseQuery.get().addOnSuccessListener(queryDocumentSnapshots -> {
            List<Provider> providers = new ArrayList<>();
            for (var document : queryDocumentSnapshots) {
                Provider provider = document.toObject(Provider.class);
                if (provider != null && provider.getLocation() != null) {
                    // Calculate distance for each provider
                    float[] results = new float[1];
                    Location.distanceBetween(
                            currentUserLocation.getLatitude(),
                            currentUserLocation.getLongitude(),
                            provider.getLocation().getLatitude(),
                            provider.getLocation().getLongitude(),
                            results
                    );
                    provider.setDistance(results[0]); // Store distance in Provider model
                    providers.add(provider);
                } else if (provider != null) {
                    Log.w(TAG, "Provider " + provider.getName() + " has null location, cannot calculate distance.");
                    providers.add(provider); // Still add, but without distance for sorting
                } else {
                    Log.w(TAG, "Skipping null provider document.");
                }
            }

            Log.d(TAG, "fetchAndSortProvidersByDistance: Fetched " + providers.size() + " providers. Sorting in-memory.");

            // Sort in-memory by distance
            Collections.sort(providers, (p1, p2) -> {
                // Handle null locations gracefully for sorting (nulls last)
                if (p1.getDistance() == null && p2.getDistance() == null) return 0;
                if (p1.getDistance() == null) return 1;
                if (p2.getDistance() == null) return -1;
                return Float.compare(p1.getDistance(), p2.getDistance());
            });

            setupProviderListAdapter(providers);
            Toast.makeText(this, "Sorted by distance (in-memory).", Toast.LENGTH_SHORT).show();
            Log.d(TAG, "fetchAndSortProvidersByDistance: In-memory sorting complete and listAdapter updated.");

        }).addOnFailureListener(e -> {
            Log.e(TAG, "fetchAndSortProvidersByDistance: Error fetching providers for distance sort", e);
            Toast.makeText(this, "Error sorting by distance.", Toast.LENGTH_SHORT).show();
            setupFirestoreAdapter(baseQuery.orderBy("name")); // Fallback
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart: Activity starting. firestoreAdapter: " + (firestoreAdapter != null) + ", listAdapter: " + (listAdapter != null));
        // Only start listening if a firestoreAdapter is currently active
        if (firestoreAdapter != null) {
            firestoreAdapter.startListening();
            Log.d(TAG, "onStart: firestoreAdapter started listening.");
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop: Activity stopping. firestoreAdapter: " + (firestoreAdapter != null) + ", listAdapter: " + (listAdapter != null));
        // Stop listening for the active firestoreAdapter
        if (firestoreAdapter != null) {
            firestoreAdapter.stopListening();
            Log.d(TAG, "onStop: firestoreAdapter stopped listening.");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "onDestroy: Activity destroying. firestoreAdapter: " + (firestoreAdapter != null) + ", listAdapter: " + (listAdapter != null));
        if (firestoreAdapter != null) {
            firestoreAdapter.stopListening();
            firestoreAdapter = null;
            Log.d(TAG, "onDestroy: firestoreAdapter stopped and cleared.");
        }
        if (listAdapter != null) {
            listAdapter = null;
            Log.d(TAG, "onDestroy: listAdapter cleared.");
        }
    }
}