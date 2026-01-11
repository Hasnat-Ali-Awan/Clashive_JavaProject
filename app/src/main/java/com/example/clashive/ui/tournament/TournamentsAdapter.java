package com.example.clashive.ui.tournament;
import com.example.clashive.R;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.clashive.databinding.ItemTournamentBinding;
import com.example.clashive.models.Tournament;
import com.example.clashive.firebase.AuthManager;
import java.util.ArrayList;
import java.util.List;

public class TournamentsAdapter extends RecyclerView.Adapter<TournamentsAdapter.ViewHolder> {

    private List<Tournament> tournamentList;
    private OnTournamentClickListener listener;

    public interface OnTournamentClickListener {
        void onJoinClick(Tournament tournament);
        void onLeaveClick(Tournament tournament);
        void onEditClick(Tournament tournament);
        void onDeleteClick(Tournament tournament);
        void onPlayersCountClick(Tournament tournament);
        void onTournamentClick(Tournament tournament);
    }

    public TournamentsAdapter(List<Tournament> tournamentList, OnTournamentClickListener listener) {
        this.tournamentList = tournamentList != null ? tournamentList : new ArrayList<>();
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTournamentBinding binding = ItemTournamentBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(tournamentList.get(position));
    }

    @Override
    public int getItemCount() {
        return tournamentList.size();
    }

    public void updateList(List<Tournament> newList) {
        this.tournamentList = newList != null ? newList : new ArrayList<>();
        notifyDataSetChanged();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemTournamentBinding binding;

        ViewHolder(ItemTournamentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Tournament tournament) {
            if (tournament == null) return;

            // Safety checks for text fields
            binding.tvTournamentTitle.setText(tournament.getTitle() != null ? tournament.getTitle() : "Untitled Tournament");
            
            String map = tournament.getMapName() != null ? tournament.getMapName() : "Erangel";
            binding.tvMap.setText(map.toUpperCase());
            
            binding.tvCreator.setText("Host: " + (tournament.getCreatorName() != null ? tournament.getCreatorName() : "Unknown"));
            
            String prize = tournament.getPrizeWinner() != null ? tournament.getPrizeWinner() : "TBD";
            binding.tvPrizePool.setText("🏆 Winner: " + prize);
            
            String rules = tournament.getRules() != null ? tournament.getRules() : "Standard Rules Apply";
            binding.tvRulesSummary.setText("Rules: " + rules);
            
            // Safety check for joined players list
            List<String> joinedList = tournament.getJoinedPlayers();
            if (joinedList == null) joinedList = new ArrayList<>();
            
            int joinedCount = joinedList.size();
            binding.tvPlayerCount.setText("Players: " + joinedCount + "/" + tournament.getMaxPlayers());
            
            // Make player count clickable to show joined players
            binding.tvPlayerCount.setClickable(true);
            binding.tvPlayerCount.setFocusable(true);

            String currentUid = AuthManager.getAuth().getUid();
            if (currentUid == null) currentUid = "";

            boolean isCreator = currentUid.equals(tournament.getCreatorId());
            boolean isJoined = joinedList.contains(currentUid);

            binding.btnDelete.setVisibility(isCreator ? View.VISIBLE : View.GONE);
            binding.btnEdit.setVisibility(isCreator ? View.VISIBLE : View.GONE);
            
            if (isJoined) {
                binding.btnJoin.setVisibility(View.GONE);
                binding.btnLeave.setVisibility(View.VISIBLE);
            } else {
                binding.btnJoin.setVisibility(View.VISIBLE);
                binding.btnLeave.setVisibility(View.GONE);
                
                if (joinedCount >= tournament.getMaxPlayers()) {
                    binding.btnJoin.setText("FULL");
                    binding.btnJoin.setEnabled(false);
                    binding.btnJoin.setAlpha(0.6f);
                } else {
                    binding.btnJoin.setText("JOIN");
                    binding.btnJoin.setEnabled(true);
                    binding.btnJoin.setAlpha(1.0f);
                }
            }

            binding.btnJoin.setOnClickListener(v -> { if(listener != null) listener.onJoinClick(tournament); });
            binding.btnLeave.setOnClickListener(v -> { if(listener != null) listener.onLeaveClick(tournament); });
            binding.btnEdit.setOnClickListener(v -> { if(listener != null) listener.onEditClick(tournament); });
            binding.btnDelete.setOnClickListener(v -> { if(listener != null) listener.onDeleteClick(tournament); });
            binding.tvPlayerCount.setOnClickListener(v -> { if(listener != null) listener.onPlayersCountClick(tournament); });
            
            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onTournamentClick(tournament);
            });
        }
    }
}
