package com.example.kaamwale;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.WindowManager;

import androidx.appcompat.app.AppCompatActivity;

import com.example.kaamwale.auth.LoginActivity;
import com.example.kaamwale.dashboard.HomeActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SplashScreenActivity extends AppCompatActivity {

    private static final String TAG = "SplashScreenActivity";
    private static final int SPLASH_SCREEN_DELAY = 2000; // 2 seconds

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Make the activity fullscreen
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN
        );
        setContentView(R.layout.activity_splash_screen); // You will create this layout next

        mAuth = FirebaseAuth.getInstance();

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            FirebaseUser currentUser = mAuth.getCurrentUser();
            if (currentUser != null) {
                // User is already logged in, go to HomeActivity
                Log.d(TAG, "User already logged in. Navigating to HomeActivity.");
                startActivity(new Intent(SplashScreenActivity.this, HomeActivity.class));
            } else {
                // No user logged in, go to LoginActivity
                Log.d(TAG, "No user logged in. Navigating to LoginActivity.");
                startActivity(new Intent(SplashScreenActivity.this, LoginActivity.class));
            }
            // Finish this activity so the user can't navigate back to it
            finish();
        }, SPLASH_SCREEN_DELAY);
    }
}
