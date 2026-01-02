package com.example.clashive.models;

public class User {
    public String uid;
    public String username;
    public String email;
    public String pubgId;
    public String role;

    public User() {}

    public User(String uid, String username, String email, String pubgId) {
        this.uid = uid;
        this.username = username;
        this.email = email;
        this.pubgId = pubgId;
        this.role = "player";
    }
}
