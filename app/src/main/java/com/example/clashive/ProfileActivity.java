package com.example.clashive;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.example.clashive.databinding.ActivityProfileBinding;
import com.example.clashive.firebase.AuthManager;
import com.example.clashive.firebase.FirestoreManager;
import com.example.clashive.models.User;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;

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

public class ProfileActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 100;
    private static final int MAX_IMAGE_SIZE = 500;
    private static final int COMPRESSION_QUALITY = 70;

    private ActivityProfileBinding binding;
    private Uri selectedImageUri;
    private String currentUserId;
    private File tempImageFile;

    private final ActivityResultLauncher<Intent> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    if (tempImageFile != null && tempImageFile.exists()) {
                        selectedImageUri = Uri.fromFile(tempImageFile);
                        displaySelectedImage(selectedImageUri);
                    }
                }
            }
    );

    private final ActivityResultLauncher<Intent> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    copyGalleryImageToTempFile(result.getData().getData());
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        loadCurrentUser();
        setupClickListeners();
    }

    private void loadCurrentUser() {
        FirebaseUser firebaseUser = AuthManager.getAuth().getCurrentUser();
        if (firebaseUser == null) {
            finish();
            return;
        }

        currentUserId = firebaseUser.getUid();

        FirestoreManager.getDB().collection("users").document(currentUserId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        User user = documentSnapshot.toObject(User.class);
                        if (user != null) displayUserData(user);
                    }
                })
                .addOnFailureListener(e -> {
                    showSnackbar(getString(R.string.error_load_profile));
                    Log.e("ProfileActivity", "Load user error", e);
                });
    }

    private void displayUserData(User user) {
        binding.etUsername.setText(user.getUsername());
        binding.etEmail.setText(user.getEmail());
        binding.etPubgId.setText(user.getPubgId());
        binding.etPhone.setText(user.getPhoneNumber() != null ? user.getPhoneNumber() : "");
        binding.etCountry.setText(user.getCountry() != null ? user.getCountry() : "");

        if (user.getProfileImageBase64() != null && !user.getProfileImageBase64().isEmpty()) {
            loadBase64Image(user.getProfileImageBase64());
        } else {
            Glide.with(this)
                    .load(user.getProfileImageUrl())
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

    private void setupClickListeners() {
        binding.ivBack.setOnClickListener(v -> finish());
        binding.btnChangePhoto.setOnClickListener(v -> showImagePickerDialog());
        binding.btnUpdate.setOnClickListener(v -> updateProfile());
    }

    private void showImagePickerDialog() {
        String[] options = {getString(R.string.take_photo), getString(R.string.choose_gallery)};
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.choose_profile_picture))
                .setItems(options, (dialog, which) -> {
                    if (which == 0) checkCameraPermission();
                    else checkStoragePermission();
                })
                .show();
    }

    private void checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, PERMISSION_REQUEST_CODE);
        } else {
            openCamera();
        }
    }

    private void checkStoragePermission() {
        String permission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ? 
                Manifest.permission.READ_MEDIA_IMAGES : Manifest.permission.READ_EXTERNAL_STORAGE;

        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{permission}, PERMISSION_REQUEST_CODE);
        } else {
            openGallery();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            if (permissions[0].equals(Manifest.permission.CAMERA)) openCamera();
            else openGallery();
        }
    }

    private void openCamera() {
        try {
            tempImageFile = createTempImageFile();
            selectedImageUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", tempImageFile);
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, selectedImageUri);
            cameraLauncher.launch(intent);
        } catch (IOException e) {
            showSnackbar(getString(R.string.error_camera));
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
            try (InputStream is = getContentResolver().openInputStream(galleryUri);
                 FileOutputStream os = new FileOutputStream(tempImageFile)) {
                byte[] buffer = new byte[1024];
                int len;
                while ((len = is.read(buffer)) > 0) os.write(buffer, 0, len);
            }
            selectedImageUri = Uri.fromFile(tempImageFile);
            displaySelectedImage(selectedImageUri);
        } catch (Exception e) {
            showSnackbar(getString(R.string.error_image_load));
        }
    }

    private void displaySelectedImage(Uri imageUri) {
        Glide.with(this).load(imageUri).circleCrop().into(binding.ivProfile);
    }

    private void updateProfile() {
        String username = binding.etUsername.getText().toString().trim();
        String pubgId = binding.etPubgId.getText().toString().trim();
        if (TextUtils.isEmpty(username)) { binding.etUsername.setError(getString(R.string.required)); return; }
        if (TextUtils.isEmpty(pubgId)) { binding.etPubgId.setError(getString(R.string.required)); return; }

        binding.btnUpdate.setEnabled(false);
        binding.btnUpdate.setText(getString(R.string.updating));

        if (selectedImageUri != null) processAndUpdateProfile(username, pubgId);
        else updateProfileData(username, pubgId, null);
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
        updates.put("phoneNumber", binding.etPhone.getText().toString().trim());
        updates.put("country", binding.etCountry.getText().toString().trim());
        updates.put("updatedAt", new Date());

        if (base64Image != null) {
            updates.put("profileImageBase64", base64Image);
            updates.put("hasProfileImage", true);
        }

        FirestoreManager.getDB().collection("users").document(currentUserId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    showSnackbar(getString(R.string.profile_updated));
                    finish();
                })
                .addOnFailureListener(e -> {
                    binding.btnUpdate.setEnabled(true);
                    binding.btnUpdate.setText(getString(R.string.update_profile));
                });
    }

    private File createTempImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        return File.createTempFile("JPEG_" + timeStamp + "_", ".jpg", getCacheDir());
    }

    private void showSnackbar(String message) {
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (tempImageFile != null && tempImageFile.exists()) tempImageFile.delete();
    }
}
