package com.example.clashive;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.clashive.databinding.FragmentCreateTournamentBinding;
import com.example.clashive.firebase.AuthManager;
import com.example.clashive.firebase.FirestoreManager;
import com.example.clashive.models.Tournament;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.UUID;

public class CreateTournamentFragment extends Fragment {

    private FragmentCreateTournamentBinding binding;
    private String tournamentId;
    private Tournament existingTournament;
    private String encodedImage;

    private final String[] PUBG_MAPS = {"Erangel", "Miramar", "Sanhok", "Vikendi", "Livik", "Karakin", "Nusa"};
    private final String[] TOURNAMENT_TYPES = {"Solo", "Duo", "Squad"};

    private final ActivityResultLauncher<Intent> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri imageUri = result.getData().getData();
                    handleImageSelection(imageUri);
                }
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCreateTournamentBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupDropdowns();

        if (getArguments() != null) {
            tournamentId = getArguments().getString("tournamentId");
            loadTournamentData();
        }

        binding.layoutBannerSelection.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            pickImageLauncher.launch(intent);
        });

        binding.btnSave.setOnClickListener(v -> saveTournament());
        binding.btnCancel.setOnClickListener(v -> getParentFragmentManager().popBackStack());
    }

    private void handleImageSelection(Uri uri) {
        try {
            InputStream inputStream = requireContext().getContentResolver().openInputStream(uri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            binding.ivSelectedBanner.setImageBitmap(bitmap);
            binding.layoutPlaceholder.setVisibility(View.GONE);
            encodedImage = encodeImage(bitmap);
        } catch (Exception e) {
            Toast.makeText(getContext(), "Error picking image", Toast.LENGTH_SHORT).show();
        }
    }

    private String encodeImage(Bitmap bitmap) {
        int previewWidth = 640;
        int previewHeight = bitmap.getHeight() * previewWidth / bitmap.getWidth();
        Bitmap previewBitmap = Bitmap.createScaledBitmap(bitmap, previewWidth, previewHeight, false);
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        previewBitmap.compress(Bitmap.CompressFormat.JPEG, 50, byteArrayOutputStream);
        byte[] bytes = byteArrayOutputStream.toByteArray();
        return Base64.encodeToString(bytes, Base64.DEFAULT);
    }

    private void setupDropdowns() {
        ArrayAdapter<String> mapAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, PUBG_MAPS);
        binding.autoCompleteMap.setAdapter(mapAdapter);

        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, TOURNAMENT_TYPES);
        binding.autoCompleteType.setAdapter(typeAdapter);
        binding.autoCompleteType.setText(TOURNAMENT_TYPES[0], false);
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
                        binding.autoCompleteType.setText(existingTournament.getType(), false);
                        binding.etRules.setText(existingTournament.getRules());
                        binding.etPrizeWinner.setText(existingTournament.getPrizeWinner());
                        binding.etPrizeRunnerUp.setText(existingTournament.getPrizeRunnerUp());
                        
                        if (existingTournament.getBannerUrl() != null && !existingTournament.getBannerUrl().isEmpty()) {
                            binding.layoutPlaceholder.setVisibility(View.GONE);
                            byte[] decodedBytes = Base64.decode(existingTournament.getBannerUrl(), Base64.DEFAULT);
                            Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                            binding.ivSelectedBanner.setImageBitmap(bitmap);
                            encodedImage = existingTournament.getBannerUrl();
                        }
                        
                        binding.btnSave.setText("UPDATE TOURNAMENT");
                    }
                });
    }

    private void saveTournament() {
        String title = binding.etTitle.getText().toString().trim();
        String description = binding.etDescription.getText().toString().trim();
        String mapName = binding.autoCompleteMap.getText().toString().trim();
        String type = binding.autoCompleteType.getText().toString().trim();
        String maxPlayersStr = binding.etMaxPlayers.getText().toString().trim();
        String rules = binding.etRules.getText().toString().trim();
        String prizeWinner = binding.etPrizeWinner.getText().toString().trim();
        String prizeRunnerUp = binding.etPrizeRunnerUp.getText().toString().trim();

        if (title.isEmpty() || mapName.isEmpty() || maxPlayersStr.isEmpty() || prizeWinner.isEmpty() || type.isEmpty()) {
            Toast.makeText(getContext(), "Title, Type, Map, Players and Winner Prize are required", Toast.LENGTH_SHORT).show();
            return;
        }

        int maxPlayers = Integer.parseInt(maxPlayersStr);
        String currentUid = AuthManager.getAuth().getUid();
        String creatorName = "Organizer";
        if (AuthManager.getAuth().getCurrentUser() != null && AuthManager.getAuth().getCurrentUser().getDisplayName() != null) {
            creatorName = AuthManager.getAuth().getCurrentUser().getDisplayName();
        }

        if (tournamentId == null) {
            String newId = UUID.randomUUID().toString();
            Tournament tournament = new Tournament(newId, title, description, mapName, rules, prizeWinner, prizeRunnerUp, currentUid, creatorName, maxPlayers, System.currentTimeMillis(), type);
            tournament.setBannerUrl(encodedImage);
            
            FirestoreManager.getDB().collection("tournaments").document(newId)
                    .set(tournament)
                    .addOnSuccessListener(aVoid -> {
                        if (isAdded()) {
                            Toast.makeText(getContext(), "Tournament Created!", Toast.LENGTH_SHORT).show();
                            getParentFragmentManager().popBackStack();
                        }
                    });
        } else {
            existingTournament.setTitle(title);
            existingTournament.setDescription(description);
            existingTournament.setMapName(mapName);
            existingTournament.setType(type);
            existingTournament.setMaxPlayers(maxPlayers);
            existingTournament.setRules(rules);
            existingTournament.setPrizeWinner(prizeWinner);
            existingTournament.setPrizeRunnerUp(prizeRunnerUp);
            existingTournament.setBannerUrl(encodedImage);

            FirestoreManager.getDB().collection("tournaments").document(tournamentId)
                    .set(existingTournament)
                    .addOnSuccessListener(aVoid -> {
                        if (isAdded()) {
                            Toast.makeText(getContext(), "Tournament Updated!", Toast.LENGTH_SHORT).show();
                            getParentFragmentManager().popBackStack();
                        }
                    });
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
