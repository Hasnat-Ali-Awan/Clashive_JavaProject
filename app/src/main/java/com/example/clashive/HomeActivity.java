package com.example.clashive;

import android.os.Bundle;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.example.clashive.databinding.ActivityHomeBinding;

public class HomeActivity extends AppCompatActivity {

    private ActivityHomeBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        
        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Handle Top Insets (Notch/Status Bar) for the AppBar
        ViewCompat.setOnApplyWindowInsetsListener(binding.appBar, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, systemBars.top, 0, 0);
            return insets;
        });

        // Handle Bottom Insets (Navigation Bar) for the NavCard
        ViewCompat.setOnApplyWindowInsetsListener(binding.navCard, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            // Adjust margin to sit above the system navigation bar
            androidx.constraintlayout.widget.ConstraintLayout.LayoutParams params = 
                (androidx.constraintlayout.widget.ConstraintLayout.LayoutParams) v.getLayoutParams();
            params.bottomMargin = systemBars.bottom + 24 * (int) getResources().getDisplayMetrics().density;
            v.setLayoutParams(params);
            return insets;
        });

        setupNavigation();
        setupBackPressed();
        setupNotifications();

        if (savedInstanceState == null) {
            // Updated: Default load without toolbar if needed, but fragment is correctly constrained
            loadFragment(new HomeFragment(), "Clashive", false);
        }
    }

    private void setupNotifications() {
        binding.ivNotifications.setOnClickListener(v -> loadFragment(new NotificationsFragment(), "Notifications", true));
    }

    private void setupNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            
            getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);

            if (itemId == R.id.nav_home) {
                loadFragment(new HomeFragment(), "Clashive", false);
                return true;
            } else if (itemId == R.id.nav_tournaments) {
                loadFragment(new TournamentsFragment(), "Tournaments", true);
                return true;
            } else if (itemId == R.id.nav_leaderboard) {
                loadFragment(new LeaderboardFragment(), "Leaderboard", true);
                return true;
            } else if (itemId == R.id.nav_profile) {
                loadFragment(new ProfileFragment(), "Profile", true);
                return true;
            }
            return false;
        });
    }

    public void navigateToProfile() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_profile);
    }

    private void loadFragment(Fragment fragment, String title, boolean showToolbar) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.nav_host_fragment, fragment)
                .addToBackStack(null)
                .commit();
        
        binding.tvToolbarTitle.setText(title);
        // The fragment container starts below appBar, so we just toggle visibility
        binding.appBar.setVisibility(showToolbar ? View.VISIBLE : View.GONE);
    }

    private void setupBackPressed() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
                    getSupportFragmentManager().popBackStack();
                } else if (binding.bottomNavigation.getSelectedItemId() != R.id.nav_home) {
                    binding.bottomNavigation.setSelectedItemId(R.id.nav_home);
                } else {
                    moveTaskToBack(true);
                }
            }
        });
    }
}
