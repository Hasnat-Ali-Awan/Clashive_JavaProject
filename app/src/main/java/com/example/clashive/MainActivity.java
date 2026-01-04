package com.example.clashive;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.clashive.firebase.AuthManager;
import com.google.firebase.auth.FirebaseUser;

public class MainActivity extends AppCompatActivity {

    private static final int SPLASH_DELAY = 5000; // 5 seconds

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Use a Handler to delay the transition to the next screen
        new Handler(Looper.getMainLooper()).postDelayed(this::checkUserStatus, SPLASH_DELAY);
    }

    private void checkUserStatus() {
        FirebaseUser currentUser = AuthManager.getAuth().getCurrentUser();
        
        Intent intent;
        if (currentUser != null && currentUser.isEmailVerified()) {
            // User is logged in and verified, go to Home
            intent = new Intent(MainActivity.this, HomeActivity.class);
        } else {
            // User not logged in or not verified, go to Login
            intent = new Intent(MainActivity.this, LoginActivity.class);
        }
        
        startActivity(intent);
        finish(); // Close splash screen so user can't go back to it
    }
}
