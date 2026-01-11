package com.example.clashive.ui.leaderboard;
import com.example.clashive.R;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.clashive.databinding.ItemLeaderboardBinding;
import com.example.clashive.models.PlayerStats;

import java.util.List;
import java.util.Locale;

public class LeaderboardAdapter extends RecyclerView.Adapter<LeaderboardAdapter.ViewHolder> {

    private List<PlayerStats> statsList;
    private String currentStatLabel = "K/D Ratio";

    public LeaderboardAdapter(List<PlayerStats> statsList) {
        this.statsList = statsList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemLeaderboardBinding binding = ItemLeaderboardBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PlayerStats stats = statsList.get(position);
        holder.bind(stats, position + 1, currentStatLabel);
    }

    @Override
    public int getItemCount() {
        return statsList != null ? statsList.size() : 0;
    }

    // RESOLVED: Re-added missing getter for rank calculation
    public List<PlayerStats> getStatsList() {
        return statsList;
    }

    public void updateList(List<PlayerStats> newList, String statLabel) {
        this.statsList = newList;
        this.currentStatLabel = statLabel;
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemLeaderboardBinding binding;

        public ViewHolder(ItemLeaderboardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(PlayerStats stats, int rank, String statLabel) {
            binding.tvRank.setText(String.valueOf(rank));
            binding.tvPlayerName.setText(stats.getUsername() != null ? stats.getUsername() : "Player");
            binding.tvPlayerRank.setText(stats.getCurrentRank() != null ? stats.getCurrentRank() : "Bronze");
            binding.tvStatLabel.setText(statLabel);

            String imageUrl = stats.getProfileImageBase64();
            if (imageUrl != null && !imageUrl.isEmpty()) {
                if (imageUrl.startsWith("http")) {
                    Glide.with(itemView.getContext())
                            .load(imageUrl)
                            .placeholder(R.drawable.ic_profile)
                            .error(R.drawable.ic_profile)
                            .circleCrop()
                            .into(binding.ivPlayerProfile);
                } else {
                    try {
                        byte[] decodedBytes = Base64.decode(imageUrl, Base64.DEFAULT);
                        Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                        Glide.with(itemView.getContext())
                                .load(bitmap)
                                .placeholder(R.drawable.ic_profile)
                                .circleCrop()
                                .into(binding.ivPlayerProfile);
                    } catch (Exception e) {
                        binding.ivPlayerProfile.setImageResource(R.drawable.ic_profile);
                    }
                }
            } else {
                binding.ivPlayerProfile.setImageResource(R.drawable.ic_profile);
            }

            switch (statLabel) {
                case "K/D Ratio":
                    binding.tvStatValue.setText(String.format(Locale.getDefault(), "%.2f", stats.getKdRatio()));
                    break;
                case "Total Wins":
                    binding.tvStatValue.setText(String.valueOf(stats.getWins()));
                    break;
                case "Win Rate":
                    binding.tvStatValue.setText(String.format(Locale.getDefault(), "%.1f%%", stats.getWinRate()));
                    break;
                case "Total Kills":
                    binding.tvStatValue.setText(String.valueOf(stats.getKills()));
                    break;
                default:
                    binding.tvStatValue.setText(String.format(Locale.getDefault(), "%.2f", stats.getKdRatio()));
            }

            int rankColor;
            if (rank == 1) rankColor = 0xFFFFD700;
            else if (rank == 2) rankColor = 0xFFC0C0C0;
            else if (rank == 3) rankColor = 0xFFCD7F32;
            else rankColor = 0xFF8E99A2;
            binding.tvRank.setTextColor(rankColor);
        }
    }
}
