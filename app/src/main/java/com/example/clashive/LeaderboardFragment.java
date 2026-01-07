package com.example.clashive;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.clashive.databinding.FragmentLeaderboardBinding;
import com.example.clashive.databinding.ItemLeaderboardBinding;
import com.example.clashive.firebase.AuthManager;
import com.example.clashive.firebase.FirestoreManager;
import com.example.clashive.models.PlayerStats;
import com.google.firebase.firestore.AggregateSource;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class LeaderboardFragment extends Fragment {

    private static final String TAG = "LeaderboardFragment";
    private FragmentLeaderboardBinding binding;
    private LeaderboardAdapter adapter;
    private List<PlayerStats> statsList;
    
    private String currentFilterField = "kdRatio";
    private String currentStatLabel = "K/D Ratio";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentLeaderboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        statsList = new ArrayList<>();
        adapter = new LeaderboardAdapter(statsList);

        binding.rvLeaderboard.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvLeaderboard.setAdapter(adapter);

        setupFilters();
        fetchLeaderboard();
    }

    private void setupFilters() {
        binding.chipGroupFilters.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (binding == null || checkedIds.isEmpty()) return;

            int id = checkedIds.get(0);
            if (id == R.id.chipKd) {
                currentFilterField = "kdRatio";
                currentStatLabel = "K/D Ratio";
            } else if (id == R.id.chipWins) {
                currentFilterField = "wins";
                currentStatLabel = "Total Wins";
            } else if (id == R.id.chipWinRate) {
                currentFilterField = "winRate";
                currentStatLabel = "Win Rate";
            } else if (id == R.id.chipKills) {
                currentFilterField = "kills";
                currentStatLabel = "Total Kills";
            }
            fetchLeaderboard();
        });
    }

    private void fetchLeaderboard() {
        if (binding == null) return;
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.tvNoData.setVisibility(View.GONE);

        FirestoreManager.getDB().collection("playerStats")
                .orderBy(currentFilterField, Query.Direction.DESCENDING)
                // Stable sort for ties
                .orderBy("userId", Query.Direction.ASCENDING)
                .limit(20)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (binding == null || !isAdded()) return;
                    binding.progressBar.setVisibility(View.GONE);

                    List<PlayerStats> fetchedStats = queryDocumentSnapshots.toObjects(PlayerStats.class);
                    adapter.updateList(fetchedStats, currentStatLabel);

                    if (fetchedStats.isEmpty()) {
                        binding.tvNoData.setVisibility(View.VISIBLE);
                    }
                    
                    updateMyPosition();
                })
                .addOnFailureListener(e -> {
                    if (binding == null) return;
                    binding.progressBar.setVisibility(View.GONE);
                    Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void updateMyPosition() {
        String myUid = AuthManager.getAuth().getUid();
        if (myUid == null || binding == null) return;

        // 1. Check if user is in the currently displayed Top 20
        List<PlayerStats> top20 = adapter.getStatsList();
        for (int i = 0; i < top20.size(); i++) {
            if (myUid.equals(top20.get(i).getUserId())) {
                showMyPosition(top20.get(i), i + 1);
                return;
            }
        }

        // 2. If not in Top 20, fetch from server with tie-breaking logic
        FirestoreManager.getDB().collection("playerStats").document(myUid).get()
                .addOnSuccessListener(doc -> {
                    if (!isAdded() || binding == null || !doc.exists()) return;
                    PlayerStats myStats = doc.toObject(PlayerStats.class);
                    if (myStats == null) return;

                    Number myValue;
                    switch (currentFilterField) {
                        case "wins": myValue = myStats.getWins(); break;
                        case "winRate": myValue = myStats.getWinRate(); break;
                        case "kills": myValue = myStats.getKills(); break;
                        default: myValue = myStats.getKdRatio();
                    }

                    // Count strictly higher
                    FirestoreManager.getDB().collection("playerStats")
                            .whereGreaterThan(currentFilterField, myValue)
                            .count().get(AggregateSource.SERVER)
                            .addOnSuccessListener(higher -> {
                                // Count ties with lower UID (stable sort)
                                FirestoreManager.getDB().collection("playerStats")
                                        .whereEqualTo(currentFilterField, myValue)
                                        .whereLessThan("userId", myUid)
                                        .count().get(AggregateSource.SERVER)
                                        .addOnSuccessListener(ties -> {
                                            int rank = (int) (higher.getCount() + ties.getCount() + 1);
                                            showMyPosition(myStats, rank);
                                        });
                            });
                });
    }

    private void showMyPosition(PlayerStats stats, int rank) {
        if (binding == null || !isAdded()) return;
        binding.myPositionCard.setVisibility(View.VISIBLE);
        ItemLeaderboardBinding itemBinding = binding.myPositionItem;
        LeaderboardAdapter.ViewHolder holder = new LeaderboardAdapter.ViewHolder(itemBinding);
        holder.bind(stats, rank, currentStatLabel);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
