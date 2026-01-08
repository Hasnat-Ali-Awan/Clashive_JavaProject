package com.example.clashive;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.clashive.databinding.DialogTournamentPlayersBinding;
import com.example.clashive.databinding.FragmentTournamentsBinding;
import com.example.clashive.firebase.AuthManager;
import com.example.clashive.firebase.FirestoreManager;
import com.example.clashive.models.Tournament;
import com.example.clashive.models.User;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class TournamentsFragment extends Fragment {

    private FragmentTournamentsBinding binding;
    private TournamentsAdapter adapter;
    private List<Tournament> tournamentList;
    private ListenerRegistration tournamentListener;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentTournamentsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tournamentList = new ArrayList<>();
        setupRecyclerView();
        setupClickListeners();
        listenForTournaments();
    }

    private void setupRecyclerView() {
        adapter = new TournamentsAdapter(tournamentList, new TournamentsAdapter.OnTournamentClickListener() {
            @Override
            public void onJoinClick(Tournament tournament) {
                // If it's a squad/duo tournament, navigate to detail to show squad options
                if (!"Solo".equalsIgnoreCase(tournament.getType())) {
                    openTournamentDetail(tournament.getId());
                } else {
                    joinTournament(tournament);
                }
            }

            @Override
            public void onLeaveClick(Tournament tournament) {
                leaveTournament(tournament);
            }

            @Override
            public void onEditClick(Tournament tournament) {
                openCreateFragment(tournament.getId());
            }

            @Override
            public void onDeleteClick(Tournament tournament) {
                showDeleteConfirmation(tournament);
            }

            @Override
            public void onPlayersCountClick(Tournament tournament) {
                showJoinedPlayers(tournament);
            }

            @Override
            public void onTournamentClick(Tournament tournament) {
                openTournamentDetail(tournament.getId());
            }
        });
        binding.rvTournaments.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvTournaments.setAdapter(adapter);
    }

    private void setupClickListeners() {
        binding.fabCreateTournament.setOnClickListener(v -> openCreateFragment(null));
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
                        } else {
                            if (isAdded()) Toast.makeText(getContext(), "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                        return;
                    }

                    if (value != null) {
                        tournamentList = value.toObjects(Tournament.class);
                        adapter.updateList(tournamentList);
                    }
                });
    }

    private void fetchUnsortedTournaments() {
        FirestoreManager.getDB().collection("tournaments")
                .get()
                .addOnSuccessListener(value -> {
                    if (binding == null) return;
                    tournamentList = value.toObjects(Tournament.class);
                    adapter.updateList(tournamentList);
                });
    }

    private void joinTournament(Tournament tournament) {
        String uid = AuthManager.getAuth().getUid();
        if (uid == null) return;

        if (tournament.isFull()) {
            Toast.makeText(getContext(), "Tournament is full", Toast.LENGTH_SHORT).show();
            return;
        }

        FirestoreManager.getDB().collection("tournaments").document(tournament.getId())
                .update("joinedPlayers", FieldValue.arrayUnion(uid))
                .addOnSuccessListener(aVoid -> {
                    if (isAdded()) Toast.makeText(getContext(), "Joined Tournament!", Toast.LENGTH_SHORT).show();
                });
    }

    private void leaveTournament(Tournament tournament) {
        String uid = AuthManager.getAuth().getUid();
        if (uid == null) return;

        if (getContext() == null) return;

        new AlertDialog.Builder(getContext())
                .setTitle("Leave Tournament")
                .setMessage("Are you sure you want to leave this tournament?")
                .setPositiveButton("Leave", (dialog, which) -> {
                    FirestoreManager.getDB().collection("tournaments").document(tournament.getId())
                            .update("joinedPlayers", FieldValue.arrayRemove(uid))
                            .addOnSuccessListener(aVoid -> {
                                if (isAdded()) Toast.makeText(getContext(), "You left the tournament", Toast.LENGTH_SHORT).show();
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showJoinedPlayers(Tournament tournament) {
        List<String> playerIds = tournament.getJoinedPlayers();
        if (playerIds == null || playerIds.isEmpty()) {
            Toast.makeText(getContext(), "No players joined yet", Toast.LENGTH_SHORT).show();
            return;
        }

        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        DialogTournamentPlayersBinding dialogBinding = DialogTournamentPlayersBinding.inflate(getLayoutInflater());
        dialog.setContentView(dialogBinding.getRoot());

        dialogBinding.tvDialogTitle.setText(getString(R.string.players_joined_count, playerIds.size()));
        dialogBinding.playersProgressBar.setVisibility(View.VISIBLE);

        List<User> joinedUsers = new ArrayList<>();
        TournamentPlayersAdapter playersAdapter = new TournamentPlayersAdapter(joinedUsers, user -> {
            dialog.dismiss();
            openUserProfile(user.getUid());
        });

        dialogBinding.rvJoinedPlayers.setLayoutManager(new LinearLayoutManager(getContext()));
        dialogBinding.rvJoinedPlayers.setAdapter(playersAdapter);

        for (String uid : playerIds) {
            FirestoreManager.getDB().collection("users").document(uid).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            User user = documentSnapshot.toObject(User.class);
                            if (user != null) {
                                joinedUsers.add(user);
                                playersAdapter.updateList(new ArrayList<>(joinedUsers));
                            }
                        }
                        if (joinedUsers.size() >= playerIds.size()) {
                            dialogBinding.playersProgressBar.setVisibility(View.GONE);
                        }
                    });
        }
        
        dialog.show();
    }

    private void openUserProfile(String userId) {
        ProfileFragment fragment = new ProfileFragment();
        Bundle args = new Bundle();
        args.putString("userId", userId);
        fragment.setArguments(args);

        getParentFragmentManager().beginTransaction()
                .replace(R.id.nav_host_fragment, fragment)
                .addToBackStack(null)
                .commit();
    }

    private void openTournamentDetail(String tournamentId) {
        TournamentDetailFragment fragment = new TournamentDetailFragment();
        Bundle args = new Bundle();
        args.putString("tournamentId", tournamentId);
        fragment.setArguments(args);

        getParentFragmentManager().beginTransaction()
                .replace(R.id.nav_host_fragment, fragment)
                .addToBackStack(null)
                .commit();
    }

    private void showDeleteConfirmation(Tournament tournament) {
        if (getContext() == null) return;
        new AlertDialog.Builder(getContext())
                .setTitle("Delete Tournament")
                .setMessage("Are you sure you want to permanently delete this tournament?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    FirestoreManager.getDB().collection("tournaments").document(tournament.getId())
                            .delete()
                            .addOnSuccessListener(aVoid -> {
                                if (isAdded()) Toast.makeText(getContext(), "Tournament deleted", Toast.LENGTH_SHORT).show();
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openCreateFragment(@Nullable String tournamentId) {
        CreateTournamentFragment fragment = new CreateTournamentFragment();
        if (tournamentId != null) {
            Bundle args = new Bundle();
            args.putString("tournamentId", tournamentId);
            fragment.setArguments(args);
        }
        getParentFragmentManager().beginTransaction()
                .replace(R.id.nav_host_fragment, fragment)
                .addToBackStack(null)
                .commit();
    }

    @Override
    public void onDestroyView() {
        if (tournamentListener != null) {
            tournamentListener.remove();
        }
        super.onDestroyView();
        binding = null;
    }
}
