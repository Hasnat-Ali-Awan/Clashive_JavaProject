package com.example.clashive;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.clashive.databinding.FragmentHomeBinding;
import com.example.clashive.firebase.AuthManager;
import com.example.clashive.firebase.StatsRepository;
import com.example.clashive.firebase.UserRepository;
import com.example.clashive.models.PlayerStats;
import com.example.clashive.models.User;
import com.google.firebase.auth.FirebaseUser;

import java.text.SimpleDateFormat;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private UserRepository userRepository;
    private StatsRepository statsRepository;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        userRepository = UserRepository.getInstance();
        statsRepository = StatsRepository.getInstance();

        setupClickListeners();
        loadUserData();
    }

    private void setupClickListeners() {
        binding.ivProfileBadge.setOnClickListener(v -> {
            if (getActivity() instanceof HomeActivity) {
                ((HomeActivity) getActivity()).navigateToProfile();
            }
        });

        binding.ivHomeNotifications.setOnClickListener(v -> {
            getParentFragmentManager().beginTransaction()
                    .replace(R.id.nav_host_fragment, new NotificationsFragment())
                    .addToBackStack(null)
                    .commit();
        });
    }

    private void loadUserData() {
        FirebaseUser firebaseUser = AuthManager.getAuth().getCurrentUser();
        if (firebaseUser == null) return;

        String userId = firebaseUser.getUid();

        userRepository.getUser(userId).observe(getViewLifecycleOwner(), user -> {
            if (user != null) updateUserUI(user);
        });

        statsRepository.getPlayerStats(userId).observe(getViewLifecycleOwner(), stats -> {
            if (stats != null) updateStatsUI(stats);
        });
    }

    private void updateUserUI(User user) {
        binding.tvWelcome.setText(getString(R.string.welcome_user, user.getUsername()));
        binding.tvUsername.setText(user.getUsername());
        binding.tvPubgId.setText(getString(R.string.pubg_id_format, user.getPubgId()));

        // Load profile image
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
        Glide.with(this)
                .load(user.getBestProfileImage())
                .placeholder(R.drawable.ic_profile)
                .circleCrop()
                .into(binding.ivProfileBadge);
    }

    private void updateStatsUI(PlayerStats stats) {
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

        setRankColor(stats.getCurrentRank());
    }

    private void setRankColor(String rank) {
        if (getContext() == null || rank == null) return;
        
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
        binding.tvRank.setTextColor(getResources().getColor(color, null));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
