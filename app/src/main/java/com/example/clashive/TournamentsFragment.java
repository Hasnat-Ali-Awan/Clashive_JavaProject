package com.example.clashive;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.clashive.databinding.DialogTournamentPlayersBinding;
import com.example.clashive.databinding.FragmentTournamentsBinding;
import com.example.clashive.firebase.AuthManager;
import com.example.clashive.firebase.FirestoreManager;
import com.example.clashive.models.Tournament;
import com.example.clashive.models.User;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class TournamentsFragment extends Fragment {

    private FragmentTournamentsBinding binding;
    private TournamentsAdapter adapter;
    private List<Tournament> allTournaments = new ArrayList<>();
    private List<Tournament> filteredList = new ArrayList<>();
    private ListenerRegistration tournamentListener;
    
    private String currentSearchQuery = "";
    private String currentFilterMode = "All Battles";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentTournamentsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupRecyclerView();
        setupSearchAndFilters();
        listenForTournaments();
        setupClickListeners();
        
        // Initial visual state for All Battles
        updateChipVisuals(binding.chipAll.getId());
    }

    private void setupRecyclerView() {
        adapter = new TournamentsAdapter(filteredList, new TournamentsAdapter.OnTournamentClickListener() {
            @Override
            public void onJoinClick(Tournament tournament) {
                if (!"Solo".equalsIgnoreCase(tournament.getType())) {
                    openTournamentDetail(tournament.getId());
                } else {
                    joinTournament(tournament);
                }
            }
            @Override public void onLeaveClick(Tournament t) { leaveTournament(t); }
            @Override public void onEditClick(Tournament t) { openCreateFragment(t.getId()); }
            @Override public void onDeleteClick(Tournament t) { showDeleteConfirmation(t); }
            @Override public void onPlayersCountClick(Tournament t) { showJoinedPlayers(t); }
            @Override public void onTournamentClick(Tournament t) { openTournamentDetail(t.getId()); }
        });
        binding.rvTournaments.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvTournaments.setAdapter(adapter);
    }

    private void setupSearchAndFilters() {
        binding.etSearchTournament.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s.toString().toLowerCase().trim();
                applyFilters();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.chipGroupFilters.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                binding.chipAll.setChecked(true);
                updateChipVisuals(binding.chipAll.getId());
                currentFilterMode = "All Battles";
            } else {
                int checkedId = checkedIds.get(0);
                Chip chip = group.findViewById(checkedId);
                if (chip != null) {
                    currentFilterMode = chip.getText().toString();
                    updateChipVisuals(checkedId);
                }
            }
            applyFilters();
        });

        binding.swipeRefresh.setOnRefreshListener(() -> {
            listenForTournaments();
            binding.swipeRefresh.setRefreshing(false);
        });
    }

    private void updateChipVisuals(int checkedId) {
        for (int i = 0; i < binding.chipGroupFilters.getChildCount(); i++) {
            Chip c = (Chip) binding.chipGroupFilters.getChildAt(i);
            if (c.getId() == checkedId) {
                // Highlight with NEON BLUE border
                c.setChipStrokeColorResource(R.color.neon_blue);
                c.setChipStrokeWidth(4f); // Thicker for better "Cool" look
                c.setAlpha(1.0f);
            } else {
                c.setChipStrokeWidth(0f);
                c.setAlpha(0.5f); // Dimmed non-selected
            }
        }
    }

    private void applyFilters() {
        filteredList.clear();
        for (Tournament t : allTournaments) {
            String title = t.getTitle() != null ? t.getTitle().toLowerCase() : "";
            String type = t.getType() != null ? t.getType() : "Solo";

            boolean matchesSearch = title.contains(currentSearchQuery);
            boolean matchesFilter = currentFilterMode.equals("All Battles") || type.equalsIgnoreCase(currentFilterMode);
            
            if (matchesSearch && matchesFilter) {
                filteredList.add(t);
            }
        }
        adapter.updateList(filteredList);
        binding.emptyState.setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void listenForTournaments() {
        if (binding == null) return;
        binding.progressBar.setVisibility(View.VISIBLE);
        
        tournamentListener = FirestoreManager.getDB().collection("tournaments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (binding == null) return;
                    binding.progressBar.setVisibility(View.GONE);
                    
                    if (error != null) {
                        if (error.getCode() == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                            fetchUnsortedTournaments();
                        }
                        return;
                    }

                    if (value != null) {
                        allTournaments = value.toObjects(Tournament.class);
                        applyFilters();
                    }
                });
    }

    private void fetchUnsortedTournaments() {
        FirestoreManager.getDB().collection("tournaments").get()
                .addOnSuccessListener(value -> {
                    if (binding == null) return;
                    allTournaments = value.toObjects(Tournament.class);
                    applyFilters();
                });
    }

    private void setupClickListeners() {
        binding.fabCreateTournament.setOnClickListener(v -> openCreateFragment(null));
    }

    private void joinTournament(Tournament tournament) {
        String uid = AuthManager.getAuth().getUid();
        if (uid == null) return;
        FirestoreManager.getDB().collection("tournaments").document(tournament.getId())
                .update("joinedPlayers", FieldValue.arrayUnion(uid))
                .addOnSuccessListener(aVoid -> {
                    if (isAdded()) Toast.makeText(getContext(), "Joined!", Toast.LENGTH_SHORT).show();
                });
    }

    private void leaveTournament(Tournament tournament) {
        String uid = AuthManager.getAuth().getUid();
        if (uid == null || getContext() == null) return;
        new AlertDialog.Builder(getContext()).setTitle("Leave Tournament").setMessage("Are you sure?")
                .setPositiveButton("Leave", (dialog, which) -> {
                    FirestoreManager.getDB().collection("tournaments").document(tournament.getId())
                            .update("joinedPlayers", FieldValue.arrayRemove(uid))
                            .addOnSuccessListener(aVoid -> {
                                if (isAdded()) Toast.makeText(getContext(), "Left tournament", Toast.LENGTH_SHORT).show();
                            });
                }).setNegativeButton("Cancel", null).show();
    }

    private void showJoinedPlayers(Tournament tournament) {
        List<String> playerIds = tournament.getJoinedPlayers();
        if (playerIds == null || playerIds.isEmpty()) return;
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        DialogTournamentPlayersBinding dialogBinding = DialogTournamentPlayersBinding.inflate(getLayoutInflater());
        dialog.setContentView(dialogBinding.getRoot());
        List<User> joinedUsers = new ArrayList<>();
        TournamentPlayersAdapter playersAdapter = new TournamentPlayersAdapter(joinedUsers, user -> {
            dialog.dismiss();
            openUserProfile(user.getUid());
        });
        dialogBinding.rvJoinedPlayers.setLayoutManager(new LinearLayoutManager(getContext()));
        dialogBinding.rvJoinedPlayers.setAdapter(playersAdapter);
        for (String uid : playerIds) {
            FirestoreManager.getDB().collection("users").document(uid).get().addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    User user = doc.toObject(User.class);
                    if (user != null) { joinedUsers.add(user); playersAdapter.updateList(new ArrayList<>(joinedUsers)); }
                }
            });
        }
        dialog.show();
    }

    private void openUserProfile(String userId) {
        ProfileFragment fragment = new ProfileFragment();
        Bundle args = new Bundle(); args.putString("userId", userId);
        fragment.setArguments(args);
        getParentFragmentManager().beginTransaction().replace(R.id.nav_host_fragment, fragment).addToBackStack(null).commit();
    }

    private void openTournamentDetail(String tournamentId) {
        TournamentDetailFragment fragment = new TournamentDetailFragment();
        Bundle args = new Bundle(); args.putString("tournamentId", tournamentId);
        fragment.setArguments(args);
        getParentFragmentManager().beginTransaction().replace(R.id.nav_host_fragment, fragment).addToBackStack(null).commit();
    }

    private void showDeleteConfirmation(Tournament tournament) {
        if (getContext() == null) return;
        new AlertDialog.Builder(getContext()).setTitle("Delete Tournament").setMessage("Permanent action. Continue?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    FirestoreManager.getDB().collection("tournaments").document(tournament.getId()).delete()
                            .addOnSuccessListener(aVoid -> { if (isAdded()) Toast.makeText(getContext(), "Deleted", Toast.LENGTH_SHORT).show(); });
                }).setNegativeButton("Cancel", null).show();
    }

    private void openCreateFragment(@Nullable String tournamentId) {
        CreateTournamentFragment fragment = new CreateTournamentFragment();
        if (tournamentId != null) { Bundle args = new Bundle(); args.putString("tournamentId", tournamentId); fragment.setArguments(args); }
        getParentFragmentManager().beginTransaction().replace(R.id.nav_host_fragment, fragment).addToBackStack(null).commit();
    }

    @Override
    public void onDestroyView() {
        if (tournamentListener != null) tournamentListener.remove();
        super.onDestroyView();
        binding = null;
    }
}
