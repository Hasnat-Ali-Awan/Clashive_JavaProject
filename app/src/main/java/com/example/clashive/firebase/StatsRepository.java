package com.example.clashive.firebase;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.clashive.models.PlayerStats;
import com.google.firebase.firestore.FirebaseFirestore;

public class StatsRepository {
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

        db.collection("playerStats").document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        statsLiveData.setValue(documentSnapshot.toObject(PlayerStats.class));
                    } else {
                        statsLiveData.setValue(new PlayerStats(userId));
                    }
                })
                .addOnFailureListener(e -> statsLiveData.setValue(null));

        return statsLiveData;
    }

    public LiveData<Boolean> updatePlayerStats(PlayerStats stats) {
        MutableLiveData<Boolean> successLiveData = new MutableLiveData<>();
        stats.setLastUpdated(new java.util.Date());

        db.collection("playerStats").document(stats.getUserId())
                .set(stats)
                .addOnSuccessListener(aVoid -> successLiveData.setValue(true))
                .addOnFailureListener(e -> successLiveData.setValue(false));

        return successLiveData;
    }

    public LiveData<Boolean> addMatch(String userId, boolean win, int kills, int deaths, int damage) {
        MutableLiveData<Boolean> successLiveData = new MutableLiveData<>();

        db.collection("playerStats").document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    PlayerStats stats = documentSnapshot.exists() ? 
                            documentSnapshot.toObject(PlayerStats.class) : new PlayerStats(userId);
                    
                    if (stats != null) {
                        stats.addMatch(win, kills, deaths, damage);
                        updatePlayerStats(stats);
                        successLiveData.setValue(true);
                    }
                })
                .addOnFailureListener(e -> successLiveData.setValue(false));

        return successLiveData;
    }
}
