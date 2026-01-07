package com.example.clashive;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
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

        binding.getRoot().setOnApplyWindowInsetsListener((v, insets) -> {
            WindowInsets systemInsets = (WindowInsets) insets;
            int statusBarHeight = systemInsets.getSystemWindowInsetTop();
            
            View spacer = binding.statusBarSpacer;
            ViewGroup.LayoutParams params = spacer.getLayoutParams();
            params.height = statusBarHeight;
            spacer.setLayoutParams(params);
            
            return insets;
        });

        setupNavigation();
        setupBackPressed();

        if (savedInstanceState == null) {
            loadFragment(new HomeFragment(), "Clashive", false);
        }
    }

    private void setupNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            
            // Clear the backstack when switching tabs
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

    /**
     * Public method to navigate to profile tab from fragments
     */
    public void navigateToProfile() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_profile);
    }

    private void loadFragment(Fragment fragment, String title, boolean showToolbar) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.nav_host_fragment, fragment)
                .commit();
        
        binding.tvToolbarTitle.setText(title);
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
