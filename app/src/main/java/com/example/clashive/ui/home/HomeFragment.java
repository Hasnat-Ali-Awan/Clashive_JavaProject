package com.example.clashive.ui.home;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.example.clashive.R;
import com.example.clashive.databinding.FragmentHomeBinding;
import com.example.clashive.firebase.AuthManager;
import com.example.clashive.models.PlayerStats;
import com.example.clashive.models.User;
import com.example.clashive.ui.notifications.NotificationsFragment;
import com.example.clashive.viewmodels.HomeViewModel;
import com.google.firebase.auth.FirebaseUser;

import java.text.SimpleDateFormat;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // RESOLVED: Handling status bar padding dynamically for the Home Fragment
        ViewCompat.setOnApplyWindowInsetsListener(binding.homeStatusBarSpacer, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.getLayoutParams().height = systemBars.top;
            v.requestLayout();
            return insets;
        });

        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        setupClickListeners();
        setupObservers();

        FirebaseUser currentUser = AuthManager.getAuth().getCurrentUser();
        if (currentUser != null) {
            binding.lottieLoading.setVisibility(View.VISIBLE);
            viewModel.loadDashboard(currentUser.getUid());
        }
    }

    private void setupObservers() {
        viewModel.getUser().observe(getViewLifecycleOwner(), this::updateUserUI);
        viewModel.getStats().observe(getViewLifecycleOwner(), this::updateStatsUI);
    }

    private void setupClickListeners() {
        binding.ivProfileBadge.setOnClickListener(v -> {
            androidx.navigation.Navigation.findNavController(v).navigate(R.id.nav_profile);
        });
    }

    private void updateUserUI(User user) {
        if (binding == null)
            return;
        binding.lottieLoading.setVisibility(View.GONE);
        binding.tvWelcome.setText(getString(R.string.welcome_user, user.getUsername()));
        binding.tvUsername.setText(user.getUsername());
        binding.tvPubgId.setText(getString(R.string.pubg_id_format, user.getPubgId()));

        if (user.getProfileImageBase64() != null && !user.getProfileImageBase64().isEmpty()) {
            try {
                byte[] decodedBytes = Base64.decode(user.getProfileImageBase64(), Base64.DEFAULT);
                Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                binding.ivProfileBadge.setImageBitmap(bitmap);
            } catch (Exception e) {
                loadDefaultImage(user);
            }
        } else {
            loadDefaultImage(user);
        }
    }

    private void loadDefaultImage(User user) {
        if (binding == null)
            return;
        Glide.with(this)
                .load(user.getBestProfileImage())
                .placeholder(R.drawable.ic_profile)
                .circleCrop()
                .into(binding.ivProfileBadge);
    }

    private void updateStatsUI(PlayerStats stats) {
        if (binding == null)
            return;
        binding.tvKdRatio.setText(String.format(Locale.getDefault(), "%.2f", stats.getKdRatio()));
        binding.tvMatches.setText(String.valueOf(stats.getTotalMatches()));
        binding.tvWins.setText(String.valueOf(stats.getWins()));
        binding.tvRank.setText(stats.getCurrentRank());

        if (stats.getLastUpdated() != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault());
            binding.tvLastUpdated.setText(getString(R.string.last_updated_format, sdf.format(stats.getLastUpdated())));
        } else {
            binding.tvLastUpdated.setText(getString(R.string.last_updated_never));
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
