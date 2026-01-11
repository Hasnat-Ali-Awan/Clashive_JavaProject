package com.example.clashive.ui.profile;

import android.content.Context;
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
import android.widget.LinearLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.example.clashive.R;
import com.example.clashive.databinding.FragmentProfileBinding;
import com.example.clashive.firebase.AuthManager;
import com.example.clashive.firebase.UserRepository;
import com.example.clashive.models.PlayerStats;
import com.example.clashive.models.User;
import com.example.clashive.ui.auth.LoginActivity;
import com.example.clashive.viewmodels.ProfileViewModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseUser;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private ProfileViewModel viewModel;

    private String profileUserId;
    private boolean isCurrentUser;
    private File tempImageFile;

    private static final int MAX_IMAGE_SIZE = 500;
    private static final int COMPRESSION_QUALITY = 70;

    private final ActivityResultLauncher<Intent> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == android.app.Activity.RESULT_OK && result.getData() != null) {
                    copyGalleryImageToTempFile(result.getData().getData());
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);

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
        setupObservers();
        setupClickListeners();

        if (profileUserId != null) {
            binding.lottieLoading.setVisibility(View.VISIBLE);
            viewModel.loadUser(profileUserId);
        }
    }

    private void setupUIForProfileType() {
        if (!isCurrentUser) {
            binding.btnChangePhoto.setVisibility(View.GONE);
            binding.btnLogout.setVisibility(View.GONE);
            binding.btnDeleteAccount.setVisibility(View.GONE);
            binding.layoutEditProfile.setVisibility(View.GONE);
            binding.layoutSecurity.setVisibility(View.GONE);
        }
    }

    private void setupObservers() {
        viewModel.getUser().observe(getViewLifecycleOwner(), this::displayUserData);
        viewModel.getStats().observe(getViewLifecycleOwner(), this::updateStatsDisplay);
        viewModel.getToastMessage().observe(getViewLifecycleOwner(), this::showSnackbar);
    }

    private void setupClickListeners() {
        if (isCurrentUser) {
            binding.btnLogout.setOnClickListener(v -> logoutUser());
            binding.btnChangePhoto.setOnClickListener(v -> openGallery());
            binding.btnDeleteAccount.setOnClickListener(v -> showDeleteConfirmation());
            binding.layoutEditProfile.setOnClickListener(v -> showEditProfileDialog());
            binding.layoutSecurity.setOnClickListener(v -> showSnackbar("Security Protocol coming soon"));
        }
    }

    private void showEditProfileDialog() {
        Context context = getContext();
        User currentUserData = viewModel.getUser().getValue();
        if (currentUserData == null || context == null)
            return;

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context);
        builder.setTitle("Elite Profile Editor");

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(60, 40, 60, 20);

        final TextInputEditText etName = new TextInputEditText(context);
        etName.setHint("Username");
        etName.setText(currentUserData.getUsername());
        TextInputLayout tilName = new TextInputLayout(context);
        tilName.addView(etName);
        layout.addView(tilName);

        final TextInputEditText etId = new TextInputEditText(context);
        etId.setHint("PUBG ID");
        etId.setText(currentUserData.getPubgId());
        etId.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        TextInputLayout tilId = new TextInputLayout(context);
        tilId.setPadding(0, 30, 0, 0);
        tilId.addView(etId);
        layout.addView(tilId);

        final TextInputEditText etBio = new TextInputEditText(context);
        etBio.setHint("Elite AI Bio");
        etBio.setText(currentUserData.getBio());
        TextInputLayout tilBio = new TextInputLayout(context);
        tilBio.setPadding(0, 30, 0, 0);
        tilBio.addView(etBio);
        layout.addView(tilBio);

        MaterialButton btnAI = new MaterialButton(context);
        btnAI.setText("GENERATE AI BIO");
        btnAI.setAllCaps(true);
        btnAI.setLetterSpacing(0.1f);
        btnAI.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF1A1A1A));
        btnAI.setStrokeWidth(2);
        btnAI.setStrokeColor(android.content.res.ColorStateList.valueOf(0x44FFFFFF));
        btnAI.setCornerRadius(16);

        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        btnParams.setMargins(0, 40, 0, 0);
        btnAI.setLayoutParams(btnParams);
        layout.addView(btnAI);

        com.airbnb.lottie.LottieAnimationView lottieAi = new com.airbnb.lottie.LottieAnimationView(context);
        lottieAi.setAnimation(R.raw.loading_gaming);
        lottieAi.setRepeatCount(com.airbnb.lottie.LottieDrawable.INFINITE);
        lottieAi.playAnimation();
        lottieAi.setVisibility(View.GONE);
        LinearLayout.LayoutParams lottieParams = new LinearLayout.LayoutParams(150, 150);
        lottieParams.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        lottieAi.setLayoutParams(lottieParams);
        layout.addView(lottieAi);

        // Observe AI generation
        viewModel.isAiLoading().observe(getViewLifecycleOwner(), loading -> {
            btnAI.setEnabled(!loading);
            btnAI.setText(loading ? "Summoning AI..." : "GENERATE AI BIO");
            lottieAi.setVisibility(loading ? View.VISIBLE : View.GONE);
        });

        viewModel.getAiGeneratedBio().observe(getViewLifecycleOwner(), bio -> {
            if (bio != null)
                etBio.setText(bio);
        });

        btnAI.setOnClickListener(v -> {
            String name = etName.getText() != null ? etName.getText().toString() : "";
            String id = etId.getText() != null ? etId.getText().toString() : "";
            viewModel.generateAiBio(name, id);
        });

        builder.setView(layout);
        builder.setPositiveButton("Save Changes", (dialog, which) -> {
            String newName = etName.getText() != null ? etName.getText().toString().trim() : "";
            String newId = etId.getText() != null ? etId.getText().toString().trim() : "";
            String newBio = etBio.getText() != null ? etBio.getText().toString().trim() : "";

            if (!newName.isEmpty() && !newId.isEmpty()) {
                viewModel.updateProfile(newName, newId, newBio, null);
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void updateStatsDisplay(PlayerStats stats) {
        if (stats == null)
            return;
        int level = (stats.getTotalMatches() / 5) + 1;
        int credits = stats.getTotalMatches() * 10;

        binding.tvProfileLevel.setText(String.valueOf(level));
        binding.tvProfileRank.setText(stats.getCurrentRank().toUpperCase());
        binding.tvProfileCredits.setText(String.valueOf(credits));
    }

    private void displayUserData(User user) {
        if (user == null)
            return;
        binding.lottieLoading.setVisibility(View.GONE);
        binding.tvDisplayUsername.setText(user.getUsername());
        binding.tvDisplayEmail.setText(user.getEmail());

        if (user.getBio() != null && !user.getBio().isEmpty()) {
            binding.tvDisplayBio.setText(user.getBio());
        } else {
            binding.tvDisplayBio.setText("Elite Commander | Clashive Warrior");
        }

        if (user.getProfileImageBase64() != null && !user.getProfileImageBase64().isEmpty()) {
            loadBase64Image(user.getProfileImageBase64());
        } else {
            loadDefaultImage(user);
        }
    }

    private void loadDefaultImage(User user) {
        Glide.with(this)
                .load(user.getBestProfileImage())
                .placeholder(R.drawable.ic_profile)
                .circleCrop()
                .into(binding.ivProfile);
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
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*");
        galleryLauncher.launch(intent);
    }

    private void copyGalleryImageToTempFile(Uri galleryUri) {
        try {
            tempImageFile = createTempImageFile();
            try (InputStream is = requireContext().getContentResolver().openInputStream(galleryUri);
                    FileOutputStream os = new FileOutputStream(tempImageFile)) {
                if (is != null) {
                    byte[] buffer = new byte[1024];
                    int len;
                    while ((len = is.read(buffer)) > 0)
                        os.write(buffer, 0, len);
                }
            }
            // Show preview immediately
            Glide.with(this).load(Uri.fromFile(tempImageFile)).circleCrop().into(binding.ivProfile);
            processAndUploadPhoto();
        } catch (Exception e) {
            showSnackbar("Error loading image");
        }
    }

    private void processAndUploadPhoto() {
        try {
            Bitmap bitmap = BitmapFactory.decodeFile(tempImageFile.getAbsolutePath());
            Bitmap resized = Bitmap.createScaledBitmap(bitmap, MAX_IMAGE_SIZE, MAX_IMAGE_SIZE, true);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            resized.compress(Bitmap.CompressFormat.JPEG, COMPRESSION_QUALITY, baos);
            String base64String = Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT);

            User u = viewModel.getUser().getValue();
            if (u != null) {
                viewModel.updateProfile(u.getUsername(), u.getPubgId(), u.getBio(), base64String);
            }
        } catch (Exception e) {
            showSnackbar("Failed to process image");
        }
    }

    private void showDeleteConfirmation() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Terminate Account?")
                .setMessage("This action is permanent and will delete all your data. Proceed?")
                .setPositiveButton("TERMINATE", (dialog, which) -> {
                    viewModel.deleteAccount(new UserRepository.RepositoryCallback() {
                        @Override
                        public void onSuccess() {
                            logoutUser();
                        }

                        @Override
                        public void onError(String message) {
                            showSnackbar("Error: " + message);
                        }
                    });
                })
                .setNegativeButton("CANCEL", null)
                .show();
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
        if (getView() != null && message != null)
            Snackbar.make(getView(), message, Snackbar.LENGTH_LONG).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        if (tempImageFile != null && tempImageFile.exists()) {
            tempImageFile.delete();
        }
    }
}
