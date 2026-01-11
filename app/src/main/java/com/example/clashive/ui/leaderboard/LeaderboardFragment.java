package com.example.clashive.ui.leaderboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.clashive.R;
import com.example.clashive.databinding.FragmentLeaderboardBinding;
import com.example.clashive.databinding.ItemLeaderboardBinding;
import com.example.clashive.firebase.AuthManager;
import com.example.clashive.firebase.StatsRepository;
import com.example.clashive.models.PlayerStats;
import com.example.clashive.viewmodels.LeaderboardViewModel;

import java.util.ArrayList;
import java.util.List;

public class LeaderboardFragment extends Fragment {

    private FragmentLeaderboardBinding binding;
    private LeaderboardAdapter adapter;
    private LeaderboardViewModel viewModel;

    private String currentStatLabel = "K/D Ratio";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentLeaderboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(LeaderboardViewModel.class);

        adapter = new LeaderboardAdapter(new ArrayList<>());
        binding.rvLeaderboard.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvLeaderboard.setAdapter(adapter);

        setupFilters();
        setupObservers();

        // Trigger initial load if not already loaded (ViewModel handles it on init, but
        // we can force refresh if needed or just let it be)
    }

    private void setupFilters() {
        binding.chipGroupFilters.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (binding == null || checkedIds.isEmpty())
                return;

            int id = checkedIds.get(0);
            String field = "kdRatio";

            if (id == R.id.chipKd) {
                field = "kdRatio";
                currentStatLabel = "K/D Ratio";
            } else if (id == R.id.chipWins) {
                field = "wins";
                currentStatLabel = "Total Wins";
            } else if (id == R.id.chipWinRate) {
                field = "winRate";
                currentStatLabel = "Win Rate";
            } else if (id == R.id.chipKills) {
                field = "kills";
                currentStatLabel = "Total Kills";
            }

            viewModel.setFilter(field);
        });
    }

    private void setupObservers() {
        viewModel.getIsLoading().observe(getViewLifecycleOwner(), isLoading -> {
            if (binding == null)
                return;
            binding.progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
            if (isLoading)
                binding.tvNoData.setVisibility(View.GONE);
        });

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null)
                Toast.makeText(getContext(), error, Toast.LENGTH_SHORT).show();
        });

        viewModel.getLeaderboardList().observe(getViewLifecycleOwner(), list -> {
            if (binding == null)
                return;
            adapter.updateList(list, currentStatLabel);
            binding.tvNoData.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);

            checkMyPosition(list);
        });

        viewModel.getUserRank().observe(getViewLifecycleOwner(), rankInfo -> {
            if (binding != null && isAdded()) {
                showMyPosition(rankInfo);
            }
        });
    }

    private void checkMyPosition(List<PlayerStats> list) {
        String myUid = AuthManager.getAuth().getUid();
        if (myUid == null)
            return;

        // Check if user is in top 20
        for (int i = 0; i < list.size(); i++) {
            if (myUid.equals(list.get(i).getUserId())) {
                // If in top 20, show using that data directly without extra query
                // But for simplicity of MVVM structure, we can just use the same show logic
                // Or we can construct a RankInfo object here.
                // Let's rely on the separate calculation method for consistency or optimize
                // here?
                // Optimization:
                PlayerStats stats = list.get(i);
                Number val = getValue(stats);
                viewModel.setUserRank(i + 1, val);
                return;
            }
        }

        // If not in top 20, fetch stats and calculate rank
        StatsRepository.getInstance().getPlayerStats(myUid).observe(getViewLifecycleOwner(), stats -> {
            if (stats != null) {
                Number val = getValue(stats);
                viewModel.calculateUserRank(myUid, val);
            }
        });
    }

    private Number getValue(PlayerStats stats) {
        if (currentStatLabel.contains("Wins"))
            return stats.getWins();
        if (currentStatLabel.equals("Win Rate"))
            return stats.getWinRate();
        if (currentStatLabel.contains("Kills"))
            return stats.getKills();
        return stats.getKdRatio();
    }

    private void showMyPosition(LeaderboardViewModel.RankingInfo info) {
        if (binding == null)
            return;
        binding.myPositionCard.setVisibility(View.VISIBLE);
        ItemLeaderboardBinding itemBinding = binding.myPositionItem;

        // We need 'stats' object to bind to ViewHolder, but we only have rank/value
        // here.
        // The ViewHolder expects PlayerStats. We can create a dummy or fetch real
        // stats.
        // Or refactor Adapter to take (name, image, value, rank).
        // For now, let's fetch current user stats to display name/image properly.
        String myUid = AuthManager.getAuth().getUid();
        StatsRepository.getInstance().getPlayerStats(myUid).observe(getViewLifecycleOwner(), stats -> {
            if (stats != null) {
                LeaderboardAdapter.ViewHolder holder = new LeaderboardAdapter.ViewHolder(itemBinding);
                holder.bind(stats, info.rank, currentStatLabel);
                // Override value display if needed since 'stats' might be stale compared to
                // 'info.value'?
                // Usually stats is single source of truth so it matches.
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
