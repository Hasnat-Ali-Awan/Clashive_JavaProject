package com.example.clashive.ui.home;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.example.clashive.R;
import com.example.clashive.databinding.ActivityHomeBinding;

public class HomeActivity extends AppCompatActivity {

    private ActivityHomeBinding binding;
    private NavController navController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setupWindowInsets();
        setupNavigation();
    }

    private void setupNavigation() {
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);

        if (navHostFragment != null) {
            navController = navHostFragment.getNavController();
            NavigationUI.setupWithNavController(binding.bottomNavigation, navController);

            navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
                binding.tvToolbarTitle.setText(destination.getLabel());
                boolean isTopLevelDestination = destination.getId() == R.id.nav_home ||
                        destination.getId() == R.id.nav_tournaments ||
                        destination.getId() == R.id.nav_leaderboard ||
                        destination.getId() == R.id.nav_profile;

                binding.appBar.setVisibility(isTopLevelDestination ? View.VISIBLE : View.GONE);
                binding.navCard.setVisibility(isTopLevelDestination ? View.VISIBLE : View.GONE);
            });

            binding.ivNotifications.setOnClickListener(v -> {
                navController.navigate(R.id.nav_notifications);
            });
        }
    }

    // Explicit public method to navigate if needed by fragments (though usage
    // should be minimized)
    public void navigateToProfile() {
        if (navController != null) {
            binding.bottomNavigation.setSelectedItemId(R.id.nav_profile);
        }
    }

    private void setupWindowInsets() {
        // Handle Top Insets (Notch/Status Bar) for the AppBar
        ViewCompat.setOnApplyWindowInsetsListener(binding.appBar, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, systemBars.top, 0, 0);
            return insets;
        });

        // Handle Bottom Insets (Navigation Bar) for the NavCard
        ViewCompat.setOnApplyWindowInsetsListener(binding.navCard, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            androidx.constraintlayout.widget.ConstraintLayout.LayoutParams params = (androidx.constraintlayout.widget.ConstraintLayout.LayoutParams) v
                    .getLayoutParams();
            params.bottomMargin = systemBars.bottom + 24 * (int) getResources().getDisplayMetrics().density;
            v.setLayoutParams(params);
            return insets;
        });
    }
}
