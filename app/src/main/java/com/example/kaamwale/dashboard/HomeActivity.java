package com.example.kaamwale.dashboard;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.IntentSender;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Looper;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.EditText;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kaamwale.R;
import com.example.kaamwale.adapters.CategoryAdapter;
import com.example.kaamwale.auth.LoginActivity;
import com.example.kaamwale.auth.RoleSelectActivity;
import com.example.kaamwale.chat.ChatListActivity;
import com.example.kaamwale.models.Booking;
import com.example.kaamwale.models.Notification;
import com.example.kaamwale.models.User;
import com.example.kaamwale.services.BookingHistoryActivity;
import com.example.kaamwale.services.BookingRequestsActivity;
import com.example.kaamwale.services.ChatbotActivity;
import com.example.kaamwale.services.NotificationListActivity;
import com.example.kaamwale.services.ProfileActivity;
import com.example.kaamwale.services.ServiceListActivity;
import com.example.kaamwale.services.UserProfileActivity;
import com.google.android.gms.common.api.ResolvableApiException;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.LocationSettingsRequest;
import com.google.android.gms.location.LocationSettingsResponse;
import com.google.android.gms.location.SettingsClient;
import com.google.android.gms.tasks.Task;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.ListenerRegistration;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class HomeActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private static final String TAG = "HomeActivity";
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;
    private static final int REQUEST_CHECK_SETTINGS = 1002;

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private Toolbar toolbar;
    private RecyclerView categoryRecyclerView;
    private CategoryAdapter categoryAdapter;
    private EditText etSearch;

    private LinearLayout btnEditProfile;

    // Quick Action Buttons
    private LinearLayout btnBookingHistory;
    private LinearLayout btnChat;

    private TextView headerUserName, headerUserEmail, headerBookedProviders, headerServicesCompleted;
    private TextView tvUserNameHome; // NEW: Main home page user name
    private ImageView headerProfilePic;

    private TextView notificationBadge;
    private MenuItem notificationMenuItem;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private FusedLocationProviderClient fusedLocationClient;
    private LocationRequest locationRequest;
    private LocationCallback locationCallback;
    private ListenerRegistration notificationsListener;

    private String currentUserRole;
    private GeoPoint currentUserLocation;

    private int unreadNotificationCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        createLocationRequest();
        createLocationCallback();

        // Toolbar Setup
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(false); // Hide default back button
            getSupportActionBar().setTitle("");
        }

        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.nav_view);

        // Setup ActionBarDrawerToggle for hamburger menu
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this,
                drawerLayout,
                toolbar,
                R.string.navigation_drawer_open,
                R.string.navigation_drawer_close
        );
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        navigationView.setNavigationItemSelectedListener(this);

        // Get header views
        View headerView = navigationView.getHeaderView(0);
        headerUserName = headerView.findViewById(R.id.textViewUserName);
        headerUserEmail = headerView.findViewById(R.id.textViewUserEmail);
        headerProfilePic = headerView.findViewById(R.id.imageViewProfilePic);
        headerBookedProviders = headerView.findViewById(R.id.textViewBookedProviders);
        headerServicesCompleted = headerView.findViewById(R.id.textViewServicesCompleted);

        // Main content views
        categoryRecyclerView = findViewById(R.id.categoryRecyclerView);
        etSearch = findViewById(R.id.etSearch);
        setupSearchFunctionality();
        btnEditProfile = findViewById(R.id.btnEditProfile);

        // NEW: Get user name TextView from main home layout
        tvUserNameHome = findViewById(R.id.tvUserName);

        // NEW: Get Quick Action buttons
        btnBookingHistory = findViewById(R.id.btnBookingHistory);
        btnChat = findViewById(R.id.btnChat);

        // Set up Category RecyclerView
        List<String> categories = Arrays.asList("Electrician", "Plumber","Mechanic", "Tutor", "Carpenter", "Cleaner", "Technician");
        List<Integer> categoryIcons = Arrays.asList(
                R.drawable.electrician_logo,
                R.drawable.plumber_logo,
                R.drawable.mechanic_logo,
                R.drawable.tutor_logo,
                R.drawable.carpenter_logo,
                R.drawable.cleaner_logo,
                R.drawable.technician_logo
        );
        categoryAdapter = new CategoryAdapter(this, categories, categoryIcons);
        categoryRecyclerView.setLayoutManager(new GridLayoutManager(this, 2));
        categoryRecyclerView.setAdapter(categoryAdapter);

        categoryAdapter.setOnCategoryClickListener(categoryName -> {
            Log.d(TAG, "Category clicked: " + categoryName);
            Intent intent = new Intent(HomeActivity.this, ServiceListActivity.class);
            intent.putExtra("category", categoryName);
            if (currentUserLocation != null) {
                intent.putExtra("userLat", currentUserLocation.getLatitude());
                intent.putExtra("userLon", currentUserLocation.getLongitude());
                Log.d(TAG, "Category click: Passing user location: " + currentUserLocation.getLatitude() + ", " + currentUserLocation.getLongitude());
            } else {
                Log.w(TAG, "Category click: User location is null, not passing for distance sorting.");
            }
            startActivity(intent);
        });

        loadUserDataAndPopulateHeader();
        checkLocationSettingsAndPermissions();

        // Edit Profile button
        btnEditProfile.setOnClickListener(v -> {
            if ("provider".equals(currentUserRole)) {
                startActivity(new Intent(HomeActivity.this, ProfileActivity.class));
            } else if ("customer".equals(currentUserRole)) {
                startActivity(new Intent(HomeActivity.this, UserProfileActivity.class));
            }
        });

        // NEW: Booking History Quick Action
        btnBookingHistory.setOnClickListener(v -> {
            startActivity(new Intent(HomeActivity.this, BookingHistoryActivity.class));
        });

        // NEW: Chat Quick Action
        btnChat.setOnClickListener(v -> {
            if ("provider".equals(currentUserRole)) {
                startActivity(new Intent(HomeActivity.this, ChatListActivity.class));
            } else {
                Toast.makeText(this, "Chat feature available for providers only", Toast.LENGTH_SHORT).show();
            }
        });

        // Search functionality
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                String query = etSearch.getText().toString().trim();
                if (query.isEmpty()) return true;

                Intent intent = new Intent(HomeActivity.this, ServiceListActivity.class);
                intent.putExtra("searchQuery", query);

                if (currentUserLocation != null) {
                    intent.putExtra("userLat", currentUserLocation.getLatitude());
                    intent.putExtra("userLon", currentUserLocation.getLongitude());
                }

                startActivity(intent);
                return true;
            }
            return false;
        });
        // AI Chatbot Assistant Button
        LinearLayout btnChatbotAssistant = findViewById(R.id.btnChatbotAssistant);
        btnChatbotAssistant.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, ChatbotActivity.class);
            // Optional: Pass category for specialized help
            // intent.putExtra("category", "Electrician");
            startActivity(intent);
        });
    }


    private void setupSearchFunctionality() {
        // Search on keyboard action
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch();
                return true;
            }
            return false;
        });

        // Optional: Add search icon click listener for better UX
        ImageView searchIcon = findViewById(R.id.ivSearchIcon);
        if (searchIcon != null) {
            searchIcon.setOnClickListener(v -> performSearch());
        }
    }

    private void performSearch() {
        String query = etSearch.getText().toString().trim();

        // Validate search query
        if (query.isEmpty()) {
            Toast.makeText(this, "Please enter a search term", Toast.LENGTH_SHORT).show();
            etSearch.requestFocus();
            return;
        }

        // Check minimum length
        if (query.length() < 2) {
            Toast.makeText(this, "Search term must be at least 2 characters",
                    Toast.LENGTH_SHORT).show();
            etSearch.requestFocus();
            return;
        }

        // Close keyboard
        hideKeyboard();

        // Clear focus from EditText
        etSearch.clearFocus();

        Log.d(TAG, "Performing search for: " + query);

        // Start ServiceListActivity with search query
        Intent intent = new Intent(HomeActivity.this, ServiceListActivity.class);
        intent.putExtra("searchQuery", query.toLowerCase()); // Normalize to lowercase

        // Pass user location if available
        if (currentUserLocation != null) {
            intent.putExtra("userLat", currentUserLocation.getLatitude());
            intent.putExtra("userLon", currentUserLocation.getLongitude());
            Log.d(TAG, "Search with location: " + currentUserLocation.getLatitude() +
                    ", " + currentUserLocation.getLongitude());
        } else {
            Log.w(TAG, "Search without location data");
        }

        startActivity(intent);
    }

    private void hideKeyboard() {
        View view = this.getCurrentFocus();
        if (view != null) {
            InputMethodManager imm = (InputMethodManager)
                    getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
            }
        }
    }
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_home_toolbar, menu);
        notificationMenuItem = menu.findItem(R.id.action_notifications);
        if (notificationMenuItem != null) {
            View actionView = notificationMenuItem.getActionView();
            if (actionView != null) {
                notificationBadge = actionView.findViewById(R.id.notification_badge);
                actionView.setOnClickListener(v -> onOptionsItemSelected(notificationMenuItem));
            }
        }
        updateNotificationBadge();
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_notifications) {
            startActivity(new Intent(HomeActivity.this, NotificationListActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopLocationUpdates();
        stopNotificationsListener();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadUserDataAndPopulateHeader();
        checkLocationSettingsAndPermissions();
        startNotificationsListener();
    }

    private void createLocationRequest() {
        locationRequest = LocationRequest.create();
        locationRequest.setInterval(TimeUnit.SECONDS.toMillis(10));
        locationRequest.setFastestInterval(TimeUnit.SECONDS.toMillis(5));
        locationRequest.setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);
        Log.d(TAG, "createLocationRequest: LocationRequest created.");
    }

    private void createLocationCallback() {
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                if (locationResult == null) {
                    Log.w(TAG, "onLocationResult: LocationResult is null.");
                    return;
                }
                for (Location location : locationResult.getLocations()) {
                    if (location != null) {
                        currentUserLocation = new GeoPoint(location.getLatitude(), location.getLongitude());
                        Log.d(TAG, "onLocationResult: Active Location Update: " + currentUserLocation.getLatitude() + ", " + currentUserLocation.getLongitude());
                        updateUserLocationInFirestore(currentUserLocation);
                    }
                }
            }
        };
        Log.d(TAG, "createLocationCallback: LocationCallback created.");
    }

    private void checkLocationSettingsAndPermissions() {
        Log.d(TAG, "checkLocationSettingsAndPermissions: Checking location settings and permissions.");
        LocationSettingsRequest.Builder builder = new LocationSettingsRequest.Builder().addLocationRequest(locationRequest);
        SettingsClient client = LocationServices.getSettingsClient(this);
        Task<LocationSettingsResponse> task = client.checkLocationSettings(builder.build());

        task.addOnSuccessListener(locationSettingsResponse -> {
            Log.d(TAG, "checkLocationSettingsAndPermissions: Location settings are satisfied.");
            requestLocationPermissions();
        });

        task.addOnFailureListener(e -> {
            if (e instanceof ResolvableApiException) {
                Log.w(TAG, "checkLocationSettingsAndPermissions: Location settings NOT satisfied, needs resolution.");
                try {
                    ResolvableApiException resolvable = (ResolvableApiException) e;
                    resolvable.startResolutionForResult(HomeActivity.this, REQUEST_CHECK_SETTINGS);
                } catch (IntentSender.SendIntentException sendEx) {
                    Log.e(TAG, "checkLocationSettingsAndPermissions: Error starting resolution for location settings: ", sendEx);
                }
            } else {
                Log.e(TAG, "checkLocationSettingsAndPermissions: Unexpected error checking location settings: ", e);
                Toast.makeText(HomeActivity.this, "Location services are required.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void requestLocationPermissions() {
        Log.d(TAG, "requestLocationPermissions: Requesting location permissions.");
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Log.d(TAG, "requestLocationPermissions: Permission not granted, requesting now.");
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
        } else {
            Log.d(TAG, "requestLocationPermissions: Permission already granted, starting location updates.");
            startLocationUpdates();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "onRequestPermissionsResult: Location permission granted.");
                startLocationUpdates();
            } else {
                Log.w(TAG, "onRequestPermissionsResult: Location permission denied.");
                Toast.makeText(this, "Location permission denied. Services may not be sorted by distance.", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CHECK_SETTINGS) {
            if (resultCode == RESULT_OK) {
                Log.d(TAG, "onActivityResult: Location settings enabled by user.");
                requestLocationPermissions();
            } else {
                Log.w(TAG, "onActivityResult: Location settings NOT enabled by user.");
                Toast.makeText(this, "Location services not enabled. Cannot get location.", Toast.LENGTH_LONG).show();
            }
        }
    }

    @SuppressLint("MissingPermission")
    private void startLocationUpdates() {
        Log.d(TAG, "startLocationUpdates: Starting active location updates.");
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
            Log.d(TAG, "startLocationUpdates: Active location updates started.");
        } else {
            Log.e(TAG, "startLocationUpdates: Location permission not granted, cannot start updates.");
        }
    }

    private void stopLocationUpdates() {
        Log.d(TAG, "stopLocationUpdates: Stopping active location updates.");
        fusedLocationClient.removeLocationUpdates(locationCallback);
        Log.d(TAG, "stopLocationUpdates: Active location updates stopped.");
    }

    private void updateUserLocationInFirestore(GeoPoint geoPoint) {
        FirebaseUser firebaseUser = mAuth.getCurrentUser();
        if (firebaseUser != null) {
            db.collection("users").document(firebaseUser.getUid())
                    .update("location", geoPoint)
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "User location updated in Firestore."))
                    .addOnFailureListener(e -> Log.e(TAG, "Error updating user location in Firestore", e));
        }
    }

    private void loadUserDataAndPopulateHeader() {
        FirebaseUser firebaseUser = mAuth.getCurrentUser();
        if (firebaseUser == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        String uid = firebaseUser.getUid();
        Log.d(TAG, "loadUserDataAndPopulateHeader: Current Firebase User UID: " + uid);

        DocumentReference userDocRef = db.collection("users").document(uid);

        userDocRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                User user = documentSnapshot.toObject(User.class);
                if (user != null) {
                    currentUserRole = user.getRole();
                    Log.d(TAG, "loadUserDataAndPopulateHeader: Fetched user role: " + currentUserRole);

                    if (user.getLocation() != null) {
                        currentUserLocation = user.getLocation();
                        Log.d(TAG, "loadUserDataAndPopulateHeader: User location from Firestore: " + currentUserLocation.getLatitude() + ", " + currentUserLocation.getLongitude());
                    } else {
                        Log.w(TAG, "loadUserDataAndPopulateHeader: User document has null location in Firestore. Will try to update.");
                    }

                    // Get user's name with fallback
                    String userName = "Guest User";
                    if (user.getName() != null && !user.getName().trim().isEmpty()) {
                        userName = user.getName();
                    } else if (firebaseUser.getDisplayName() != null && !firebaseUser.getDisplayName().trim().isEmpty()) {
                        userName = firebaseUser.getDisplayName();
                    } else if (user.getEmail() != null && !user.getEmail().trim().isEmpty()) {
                        // Use first part of email as fallback
                        userName = user.getEmail().split("@")[0];
                    }

                    Log.d(TAG, "loadUserDataAndPopulateHeader: Setting user name: " + userName);

                    // Set user name in navigation header
                    headerUserName.setText(userName);
                    headerUserEmail.setText(user.getEmail());

                    // NEW: Set user name on main home page
                    if (tvUserNameHome != null) {
                        tvUserNameHome.setText("Hello, " + userName + "!");
                        Log.d(TAG, "loadUserDataAndPopulateHeader: Set home page user name to: " + userName);
                    } else {
                        Log.w(TAG, "loadUserDataAndPopulateHeader: tvUserNameHome is null");
                    }

                    // Show/hide edit profile button
                    if ("provider".equals(currentUserRole) || "customer".equals(currentUserRole)) {
                        btnEditProfile.setVisibility(View.VISIBLE);
                    } else {
                        btnEditProfile.setVisibility(View.GONE);
                    }

                    // Show/hide chat button based on role
                    if ("provider".equals(currentUserRole)) {
                        btnChat.setVisibility(View.VISIBLE);
                    } else {
                        btnChat.setVisibility(View.GONE);
                    }

                    updateNavigationMenuVisibility(currentUserRole);
                    loadBookingStats(uid, currentUserRole);
                }
            } else {
                Log.w(TAG, "loadUserDataAndPopulateHeader: User document does not exist.");
                startActivity(new Intent(HomeActivity.this, RoleSelectActivity.class));
                finish();
            }
        }).addOnFailureListener(e -> {
            Toast.makeText(HomeActivity.this, "Failed to load user data.", Toast.LENGTH_SHORT).show();
            Log.e(TAG, "loadUserDataAndPopulateHeader: Error loading user data: ", e);
        });
    }

    private void updateNavigationMenuVisibility(String role) {
        MenuItem navProviderRequests = navigationView.getMenu().findItem(R.id.nav_provider_requests);
        MenuItem navMyChats = navigationView.getMenu().findItem(R.id.nav_my_chats);

        if ("provider".equals(role)) {
            navProviderRequests.setVisible(true);
            navMyChats.setVisible(true);
        } else {
            navProviderRequests.setVisible(false);
            navMyChats.setVisible(false);
        }
    }

    private void loadBookingStats(String uid, String role) {
        if ("customer".equals(role)) {
            db.collection("bookings")
                    .whereEqualTo("customerId", uid)
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        int totalBookings = queryDocumentSnapshots.size();
                        int completedBookings = 0;
                        for (var doc : queryDocumentSnapshots) {
                            Booking booking = doc.toObject(Booking.class);
                            if (booking != null && "completed".equals(booking.getStatus())) {
                                completedBookings++;
                            }
                        }
                        headerBookedProviders.setText("Booked: " + totalBookings);
                        headerServicesCompleted.setText("Completed: " + completedBookings);
                    });
        } else if ("provider".equals(role)) {
            db.collection("bookings")
                    .whereEqualTo("providerId", uid)
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        int totalRequests = queryDocumentSnapshots.size();
                        int acceptedRequests = 0;
                        int completedServices = 0;
                        for (var doc : queryDocumentSnapshots) {
                            Booking booking = doc.toObject(Booking.class);
                            if (booking != null) {
                                if ("accepted".equals(booking.getStatus())) {
                                    acceptedRequests++;
                                }
                                if ("completed".equals(booking.getStatus())) {
                                    completedServices++;
                                }
                            }
                        }
                        headerBookedProviders.setText("Requests: " + totalRequests);
                        headerServicesCompleted.setText("Completed: " + completedServices);
                    });
        } else {
            headerBookedProviders.setText("Booked: N/A");
            headerServicesCompleted.setText("Completed: N/A");
        }
    }

    private void startNotificationsListener() {
        FirebaseUser firebaseUser = mAuth.getCurrentUser();
        if (firebaseUser == null) {
            stopNotificationsListener();
            return;
        }

        if (notificationsListener == null) {
            notificationsListener = db.collection("notifications")
                    .whereEqualTo("userId", firebaseUser.getUid())
                    .whereEqualTo("read", false)
                    .addSnapshotListener((snapshots, e) -> {
                        if (e != null) {
                            Log.w(TAG, "Notifications listener failed.", e);
                            return;
                        }

                        if (snapshots != null) {
                            unreadNotificationCount = snapshots.size();
                            Log.d(TAG, "Unread notifications count updated: " + unreadNotificationCount);
                            updateNotificationBadge();
                        }
                    });
            Log.d(TAG, "Started notifications listener.");
        }
    }

    private void stopNotificationsListener() {
        if (notificationsListener != null) {
            notificationsListener.remove();
            notificationsListener = null;
            Log.d(TAG, "Stopped notifications listener.");
        }
    }

    private void updateNotificationBadge() {
        if (notificationBadge != null) {
            if (unreadNotificationCount > 0) {
                notificationBadge.setText(String.valueOf(Math.min(unreadNotificationCount, 99)));
                notificationBadge.setVisibility(View.VISIBLE);
                Log.d(TAG, "Notification badge shown with count: " + unreadNotificationCount);
            } else {
                notificationBadge.setVisibility(View.GONE);
                Log.d(TAG, "Notification badge hidden (no unread notifications)");
            }
        } else {
            Log.w(TAG, "Notification badge view is null");
        }
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.nav_home) {
            // Already on Home screen
        } else if (id == R.id.nav_profile) {
            if ("provider".equals(currentUserRole)) {
                startActivity(new Intent(HomeActivity.this, ProfileActivity.class));
            }
        } else if (id == R.id.nav_booking_history) {
            startActivity(new Intent(HomeActivity.this, BookingHistoryActivity.class));
        } else if (id == R.id.nav_provider_requests) {
            startActivity(new Intent(HomeActivity.this, BookingRequestsActivity.class));
        } else if (id == R.id.nav_my_chats) {
            startActivity(new Intent(HomeActivity.this, ChatListActivity.class));
        } else if (id == R.id.nav_notifications) {
            startActivity(new Intent(HomeActivity.this, NotificationListActivity.class));
        } else if (id == R.id.nav_settings) {
            Toast.makeText(this, "Settings Clicked", Toast.LENGTH_SHORT).show();
        } else if (id == R.id.nav_logout) {
            mAuth.signOut();
            Intent intent = new Intent(HomeActivity.this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        }

        drawerLayout.closeDrawer(navigationView);
        return true;
    }

    @Override
    public void onBackPressed() {
        if (drawerLayout.isDrawerOpen(navigationView)) {
            drawerLayout.closeDrawer(navigationView);
        } else {
            super.onBackPressed();
        }
    }
}