package com.example.clashive.firebase;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.clashive.models.PlayerStats;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class StatsRepository {
    private static final String TAG = "StatsRepository";
    private static StatsRepository instance;
    private final FirebaseFirestore db;

    private StatsRepository() {
        db = FirestoreManager.getDB();
    }

    public static synchronized StatsRepository getInstance() {
        if (instance == null) {
            instance = new StatsRepository();
        }
        return instance;
    }

    public LiveData<PlayerStats> getPlayerStats(String userId) {
        MutableLiveData<PlayerStats> statsLiveData = new MutableLiveData<>();
        db.collection("playerStats").document(userId).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        PlayerStats stats = doc.toObject(PlayerStats.class);
                        statsLiveData.setValue(stats);
                        // Auto-repair if critical fields are missing
                        if (stats != null && (stats.getUsername() == null || stats.getKdRatio() < 0)) {
                            forceSyncFromUser(userId);
                        }
                    } else {
                        // Create default stats if none exist and fetch user info
                        forceSyncFromUser(userId);
                        statsLiveData.setValue(new PlayerStats(userId));
                    }
                })
                .addOnFailureListener(e -> statsLiveData.setValue(null));
        return statsLiveData;
    }

    public void forceSyncFromUser(String userId) {
        db.collection("users").document(userId).get()
                .addOnSuccessListener(userDoc -> {
                    if (userDoc.exists()) {
                        // We fetch existing stats first to avoid overwriting match data
                        db.collection("playerStats").document(userId).get().addOnSuccessListener(statDoc -> {
                            PlayerStats stats;
                            if (statDoc.exists()) {
                                stats = statDoc.toObject(PlayerStats.class);
                            } else {
                                stats = new PlayerStats(userId);
                            }

                            if (stats != null) {
                                stats.setUsername(userDoc.getString("username"));
                                stats.setProfileImageBase64(userDoc.getString("profileImageBase64"));
                                stats.setProfileImageUrl(userDoc.getString("profileImageUrl"));

                                // Save the full object to ensure all fields (kdRatio, winRate, etc.) exist for
                                // indexing
                                db.collection("playerStats").document(userId).set(stats)
                                        .addOnSuccessListener(
                                                aVoid -> Log.d(TAG, "Full stats initialized/synced for: " + userId))
                                        .addOnFailureListener(e -> Log.e(TAG, "Failed to sync stats", e));
                            }
                        });
                    }
                });
    }

    public void updatePlayerStats(PlayerStats stats) {
        db.collection("users").document(stats.getUserId()).get()
                .addOnSuccessListener(userDoc -> {
                    if (userDoc.exists()) {
                        stats.setUsername(userDoc.getString("username"));
                        stats.setProfileImageBase64(userDoc.getString("profileImageBase64"));
                        stats.setProfileImageUrl(userDoc.getString("profileImageUrl"));
                    }
                    db.collection("playerStats").document(stats.getUserId())
                            .set(stats, SetOptions.merge());
                });
    }

    public void addMatch(String userId, boolean win, int kills, int deaths, int damage) {
        db.collection("playerStats").document(userId).get()
                .addOnSuccessListener(doc -> {
                    PlayerStats stats = doc.exists() ? doc.toObject(PlayerStats.class) : new PlayerStats(userId);
                    if (stats != null) {
                        stats.addMatch(win, kills, deaths, damage);
                        updatePlayerStats(stats);
                    }
                });
    }

    public void syncProfileToStats(String userId, String username, String photoBase64) {
        db.collection("playerStats").document(userId).get().addOnSuccessListener(doc -> {
            PlayerStats stats = doc.exists() ? doc.toObject(PlayerStats.class) : new PlayerStats(userId);
            if (stats != null) {
                stats.setUsername(username);
                stats.setProfileImageBase64(photoBase64);
                db.collection("playerStats").document(userId).set(stats, SetOptions.merge());
            }
        });
    }

    public void getTopPlayers(String field, RepoCallback<java.util.List<PlayerStats>> callback) {
        db.collection("playerStats")
                .orderBy(field, com.google.firebase.firestore.Query.Direction.DESCENDING)
                .orderBy("userId", com.google.firebase.firestore.Query.Direction.ASCENDING)
                .limit(20)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots != null) {
                        callback.onSuccess(queryDocumentSnapshots.toObjects(PlayerStats.class));
                    } else {
                        callback.onSuccess(new java.util.ArrayList<>());
                    }
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    public void getUserRank(String userId, String field, Number value, RepoCallback<Integer> callback) {
        db.collection("playerStats")
                .whereGreaterThan(field, value)
                .count().get(com.google.firebase.firestore.AggregateSource.SERVER)
                .addOnSuccessListener(higher -> {
                    db.collection("playerStats")
                            .whereEqualTo(field, value)
                            .whereLessThan("userId", userId)
                            .count().get(com.google.firebase.firestore.AggregateSource.SERVER)
                            .addOnSuccessListener(ties -> {
                                int rank = (int) (higher.getCount() + ties.getCount() + 1);
                                callback.onSuccess(rank);
                            })
                            .addOnFailureListener(e -> callback.onError(e.getMessage()));
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    public interface RepoCallback<T> {
        void onSuccess(T result);

        void onError(String error);
    }
}
