package com.example.clashive;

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

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.clashive.databinding.FragmentProfileBinding;
import com.example.clashive.firebase.AuthManager;
import com.example.clashive.firebase.FirestoreManager;
import com.example.clashive.firebase.StatsRepository;
import com.example.clashive.models.User;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseUser;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private String profileUserId;
    private boolean isCurrentUser;
    private File tempImageFile;
    private Uri selectedImageUri;

    private static final int MAX_IMAGE_SIZE = 500;
    private static final int COMPRESSION_QUALITY = 70;

    private final ActivityResultLauncher<Intent> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == android.app.Activity.RESULT_OK && result.getData() != null) {
                    copyGalleryImageToTempFile(result.getData().getData());
                }
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null && getArguments().containsKey("userId")) {
            profileUserId = getArguments().getString("userId");
        } else {
            FirebaseUser currentUser = AuthManager.getAuth().getCurrentUser();
            if (currentUser != null) {
                profileUserId = currentUser.getUid();
            }
        }

        String currentUid = AuthManager.getAuth().getUid();
        isCurrentUser = profileUserId != null && profileUserId.equals(currentUid);

        setupUIForProfileType();
        loadUserData();
        setupClickListeners();
    }

    private void setupUIForProfileType() {
        if (isCurrentUser) {
            binding.btnUpdate.setVisibility(View.VISIBLE);
            binding.btnLogout.setVisibility(View.VISIBLE);
            binding.btnDeleteAccount.setVisibility(View.VISIBLE);
            binding.btnChangePhoto.setVisibility(View.VISIBLE);
            binding.etUsername.setEnabled(true);
            binding.etPubgId.setEnabled(true);
            // Email is usually kept read-only or handled separately
            binding.etEmail.setEnabled(false);
        } else {
            binding.btnUpdate.setVisibility(View.GONE);
            binding.btnLogout.setVisibility(View.GONE);
            binding.btnDeleteAccount.setVisibility(View.GONE);
            binding.btnChangePhoto.setVisibility(View.GONE);
            binding.etUsername.setEnabled(false);
            binding.etPubgId.setEnabled(false);
            binding.etEmail.setEnabled(false);
            
            // Optionally change title or add a back button if needed, 
            // but usually handled by fragment manager
        }
    }

    private void setupClickListeners() {
        if (isCurrentUser) {
            binding.btnUpdate.setOnClickListener(v -> updateProfile());
            binding.btnLogout.setOnClickListener(v -> logoutUser());
            binding.btnChangePhoto.setOnClickListener(v -> openGallery());
            binding.btnDeleteAccount.setOnClickListener(v -> showDeleteConfirmation());
        }
    }

    private void loadUserData() {
        if (profileUserId == null) return;

        FirestoreManager.getDB().collection("users").document(profileUserId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (isAdded() && documentSnapshot.exists()) {
                        User user = documentSnapshot.toObject(User.class);
                        if (user != null) displayUserData(user);
                    }
                });
    }

    private void displayUserData(User user) {
        binding.etUsername.setText(user.getUsername());
        binding.etEmail.setText(user.getEmail());
        binding.etPubgId.setText(user.getPubgId());

        if (user.getProfileImageBase64() != null && !user.getProfileImageBase64().isEmpty()) {
            loadBase64Image(user.getProfileImageBase64());
        } else {
            Glide.with(this)
                    .load(user.getBestProfileImage())
                    .placeholder(R.drawable.ic_profile)
                    .circleCrop()
                    .into(binding.ivProfile);
        }
    }

    private void loadBase64Image(String base64String) {
        try {
            byte[] decodedBytes = Base64.decode(base64String, Base64.DEFAULT);
            Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
            binding.ivProfile.setImageBitmap(bitmap);
        } catch (Exception e) {
            binding.ivProfile.setImageResource(R.drawable.ic_profile);
        }
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        galleryLauncher.launch(intent);
    }

    private void copyGalleryImageToTempFile(Uri galleryUri) {
        try {
            tempImageFile = createTempImageFile();
            try (InputStream is = requireContext().getContentResolver().openInputStream(galleryUri);
                 FileOutputStream os = new FileOutputStream(tempImageFile)) {
                byte[] buffer = new byte[1024];
                int len;
                while ((len = is.read(buffer)) > 0) os.write(buffer, 0, len);
            }
            selectedImageUri = Uri.fromFile(tempImageFile);
            Glide.with(this).load(selectedImageUri).circleCrop().into(binding.ivProfile);
        } catch (Exception e) {
            showSnackbar("Error loading image");
        }
    }

    private void updateProfile() {
        String username = binding.etUsername.getText().toString().trim();
        String pubgId = binding.etPubgId.getText().toString().trim();

        if (username.isEmpty() || pubgId.isEmpty()) {
            showSnackbar("Username and PUBG ID are required");
            return;
        }

        binding.btnUpdate.setEnabled(false);
        binding.btnUpdate.setText("SAVING...");

        if (selectedImageUri != null) {
            processAndUpdateProfile(username, pubgId);
        } else {
            updateProfileData(username, pubgId, null);
        }
    }

    private void processAndUpdateProfile(String username, String pubgId) {
        try {
            Bitmap bitmap = BitmapFactory.decodeFile(tempImageFile.getAbsolutePath());
            Bitmap resized = Bitmap.createScaledBitmap(bitmap, MAX_IMAGE_SIZE, MAX_IMAGE_SIZE, true);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            resized.compress(Bitmap.CompressFormat.JPEG, COMPRESSION_QUALITY, baos);
            String base64 = Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT);
            updateProfileData(username, pubgId, base64);
        } catch (Exception e) {
            updateProfileData(username, pubgId, null);
        }
    }

    private void updateProfileData(String username, String pubgId, String base64Image) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("username", username);
        updates.put("pubgId", pubgId);
        updates.put("updatedAt", new Date());

        if (base64Image != null) {
            updates.put("profileImageBase64", base64Image);
            updates.put("hasProfileImage", true);
        }

        FirestoreManager.getDB().collection("users").document(profileUserId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    StatsRepository.getInstance().syncProfileToStats(profileUserId, username, base64Image);
                    if (isAdded()) {
                        showSnackbar("Profile Updated!");
                        binding.btnUpdate.setEnabled(true);
                        binding.btnUpdate.setText("SAVE CHANGES");
                    }
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        binding.btnUpdate.setEnabled(true);
                        binding.btnUpdate.setText("SAVE CHANGES");
                        showSnackbar("Update failed");
                    }
                });
    }

    private void showDeleteConfirmation() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Delete Account?")
                .setMessage("This action is permanent and will delete all your match history and stats. Are you sure?")
                .setPositiveButton("DELETE", (dialog, which) -> deleteAccount())
                .setNegativeButton("CANCEL", null)
                .show();
    }

    private void deleteAccount() {
        FirebaseUser user = AuthManager.getAuth().getCurrentUser();
        if (user == null) return;

        FirestoreManager.getDB().collection("users").document(profileUserId).delete();
        FirestoreManager.getDB().collection("playerStats").document(profileUserId).delete();

        user.delete().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                logoutUser();
            } else {
                showSnackbar("Error: Please logout and login again to delete account.");
            }
        });
    }

    private void logoutUser() {
        AuthManager.getAuth().signOut();
        Intent intent = new Intent(getActivity(), LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        requireActivity().finish();
    }

    private File createTempImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        return File.createTempFile("JPEG_" + timeStamp + "_", ".jpg", requireContext().getCacheDir());
    }

    private void showSnackbar(String message) {
        if (getView() != null) Snackbar.make(getView(), message, Snackbar.LENGTH_LONG).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        if (tempImageFile != null && tempImageFile.exists()) tempImageFile.delete();
    }
}
