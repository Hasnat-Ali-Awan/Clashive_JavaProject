package com.example.clashive;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.example.clashive.firebase.AuthManager;
import com.example.clashive.firebase.StatsRepository;
import com.example.clashive.firebase.UserRepository;
import com.example.clashive.models.PlayerStats;
import com.example.clashive.models.User;
import com.google.firebase.auth.FirebaseUser;

import java.text.SimpleDateFormat;
import java.util.Locale;

public class HomeActivity extends AppCompatActivity {

    private TextView tvWelcome, tvUsername, tvPubgId;
    private TextView tvKdRatio, tvMatches, tvWins, tvRank;
    private TextView tvWinRate, tvAvgDamage, tvLastUpdated;
    private ImageView ivProfile;
    private Button btnLogout, btnFindMatch, btnViewProfile;

    private UserRepository userRepository;
    private StatsRepository statsRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        initializeViews();
        initializeRepositories();
        loadUserData();
        setupClickListeners();
        setupBackPressed();
    }

    private void initializeViews() {
        tvWelcome = findViewById(R.id.tvWelcome);
        tvUsername = findViewById(R.id.tvUsername);
        tvPubgId = findViewById(R.id.tvPubgId);
        tvKdRatio = findViewById(R.id.tvKdRatio);
        tvMatches = findViewById(R.id.tvMatches);
        tvWins = findViewById(R.id.tvWins);
        tvRank = findViewById(R.id.tvRank);
        tvWinRate = findViewById(R.id.tvWinRate);
        tvAvgDamage = findViewById(R.id.tvAvgDamage);
        tvLastUpdated = findViewById(R.id.tvLastUpdated);
        ivProfile = findViewById(R.id.ivProfile);
        btnLogout = findViewById(R.id.btnLogout);
        btnFindMatch = findViewById(R.id.btnFindMatch);
        btnViewProfile = findViewById(R.id.btnViewProfile);
    }

    private void initializeRepositories() {
        userRepository = UserRepository.getInstance();
        statsRepository = StatsRepository.getInstance();
    }

    private void loadUserData() {
        FirebaseUser firebaseUser = AuthManager.getAuth().getCurrentUser();
        if (firebaseUser == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        String userId = firebaseUser.getUid();

        // Load user profile
        userRepository.getUser(userId).observe(this, user -> {
            if (user != null) {
                updateUserUI(user);
            }
        });

        // Load player stats
        statsRepository.getPlayerStats(userId).observe(this, stats -> {
            if (stats != null) {
                updateStatsUI(stats);
            }
        });
    }

    private void updateUserUI(User user) {
        tvWelcome.setText(getString(R.string.welcome_user, user.getUsername()));
        tvUsername.setText(user.getUsername());
        tvPubgId.setText(getString(R.string.pubg_id_format, user.getPubgId()));

        if (user.getProfileImageBase64() != null && !user.getProfileImageBase64().isEmpty()) {
            loadBase64Image(user.getProfileImageBase64());
        } else if (user.getProfileImageUrl() != null && !user.getProfileImageUrl().isEmpty()) {
            Glide.with(this)
                    .load(user.getProfileImageUrl())
                    .placeholder(R.drawable.ic_profile)
                    .circleCrop()
                    .into(ivProfile);
        } else {
            ivProfile.setImageResource(R.drawable.ic_profile);
        }
    }

    private void loadBase64Image(String base64String) {
        try {
            byte[] decodedBytes = Base64.decode(base64String, Base64.DEFAULT);
            Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
            ivProfile.setImageBitmap(bitmap);
        } catch (Exception e) {
            Log.e("HomeActivity", "Error loading Base64 image", e);
            ivProfile.setImageResource(R.drawable.ic_profile);
        }
    }

    private void updateStatsUI(PlayerStats stats) {
        tvKdRatio.setText(String.format(Locale.getDefault(), "%.2f", stats.getKdRatio()));
        tvMatches.setText(String.valueOf(stats.getTotalMatches()));
        tvWins.setText(String.valueOf(stats.getWins()));
        tvRank.setText(stats.getCurrentRank());
        tvWinRate.setText(String.format(Locale.getDefault(), "%.1f%%", stats.getWinRate()));
        tvAvgDamage.setText(String.valueOf(stats.getAvgDamage()));

        if (stats.getLastUpdated() != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault());
            tvLastUpdated.setText(getString(R.string.last_updated_format, sdf.format(stats.getLastUpdated())));
        } else {
            tvLastUpdated.setText(getString(R.string.last_updated_never));
        }

        setRankColor(stats.getCurrentRank());
    }

    private void setRankColor(String rank) {
        int color;
        switch (rank.toLowerCase()) {
            case "bronze": color = android.R.color.holo_orange_dark; break;
            case "silver": color = android.R.color.darker_gray; break;
            case "gold": color = android.R.color.holo_orange_light; break;
            case "platinum": color = android.R.color.holo_blue_light; break;
            case "diamond": color = android.R.color.holo_blue_bright; break;
            case "crown": color = android.R.color.holo_purple; break;
            case "ace": color = android.R.color.holo_red_light; break;
            case "conqueror": color = android.R.color.holo_red_dark; break;
            default: color = android.R.color.white;
        }
        tvRank.setTextColor(getResources().getColor(color, getTheme()));
    }

    private void setupClickListeners() {
        btnLogout.setOnClickListener(v -> logoutUser());
        btnFindMatch.setOnClickListener(v -> findMatch());
        btnViewProfile.setOnClickListener(v -> viewProfile());
        ivProfile.setOnClickListener(v -> viewProfile());
    }

    private void logoutUser() {
        AuthManager.getAuth().signOut();
        Toast.makeText(this, R.string.logged_out_success, Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(HomeActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    private void findMatch() {
        Toast.makeText(this, R.string.finding_match, Toast.LENGTH_SHORT).show();
    }

    private void viewProfile() {
        Intent intent = new Intent(HomeActivity.this, ProfileActivity.class);
        startActivity(intent);
    }

    private void setupBackPressed() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                moveTaskToBack(true);
            }
        });
    }
}
