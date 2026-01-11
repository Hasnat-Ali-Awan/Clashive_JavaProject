package com.example.clashive.ui.tournament;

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
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.clashive.R;
import com.example.clashive.databinding.DialogTournamentPlayersBinding;
import com.example.clashive.databinding.FragmentTournamentsBinding;
import com.example.clashive.firebase.AuthManager;
import com.example.clashive.firebase.FirestoreManager;
import com.example.clashive.models.Tournament;
import com.example.clashive.models.User;
import com.example.clashive.repositories.TournamentRepository;
import com.example.clashive.ui.profile.ProfileFragment;
import com.example.clashive.viewmodels.TournamentsListViewModel;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.firebase.firestore.FieldValue;

import java.util.ArrayList;
import java.util.List;

public class TournamentsFragment extends Fragment {

    private FragmentTournamentsBinding binding;
    private TournamentsAdapter adapter;
    private TournamentsListViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentTournamentsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(TournamentsListViewModel.class);

        setupRecyclerView();
        setupSearchAndFilters();
        setupClickListeners();
        observeViewModel();

        // Initial visual state
        updateChipVisuals(binding.chipAll.getId());
    }

    private void observeViewModel() {
        binding.lottieLoading.setVisibility(View.VISIBLE);
        viewModel.getFilteredTournaments().observe(getViewLifecycleOwner(), list -> {
            binding.lottieLoading.setVisibility(View.GONE);
            adapter.updateList(list);

            if (list.isEmpty()) {
                binding.emptyState.setVisibility(View.VISIBLE);
                // binding.lottieEmpty.playAnimation(); // Auto-plays by default
            } else {
                binding.emptyState.setVisibility(View.GONE);
            }
        });
    }

    private void setupRecyclerView() {
        adapter = new TournamentsAdapter(new ArrayList<>(), new TournamentsAdapter.OnTournamentClickListener() {
            @Override
            public void onJoinClick(Tournament tournament) {
                if (!"Solo".equalsIgnoreCase(tournament.getType())) {
                    openTournamentDetail(tournament.getId());
                } else {
                    joinTournament(tournament);
                }
            }

            @Override
            public void onLeaveClick(Tournament t) {
                leaveTournament(t);
            }

            @Override
            public void onEditClick(Tournament t) {
                openCreateFragment(t.getId());
            }

            @Override
            public void onDeleteClick(Tournament t) {
                showDeleteConfirmation(t);
            }

            @Override
            public void onPlayersCountClick(Tournament t) {
                showJoinedPlayers(t);
            }

            @Override
            public void onTournamentClick(Tournament t) {
                openTournamentDetail(t.getId());
            }
        });
        binding.rvTournaments.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvTournaments.setAdapter(adapter);
    }

    private void setupSearchAndFilters() {
        binding.etSearchTournament.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                viewModel.setSearchQuery(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.chipGroupFilters.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                binding.chipAll.setChecked(true);
                updateChipVisuals(binding.chipAll.getId());
                viewModel.setFilterMode("All Battles");
            } else {
                int checkedId = checkedIds.get(0);
                Chip chip = group.findViewById(checkedId);
                if (chip != null) {
                    viewModel.setFilterMode(chip.getText().toString());
                    updateChipVisuals(checkedId);
                }
            }
        });

        binding.swipeRefresh.setOnRefreshListener(() -> {
            // LiveData auto-updates, but we can potentially force fetch if needed.
            // For now just stop refreshing immediately as it's real-time.
            binding.swipeRefresh.setRefreshing(false);
        });
    }

    private void updateChipVisuals(int checkedId) {
        for (int i = 0; i < binding.chipGroupFilters.getChildCount(); i++) {
            Chip c = (Chip) binding.chipGroupFilters.getChildAt(i);
            if (c.getId() == checkedId) {
                c.setChipStrokeColorResource(R.color.neon_blue);
                c.setChipStrokeWidth(4f);
                c.setAlpha(1.0f);
            } else {
                c.setChipStrokeWidth(0f);
                c.setAlpha(0.5f);
            }
        }
    }

    private void setupClickListeners() {
        binding.fabCreateTournament.setOnClickListener(v -> openCreateFragment(null));
    }

    private void joinTournament(Tournament tournament) {
        String uid = AuthManager.getAuth().getUid();
        if (uid == null)
            return;

        viewModel.joinTournamentSolo(tournament.getId(), uid, tournament.getTitle(),
                new TournamentRepository.RepositoryCallback() {
                    @Override
                    public void onSuccess() {
                        if (isAdded())
                            Toast.makeText(getContext(), "Joined!", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(String message) {
                        if (isAdded())
                            Toast.makeText(getContext(), "Failed: " + message, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void leaveTournament(Tournament tournament) {
        // TODO: Move leave logic to ViewModel/Repository fully
        String uid = AuthManager.getAuth().getUid();
        if (uid == null || getContext() == null)
            return;
        new AlertDialog.Builder(getContext()).setTitle("Leave Tournament").setMessage("Are you sure?")
                .setPositiveButton("Leave", (dialog, which) -> {
                    FirestoreManager.getDB().collection("tournaments").document(tournament.getId())
                            .update("joinedPlayers", FieldValue.arrayRemove(uid))
                            .addOnSuccessListener(aVoid -> {
                                if (isAdded())
                                    Toast.makeText(getContext(), "Left tournament", Toast.LENGTH_SHORT).show();
                            });
                }).setNegativeButton("Cancel", null).show();
    }

    private void showJoinedPlayers(Tournament tournament) {
        List<String> playerIds = tournament.getJoinedPlayers();
        if (playerIds == null || playerIds.isEmpty())
            return;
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
                    if (user != null) {
                        joinedUsers.add(user);
                        playersAdapter.updateList(new ArrayList<>(joinedUsers));
                    }
                }
            });
        }
        dialog.show();
    }

    private void openUserProfile(String userId) {
        Bundle args = new Bundle();
        args.putString("userId", userId);
        androidx.navigation.Navigation.findNavController(binding.getRoot()).navigate(R.id.nav_profile, args);
    }

    private void openTournamentDetail(String tournamentId) {
        Bundle args = new Bundle();
        args.putString("tournamentId", tournamentId);
        androidx.navigation.Navigation.findNavController(binding.getRoot()).navigate(R.id.nav_tournament_detail, args);
    }

    private void showDeleteConfirmation(Tournament tournament) {
        if (getContext() == null)
            return;
        new AlertDialog.Builder(getContext()).setTitle("Delete Tournament").setMessage("Permanent action. Continue?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    viewModel.deleteTournament(tournament.getId(), new TournamentRepository.RepositoryCallback() {
                        @Override
                        public void onSuccess() {
                            if (isAdded())
                                Toast.makeText(getContext(), "Deleted", Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onError(String message) {
                            if (isAdded())
                                Toast.makeText(getContext(), "Failed: " + message, Toast.LENGTH_SHORT).show();
                        }
                    });
                }).setNegativeButton("Cancel", null).show();
    }

    private void openCreateFragment(@Nullable String tournamentId) {
        Bundle args = new Bundle();
        if (tournamentId != null) {
            args.putString("tournamentId", tournamentId);
        }
        androidx.navigation.Navigation.findNavController(binding.getRoot()).navigate(R.id.nav_create_tournament, args);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
