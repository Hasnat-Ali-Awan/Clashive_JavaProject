package com.example.clashive.ui.auth;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;

import com.example.clashive.R;
import com.example.clashive.firebase.AuthManager;
import com.example.clashive.ui.home.HomeActivity;
import com.example.clashive.ui.home.MainActivity;
import com.example.clashive.firebase.FirestoreManager;
import com.example.clashive.models.PlayerStats;
import com.example.clashive.models.User;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.airbnb.lottie.LottieAnimationView;
import com.google.firebase.firestore.DocumentSnapshot;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;
    private TextInputLayout tilEmail, tilPassword;
    private Button btnLogin;
    private View btnGoogleSignIn;
    private LottieAnimationView loadingAnimation;

    private GoogleSignInClient mGoogleSignInClient;

    private final ActivityResultLauncher<Intent> googleSignInLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                    try {
                        GoogleSignInAccount account = task.getResult(ApiException.class);
                        if (account != null) {
                            firebaseAuthWithGoogle(account.getIdToken());
                        }
                    } catch (ApiException e) {
                        showLoading(false);
                        showSnackbar(getString(R.string.error_google_fail, e.getMessage()));
                    }
                } else {
                    showLoading(false);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        initializeViews();
        setupGoogleSignIn();
        setupClickListeners();

        checkCurrentUser();
    }

    private void initializeViews() {
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
        loadingAnimation = findViewById(R.id.loadingAnimation);
    }

    private void setupGoogleSignIn() {
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);
    }

    private void setupClickListeners() {
        btnLogin.setOnClickListener(v -> loginWithEmail());
        findViewById(R.id.tvRegister)
                .setOnClickListener(v -> startActivity(new Intent(LoginActivity.this, RegisterActivity.class)));
        btnGoogleSignIn.setOnClickListener(v -> signInWithGoogle());
        findViewById(R.id.tvForgotPassword).setOnClickListener(v -> showForgotPasswordDialog());
    }

    private void showForgotPasswordDialog() {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_forgot_password, null);
        builder.setView(view);

        TextInputEditText etResetEmail = view.findViewById(R.id.etResetEmail);
        TextInputLayout tilResetEmail = view.findViewById(R.id.tilResetEmail);

        builder.setPositiveButton("Send Link", null);
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());

        AlertDialog dialog = builder.create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String email = (etResetEmail.getText() != null) ? etResetEmail.getText().toString().trim() : "";

            if (email.isEmpty()) {
                tilResetEmail.setError(getString(R.string.error_email_required));
                return;
            }
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                tilResetEmail.setError(getString(R.string.error_invalid_email));
                return;
            }

            AuthManager.getAuth().sendPasswordResetEmail(email)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            showSnackbar(getString(R.string.reset_link_sent));
                            dialog.dismiss();
                        } else {
                            String error = task.getException() != null ? task.getException().getMessage()
                                    : "Unknown error";
                            tilResetEmail.setError(String.format(getString(R.string.error_reset_failed), error));
                        }
                    });
        });
    }

    private void checkCurrentUser() {
        FirebaseUser currentUser = AuthManager.getAuth().getCurrentUser();
        if (currentUser != null && currentUser.isEmailVerified()) {
            navigateToHome();
        }
    }

    private void loginWithEmail() {
        String email = (etEmail.getText() != null) ? etEmail.getText().toString().trim() : "";
        String password = (etPassword.getText() != null) ? etPassword.getText().toString().trim() : "";

        tilEmail.setError(null);
        tilPassword.setError(null);

        if (email.isEmpty()) {
            tilEmail.setError(getString(R.string.error_email_empty));
            return;
        }
        if (password.isEmpty()) {
            tilPassword.setError(getString(R.string.error_password_empty));
            return;
        }

        showLoading(true);
        AuthManager.getAuth().signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    showLoading(false);
                    if (task.isSuccessful()) {
                        FirebaseUser user = AuthManager.getAuth().getCurrentUser();
                        if (user != null && user.isEmailVerified()) {
                            navigateToHome();
                        } else if (user != null) {
                            showSnackbar("Please verify email first");
                            user.sendEmailVerification();
                        }
                    } else {
                        String error = task.getException() != null ? task.getException().getMessage() : "Login failed";
                        showSnackbar(error);
                    }
                });
    }

    private void signInWithGoogle() {
        showLoading(true);
        Intent signInIntent = mGoogleSignInClient.getSignInIntent();
        googleSignInLauncher.launch(signInIntent);
    }

    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        AuthManager.getAuth().signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful() && AuthManager.getAuth().getCurrentUser() != null) {
                        checkIfUserExists(AuthManager.getAuth().getCurrentUser());
                    } else {
                        showLoading(false);
                        showSnackbar("Google Auth failed");
                    }
                });
    }

    private void checkIfUserExists(FirebaseUser firebaseUser) {
        FirestoreManager.getDB().collection("users").document(firebaseUser.getUid())
                .get().addOnCompleteListener(task -> {
                    showLoading(false);
                    if (task.isSuccessful()) {
                        DocumentSnapshot document = task.getResult();
                        if (document != null && document.exists()) {
                            // User exists, check if we need to update info
                            updateExistingUserIfNeeded(firebaseUser, document.toObject(User.class));
                        } else {
                            createNewUser(firebaseUser);
                        }
                    }
                });
    }

    private void updateExistingUserIfNeeded(FirebaseUser firebaseUser, User existingUser) {
        if (existingUser == null) {
            navigateToHome();
            return;
        }

        // Only update image from Google if user HAS NO profile image at all
        boolean hasAnyImage = (existingUser.getProfileImageBase64() != null
                && !existingUser.getProfileImageBase64().isEmpty())
                || (existingUser.getProfileImageUrl() != null && !existingUser.getProfileImageUrl().isEmpty());

        if (!hasAnyImage && firebaseUser.getPhotoUrl() != null) {
            FirestoreManager.getDB().collection("users").document(firebaseUser.getUid())
                    .update("profileImageUrl", firebaseUser.getPhotoUrl().toString(), "hasProfileImage", true)
                    .addOnCompleteListener(task -> navigateToHome());
        } else {
            navigateToHome();
        }
    }

    private void createNewUser(FirebaseUser firebaseUser) {
        User user = new User(firebaseUser.getUid(), firebaseUser.getDisplayName(), firebaseUser.getEmail(), "PENDING");

        // Fetch Google profile picture if available
        if (firebaseUser.getPhotoUrl() != null) {
            user.setProfileImageUrl(firebaseUser.getPhotoUrl().toString());
            user.setHasProfileImage(true);
        }

        PlayerStats stats = new PlayerStats(firebaseUser.getUid());
        FirestoreManager.getDB().collection("users").document(firebaseUser.getUid()).set(user);
        FirestoreManager.getDB().collection("playerStats").document(firebaseUser.getUid()).set(stats)
                .addOnSuccessListener(aVoid -> navigateToHome());
    }

    private void showLoading(boolean isLoading) {
        if (loadingAnimation != null) {
            loadingAnimation.setVisibility(isLoading ? View.VISIBLE : View.GONE);
            if (isLoading)
                loadingAnimation.playAnimation();
            else
                loadingAnimation.pauseAnimation();
        }
        btnLogin.setEnabled(!isLoading);
        btnGoogleSignIn.setEnabled(!isLoading);
    }

    private void navigateToHome() {
        Intent intent = new Intent(LoginActivity.this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    private void showSnackbar(String message) {
        Snackbar.make(findViewById(android.R.id.content), message, Snackbar.LENGTH_LONG).show();
    }
}
