package com.example.clashive;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.clashive.databinding.FragmentCreateTournamentBinding;
import com.example.clashive.firebase.AuthManager;
import com.example.clashive.firebase.FirestoreManager;
import com.example.clashive.models.Tournament;

import java.util.UUID;

public class CreateTournamentFragment extends Fragment {

    private FragmentCreateTournamentBinding binding;
    private String tournamentId;
    private Tournament existingTournament;

    private final String[] PUBG_MAPS = {"Erangel", "Miramar", "Sanhok", "Vikendi", "Livik", "Karakin", "Nusa"};

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCreateTournamentBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupMapDropdown();

        if (getArguments() != null) {
            tournamentId = getArguments().getString("tournamentId");
            loadTournamentData();
        }

        binding.btnSave.setOnClickListener(v -> saveTournament());
        binding.btnCancel.setOnClickListener(v -> getParentFragmentManager().popBackStack());
    }

    private void setupMapDropdown() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, PUBG_MAPS);
        binding.autoCompleteMap.setAdapter(adapter);
    }

    private void loadTournamentData() {
        FirestoreManager.getDB().collection("tournaments").document(tournamentId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (binding == null) return;
                    existingTournament = documentSnapshot.toObject(Tournament.class);
                    if (existingTournament != null) {
                        binding.tvFormTitle.setText("EDIT TOURNAMENT");
                        binding.etTitle.setText(existingTournament.getTitle());
                        binding.etDescription.setText(existingTournament.getDescription());
                        binding.etMaxPlayers.setText(String.valueOf(existingTournament.getMaxPlayers()));
                        binding.autoCompleteMap.setText(existingTournament.getMapName(), false);
                        binding.etRules.setText(existingTournament.getRules());
                        binding.etPrizeWinner.setText(existingTournament.getPrizeWinner());
                        binding.etPrizeRunnerUp.setText(existingTournament.getPrizeRunnerUp());
                        binding.btnSave.setText("UPDATE TOURNAMENT");
                    }
                });
    }

    private void saveTournament() {
        String title = binding.etTitle.getText().toString().trim();
        String description = binding.etDescription.getText().toString().trim();
        String mapName = binding.autoCompleteMap.getText().toString().trim();
        String maxPlayersStr = binding.etMaxPlayers.getText().toString().trim();
        String rules = binding.etRules.getText().toString().trim();
        String prizeWinner = binding.etPrizeWinner.getText().toString().trim();
        String prizeRunnerUp = binding.etPrizeRunnerUp.getText().toString().trim();

        if (title.isEmpty() || mapName.isEmpty() || maxPlayersStr.isEmpty() || prizeWinner.isEmpty()) {
            Toast.makeText(getContext(), "Title, Map, Players and Winner Prize are required", Toast.LENGTH_SHORT).show();
            return;
        }

        int maxPlayers = Integer.parseInt(maxPlayersStr);
        String currentUid = AuthManager.getAuth().getUid();
        String creatorName = AuthManager.getAuth().getCurrentUser().getEmail().split("@")[0];

        if (tournamentId == null) {
            String newId = UUID.randomUUID().toString();
            Tournament tournament = new Tournament(newId, title, description, mapName, rules, prizeWinner, prizeRunnerUp, currentUid, creatorName, maxPlayers, System.currentTimeMillis());
            
            FirestoreManager.getDB().collection("tournaments").document(newId)
                    .set(tournament)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(getContext(), "Tournament Created!", Toast.LENGTH_SHORT).show();
                        getParentFragmentManager().popBackStack();
                    });
        } else {
            existingTournament.setTitle(title);
            existingTournament.setDescription(description);
            existingTournament.setMapName(mapName);
            existingTournament.setMaxPlayers(maxPlayers);
            existingTournament.setRules(rules);
            existingTournament.setPrizeWinner(prizeWinner);
            existingTournament.setPrizeRunnerUp(prizeRunnerUp);

            FirestoreManager.getDB().collection("tournaments").document(tournamentId)
                    .set(existingTournament)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(getContext(), "Tournament Updated!", Toast.LENGTH_SHORT).show();
                        getParentFragmentManager().popBackStack();
                    });
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
