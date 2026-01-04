package com.example.clashive.firebase;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.clashive.models.User;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class UserRepository {
    private static UserRepository instance;
    private final FirebaseFirestore db;

    private UserRepository() {
        db = FirestoreManager.getDB();
    }

    public static synchronized UserRepository getInstance() {
        if (instance == null) {
            instance = new UserRepository();
        }
        return instance;
    }

    // Get user by ID
    public LiveData<User> getUser(String userId) {
        MutableLiveData<User> userLiveData = new MutableLiveData<>();

        db.collection("users").document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        User user = documentSnapshot.toObject(User.class);
                        userLiveData.setValue(user);
                    } else {
                        userLiveData.setValue(null);
                    }
                })
                .addOnFailureListener(e -> {
                    userLiveData.setValue(null);
                });

        return userLiveData;
    }

    // Update user profile
    public LiveData<Boolean> updateUser(User user) {
        MutableLiveData<Boolean> successLiveData = new MutableLiveData<>();

        user.setUpdatedAt(new java.util.Date());

        db.collection("users").document(user.getUid())
                .set(user)
                .addOnSuccessListener(aVoid -> successLiveData.setValue(true))
                .addOnFailureListener(e -> successLiveData.setValue(false));

        return successLiveData;
    }

    // Check if username exists
    public LiveData<Boolean> checkUsernameExists(String username) {
        MutableLiveData<Boolean> existsLiveData = new MutableLiveData<>();

        db.collection("users")
                .whereEqualTo("username", username)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    existsLiveData.setValue(!querySnapshot.isEmpty());
                })
                .addOnFailureListener(e -> existsLiveData.setValue(false));

        return existsLiveData;
    }
}