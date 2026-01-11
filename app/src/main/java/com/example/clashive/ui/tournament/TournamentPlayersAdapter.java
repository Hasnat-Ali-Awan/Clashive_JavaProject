package com.example.clashive.ui.tournament;
import com.example.clashive.R;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.clashive.databinding.ItemTournamentPlayerBinding;
import com.example.clashive.models.User;
import java.util.ArrayList;
import java.util.List;

public class TournamentPlayersAdapter extends RecyclerView.Adapter<TournamentPlayersAdapter.ViewHolder> {

    private List<User> playerList;
    private OnPlayerClickListener listener;

    public interface OnPlayerClickListener {
        void onPlayerClick(User user);
    }

    public TournamentPlayersAdapter(List<User> playerList, OnPlayerClickListener listener) {
        this.playerList = playerList != null ? playerList : new ArrayList<>();
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTournamentPlayerBinding binding = ItemTournamentPlayerBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(playerList.get(position));
    }

    @Override
    public int getItemCount() {
        return playerList.size();
    }

    public void updateList(List<User> newList) {
        this.playerList = newList != null ? newList : new ArrayList<>();
        notifyDataSetChanged();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemTournamentPlayerBinding binding;

        ViewHolder(ItemTournamentPlayerBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(User user) {
            binding.tvPlayerName.setText(user.getDisplayName());
            binding.tvPlayerPubgId.setText("ID: " + (user.getPubgId() != null ? user.getPubgId() : "N/A"));

            // Check for profile image in order: Base64 -> URL -> Default Avatar
            String base64 = user.getProfileImageBase64();
            if (base64 != null && !base64.isEmpty()) {
                try {
                    byte[] decodedBytes = Base64.decode(base64, Base64.DEFAULT);
                    Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                    binding.ivPlayerProfile.setImageBitmap(bitmap);
                } catch (Exception e) {
                    loadPlaceholder(user);
                }
            } else {
                loadPlaceholder(user);
            }

            binding.btnViewProfile.setOnClickListener(v -> {
                if (listener != null) listener.onPlayerClick(user);
            });
            
            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onPlayerClick(user);
            });
        }

        private void loadPlaceholder(User user) {
            Glide.with(itemView.getContext())
                    .load(user.getBestProfileImage())
                    .placeholder(R.drawable.ic_profile)
                    .error(R.drawable.ic_profile)
                    .circleCrop()
                    .into(binding.ivPlayerProfile);
        }
    }
}
