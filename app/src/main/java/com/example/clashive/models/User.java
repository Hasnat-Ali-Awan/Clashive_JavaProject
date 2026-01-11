package com.example.clashive.models;

import androidx.annotation.NonNull;
import java.util.Date;

public class User {
    private String uid;
    private String username;
    private String email;
    private String pubgId;
    private String bio;
    private String profileImageUrl;
    private String profileImageBase64;
    private boolean hasProfileImage;
    private String phoneNumber;
    private String country;
    private Date createdAt;
    private Date updatedAt;

    public User() {
        this.createdAt = new Date();
        this.updatedAt = new Date();
        this.hasProfileImage = false;
    }

    public User(String uid, String username, String email, String pubgId) {
        this.uid = uid;
        this.username = username;
        this.email = email;
        this.pubgId = pubgId;
        this.createdAt = new Date();
        this.updatedAt = new Date();
        this.hasProfileImage = false;
        this.profileImageUrl = getDefaultAvatarUrl(username);
    }

    public User(String uid, String username, String email, String pubgId,
                String profileImageUrl, String profileImageBase64, boolean hasProfileImage,
                String phoneNumber, String country, Date createdAt, Date updatedAt) {
        this.uid = uid;
        this.username = username;
        this.email = email;
        this.pubgId = pubgId;
        this.profileImageUrl = profileImageUrl;
        this.profileImageBase64 = profileImageBase64;
        this.hasProfileImage = hasProfileImage;
        this.phoneNumber = phoneNumber;
        this.country = country;
        this.createdAt = createdAt != null ? createdAt : new Date();
        this.updatedAt = updatedAt != null ? updatedAt : new Date();
    }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPubgId() { return pubgId; }
    public void setPubgId(String pubgId) { this.pubgId = pubgId; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public String getProfileImageUrl() { return profileImageUrl; }
    public void setProfileImageUrl(String profileImageUrl) { this.profileImageUrl = profileImageUrl; }

    public String getProfileImageBase64() { return profileImageBase64; }
    public void setProfileImageBase64(String profileImageBase64) {
        this.profileImageBase64 = profileImageBase64;
        this.hasProfileImage = (profileImageBase64 != null && !profileImageBase64.isEmpty());
    }

    public boolean isHasProfileImage() { return hasProfileImage; }
    public void setHasProfileImage(boolean hasProfileImage) { this.hasProfileImage = hasProfileImage; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }

    public Date getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Date updatedAt) { this.updatedAt = updatedAt; }

    public String getBestProfileImage() {
        if (profileImageBase64 != null && !profileImageBase64.isEmpty()) return profileImageBase64;
        if (profileImageUrl != null && !profileImageUrl.isEmpty()) return profileImageUrl;
        return getDefaultAvatarUrl(username);
    }

    public static String getDefaultAvatarUrl(String username) {
        String seed = (username == null || username.isEmpty()) ? "user" : username.replaceAll("[^a-zA-Z0-9]", "");
        return "https://api.dicebear.com/7.x/avataaars/svg?seed=" + seed + "&backgroundColor=1a2a3a";
    }

    public String getDisplayName() {
        if (username != null && !username.isEmpty()) return username;
        if (email != null && !email.isEmpty()) return email.split("@")[0];
        return "User";
    }

    @NonNull
    @Override
    public String toString() {
        return "User{uid='" + uid + "', username='" + username + "'}";
    }
}
