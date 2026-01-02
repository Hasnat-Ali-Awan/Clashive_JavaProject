package com.example.clashive.firebase;

import com.google.firebase.auth.FirebaseAuth;

public class AuthManager {

    private static FirebaseAuth auth;

    public static FirebaseAuth getAuth() {
        if (auth == null) {
            auth = FirebaseAuth.getInstance();
        }
        return auth;
    }
}
