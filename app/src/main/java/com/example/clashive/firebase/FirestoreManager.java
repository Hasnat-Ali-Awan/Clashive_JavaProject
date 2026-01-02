package com.example.clashive.firebase;

import com.google.firebase.firestore.FirebaseFirestore;

public class FirestoreManager {

    private static FirebaseFirestore db;

    public static FirebaseFirestore getDB() {
        if (db == null) {
            db = FirebaseFirestore.getInstance();
        }
        return db;
    }
}
