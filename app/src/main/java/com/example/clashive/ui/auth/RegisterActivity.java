package com.example.clashive.ui.auth;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.clashive.R;
import com.example.clashive.firebase.AuthManager;
import com.example.clashive.ui.home.HomeActivity;
import com.example.clashive.firebase.FirestoreManager;
import com.example.clashive.models.PlayerStats;
import com.example.clashive.models.User;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.DocumentSnapshot;
import com.airbnb.lottie.LottieAnimationView;

public class RegisterActivity extends AppCompatActivity {

    private TextInputEditText etUsername, etEmail, etPassword, etPubgId;
    private TextInputLayout tilUsername, tilEmail, tilPassword, tilPubgId;
    private MaterialCheckBox cbTerms;
    private TextView tvLogin;
    private View btnGoogleSignIn;
    private ImageView ivBack;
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
                        Toast.makeText(this, "Google sign-in failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                } else {
                    showLoading(false);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        initializeViews();
        setupGoogleSignIn();
        setupClickListeners();
    }

    private void initializeViews() {
        etUsername = findViewById(R.id.etUsername);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etPubgId = findViewById(R.id.etPubgId);
        tilUsername = findViewById(R.id.tilUsername);
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        tilPubgId = findViewById(R.id.tilPubgId);
        cbTerms = findViewById(R.id.cbTerms);
        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
        ivBack = findViewById(R.id.ivBack);
        loadingAnimation = findViewById(R.id.loadingAnimation);
        tvLogin = findViewById(R.id.tvLogin);
    }

    private void setupGoogleSignIn() {
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);
    }

    private void setupClickListeners() {
        findViewById(R.id.btnRegister).setOnClickListener(v -> registerWithEmail());
        btnGoogleSignIn.setOnClickListener(v -> signInWithGoogle());
        ivBack.setOnClickListener(v -> finish());
        tvLogin.setOnClickListener(v -> {
            Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        });
    }

    private void registerWithEmail() {
        String username = (etUsername.getText() != null) ? etUsername.getText().toString().trim() : "";
        String email = (etEmail.getText() != null) ? etEmail.getText().toString().trim() : "";
        String password = (etPassword.getText() != null) ? etPassword.getText().toString().trim() : "";
        String pubgId = (etPubgId.getText() != null) ? etPubgId.getText().toString().trim() : "";

        tilUsername.setError(null);
        tilEmail.setError(null);
        tilPassword.setError(null);
        tilPubgId.setError(null);

        boolean isValid = true;
        if (username.isEmpty()) {
            tilUsername.setError("Username is required");
            isValid = false;
        }
        if (email.isEmpty()) {
            tilEmail.setError("Email is required");
            isValid = false;
        }
        if (password.isEmpty()) {
            tilPassword.setError("Password is required");
            isValid = false;
        }
        if (pubgId.isEmpty()) {
            tilPubgId.setError("PUBG ID is required");
            isValid = false;
        }
        if (!cbTerms.isChecked()) {
            Toast.makeText(this, "Please accept terms", Toast.LENGTH_SHORT).show();
            isValid = false;
        }

        if (!isValid)
            return;

        showLoading(true);
        AuthManager.getAuth().createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful() && AuthManager.getAuth().getCurrentUser() != null) {
                        FirebaseUser user = AuthManager.getAuth().getCurrentUser();
                        user.sendEmailVerification().addOnCompleteListener(verifyTask -> {
                            showLoading(false);
                            if (verifyTask.isSuccessful()) {
                                createNewUser(user.getUid(), username, email, pubgId);
                                Toast.makeText(this, "Verification email sent!", Toast.LENGTH_LONG).show();
                                finish();
                            }
                        });
                    } else {
                        showLoading(false);
                        Toast.makeText(this,
                                "Failed: " + (task.getException() != null ? task.getException().getMessage() : ""),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void createNewUser(String uid, String username, String email, String pubgId) {
        // Create user with Base64 support
        User user = new User(uid, username, email, pubgId);
        user.setCountry("Unknown");
        user.setPhoneNumber("");

        // Create default stats
        PlayerStats stats = new PlayerStats(uid);

        // Save to Firestore
        FirestoreManager.getDB().collection("users").document(uid).set(user)
                .addOnSuccessListener(aVoid -> {
                    FirestoreManager.getDB().collection("playerStats").document(uid).set(stats)
                            .addOnSuccessListener(aVoid1 -> {
                                Toast.makeText(this, "Account created successfully!", Toast.LENGTH_SHORT).show();
                                navigateToHome();
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(this, "Failed to save stats", Toast.LENGTH_SHORT).show();
                            });
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to save user: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private String getDefaultAvatarUrl(String username) {
        // Generate a default avatar using DiceBear API
        return "https://api.dicebear.com/7.x/avataaars/svg?seed=" + username + "&backgroundColor=1a2a3a";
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
                        Toast.makeText(this, "Auth failed", Toast.LENGTH_SHORT).show();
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
                            navigateToHome();
                        } else {
                            createNewUser(firebaseUser.getUid(), firebaseUser.getDisplayName(), firebaseUser.getEmail(),
                                    "PENDING");
                            navigateToHome();
                        }
                    }
                });
    }

    private void showLoading(boolean show) {
        if (loadingAnimation != null) {
            loadingAnimation.setVisibility(show ? View.VISIBLE : View.GONE);
            if (show)
                loadingAnimation.playAnimation();
            else
                loadingAnimation.pauseAnimation();
        }
        findViewById(R.id.btnRegister).setEnabled(!show);
        btnGoogleSignIn.setEnabled(!show);
    }

    private void navigateToHome() {
        Intent intent = new Intent(RegisterActivity.this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }
}
