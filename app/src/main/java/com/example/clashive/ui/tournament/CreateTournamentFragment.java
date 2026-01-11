package com.example.clashive.ui.tournament;

import com.example.clashive.R;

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

import com.example.clashive.ai.GroqManager;
import com.example.clashive.databinding.FragmentCreateTournamentBinding;
import com.example.clashive.firebase.AuthManager;
import com.example.clashive.firebase.FirestoreManager;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CreateTournamentFragment extends Fragment {

    private FragmentCreateTournamentBinding binding;
    private final GroqManager groqManager = new GroqManager();
    private String bannerBase64 = "";

    private final ActivityResultLauncher<Intent> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == android.app.Activity.RESULT_OK && result.getData() != null) {
                    processSelectedImage(result.getData().getData());
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentCreateTournamentBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupDropdowns();
        setupClickListeners();
    }

    private void setupDropdowns() {
        String[] modes = { "Solo", "Duo", "Squad" };
        ArrayAdapter<String> modeAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, modes);
        binding.autoCompleteType.setAdapter(modeAdapter);

        String[] maps = { "Erangel", "Miramar", "Sanhok", "Vikendi", "Livik" };
        ArrayAdapter<String> mapAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, maps);
        binding.autoCompleteMap.setAdapter(mapAdapter);
    }

    private void setupClickListeners() {
        binding.layoutBannerSelection.setOnClickListener(v -> openGallery());
        binding.btnSave.setOnClickListener(v -> createTournament());

        // Optimized In-Box AI Generation Listeners
        binding.layoutTitle.setEndIconOnClickListener(v -> generateAITitle());
        binding.layoutRules.setEndIconOnClickListener(v -> generateAIRules());
        binding.layoutDescription.setEndIconOnClickListener(v -> generateAIDesc());
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        galleryLauncher.launch(intent);
    }

    private void processSelectedImage(Uri uri) {
        try {
            InputStream is = requireContext().getContentResolver().openInputStream(uri);
            Bitmap bitmap = BitmapFactory.decodeStream(is);
            Bitmap resized = Bitmap.createScaledBitmap(bitmap, 800, 450, true);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            resized.compress(Bitmap.CompressFormat.JPEG, 70, baos);
            bannerBase64 = Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT);
            binding.ivSelectedBanner.setImageBitmap(resized);
            binding.layoutPlaceholder.setVisibility(View.GONE);
        } catch (Exception e) {
            Toast.makeText(getContext(), "Failed to load image", Toast.LENGTH_SHORT).show();
        }
    }

    private void generateAITitle() {
        String mode = binding.autoCompleteType.getText().toString();
        Toast.makeText(getContext(), "AI Summons Title...", Toast.LENGTH_SHORT).show();
        groqManager.generateTournamentTitle(mode, new GroqManager.GroqCallback() {
            @Override
            public void onSuccess(String response) {
                if (isAdded())
                    requireActivity().runOnUiThread(() -> binding.etTitle.setText(response));
            }

            @Override
            public void onFailure(Exception e) {
            }
        });
    }

    private void generateAIRules() {
        String title = binding.etTitle.getText().toString();
        String mode = binding.autoCompleteType.getText().toString();
        if (title.isEmpty()) {
            Toast.makeText(getContext(), "Enter Title First", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(getContext(), "AI Drafting Rules...", Toast.LENGTH_SHORT).show();
        groqManager.generateTournamentRules(title, mode, "", new GroqManager.GroqCallback() {
            @Override
            public void onSuccess(String response) {
                if (isAdded())
                    requireActivity().runOnUiThread(() -> binding.etRules.setText(response));
            }

            @Override
            public void onFailure(Exception e) {
            }
        });
    }

    private void generateAIDesc() {
        String title = binding.etTitle.getText().toString();
        String mode = binding.autoCompleteType.getText().toString();
        if (title.isEmpty()) {
            Toast.makeText(getContext(), "Enter Title First", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(getContext(), "AI Writing Description...", Toast.LENGTH_SHORT).show();
        groqManager.generateTournamentDescription(title, mode, new GroqManager.GroqCallback() {
            @Override
            public void onSuccess(String response) {
                if (isAdded())
                    requireActivity().runOnUiThread(() -> binding.etDescription.setText(response));
            }

            @Override
            public void onFailure(Exception e) {
            }
        });
    }

    private void createTournament() {
        String title = binding.etTitle.getText().toString().trim();
        String rules = binding.etRules.getText().toString().trim();
        String desc = binding.etDescription.getText().toString().trim();
        String mode = binding.autoCompleteType.getText().toString();
        String map = binding.autoCompleteMap.getText().toString();
        String maxPlayers = binding.etMaxPlayers.getText().toString().trim();
        String fee = binding.etEntryFee.getText().toString().trim();
        String prize = binding.etPrizeWinner.getText().toString().trim();

        if (title.isEmpty() || fee.isEmpty() || prize.isEmpty() || maxPlayers.isEmpty()) {
            Toast.makeText(getContext(), "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        String tournamentId = UUID.randomUUID().toString();
        Map<String, Object> t = new HashMap<>();
        t.put("id", tournamentId);
        t.put("creatorId", AuthManager.getAuth().getUid());
        t.put("title", title);
        t.put("type", mode);
        t.put("mapName", map);
        t.put("rules", rules);
        t.put("description", desc);
        t.put("bannerUrl", bannerBase64);
        t.put("maxPlayers", Integer.parseInt(maxPlayers));
        t.put("entryFee", Integer.parseInt(fee));
        t.put("prizeWinner", prize);
        t.put("status", "Open");
        t.put("createdAt", new Date());

        binding.btnSave.setEnabled(false);
        FirestoreManager.getDB().collection("tournaments").document(tournamentId).set(t)
                .addOnSuccessListener(aVoid -> {
                    // Play confetti animation
                    binding.lottieConfetti.setVisibility(View.VISIBLE);
                    binding.lottieConfetti.playAnimation();
                    binding.lottieConfetti.addAnimatorListener(new android.animation.Animator.AnimatorListener() {
                        @Override
                        public void onAnimationStart(android.animation.Animator animation) {
                        }

                        @Override
                        public void onAnimationEnd(android.animation.Animator animation) {
                            if (isAdded()) {
                                requireActivity().getSupportFragmentManager().popBackStack();
                            }
                        }

                        @Override
                        public void onAnimationCancel(android.animation.Animator animation) {
                        }

                        @Override
                        public void onAnimationRepeat(android.animation.Animator animation) {
                        }
                    });
                    Toast.makeText(getContext(), "Tournament Published!", Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
