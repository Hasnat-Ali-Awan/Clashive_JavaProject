package com.example.clashive.models;

import java.util.Date;
import java.util.Map;

public class PlayerStats {
    private String userId;
    private String username;
    private String profileImageUrl;
    private String profileImageBase64;
    private int totalMatches;
    private int wins;
    private int top10;
    private int kills;
    private int deaths;
    private double kdRatio;
    private double winRate;
    private int avgDamage;
    private String currentRank;
    private int rankPoints;
    private Map<String, Object> recentMatches;
    private Date lastUpdated;

    // Required empty constructor for Firestore
    public PlayerStats() {
        this.totalMatches = 0;
        this.wins = 0;
        this.top10 = 0;
        this.kills = 0;
        this.deaths = 0;
        this.kdRatio = 0.0;
        this.winRate = 0.0;
        this.avgDamage = 0;
        this.currentRank = "Bronze";
        this.rankPoints = 0;
        this.lastUpdated = new Date();
    }

    // Constructor with userId
    public PlayerStats(String userId) {
        this();
        this.userId = userId;
    }

    // Getters and Setters
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getProfileImageUrl() { return profileImageUrl; }
    public void setProfileImageUrl(String profileImageUrl) { this.profileImageUrl = profileImageUrl; }

    public String getProfileImageBase64() { return profileImageBase64; }
    public void setProfileImageBase64(String profileImageBase64) { this.profileImageBase64 = profileImageBase64; }

    public int getTotalMatches() { return totalMatches; }
    public void setTotalMatches(int totalMatches) {
        this.totalMatches = totalMatches;
        calculateStats();
    }

    public int getWins() { return wins; }
    public void setWins(int wins) {
        this.wins = wins;
        calculateStats();
    }

    public int getTop10() { return top10; }
    public void setTop10(int top10) { this.top10 = top10; }

    public int getKills() { return kills; }
    public void setKills(int kills) {
        this.kills = kills;
        calculateStats();
    }

    public int getDeaths() { return deaths; }
    public void setDeaths(int deaths) {
        this.deaths = deaths;
        calculateStats();
    }

    public double getKdRatio() { return kdRatio; }
    public void setKdRatio(double kdRatio) { this.kdRatio = kdRatio; }

    public double getWinRate() { return winRate; }
    public void setWinRate(double winRate) { this.winRate = winRate; }

    public int getAvgDamage() { return avgDamage; }
    public void setAvgDamage(int avgDamage) { this.avgDamage = avgDamage; }

    public String getCurrentRank() { return currentRank; }
    public void setCurrentRank(String currentRank) { this.currentRank = currentRank; }

    public int getRankPoints() { return rankPoints; }
    public void setRankPoints(int rankPoints) { this.rankPoints = rankPoints; }

    public Map<String, Object> getRecentMatches() { return recentMatches; }
    public void setRecentMatches(Map<String, Object> recentMatches) {
        this.recentMatches = recentMatches;
    }

    public Date getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(Date lastUpdated) { this.lastUpdated = lastUpdated; }

    // Calculate derived stats
    private void calculateStats() {
        if (deaths > 0) {
            this.kdRatio = (double) kills / deaths;
        } else {
            this.kdRatio = kills > 0 ? kills : 0.0;
        }

        if (totalMatches > 0) {
            this.winRate = ((double) wins / totalMatches) * 100;
        }

        this.lastUpdated = new Date();
    }

    public void addMatch(boolean win, int kills, int deaths, int damage) {
        this.totalMatches++;
        if (win) this.wins++;
        this.kills += kills;
        this.deaths += deaths;
        this.avgDamage = (this.avgDamage * (totalMatches - 1) + damage) / totalMatches;
        calculateStats();
    }

    @Override
    public String toString() {
        return "PlayerStats{" +
                "userId='" + userId + '\'' +
                ", username='" + username + '\'' +
                ", wins=" + wins +
                ", kdRatio=" + kdRatio +
                '}';
    }
}
