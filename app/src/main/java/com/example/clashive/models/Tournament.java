package com.example.clashive.models;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class Tournament {
    private String id;
    private String title;
    private String description;
    private String mapName;
    private String rules;
    private String prizeWinner;
    private String prizeRunnerUp;
    private String creatorId;
    private String creatorName;
    private int maxPlayers; // or max squads
    private List<String> joinedPlayers;
    private List<String> joinedSquadIds; // New field for Squads
    private String type; // "Solo", "Duo", or "Squad"
    private String bannerUrl; // URL for the tournament banner image
    private Date createdAt;
    private long startTime;
    private String status; // e.g., "Open", "Started", "Finished"
    private List<Announcement> announcements;
    private List<Message> messages;

    public Tournament() {
        this.joinedPlayers = new ArrayList<>();
        this.joinedSquadIds = new ArrayList<>();
        this.announcements = new ArrayList<>();
        this.messages = new ArrayList<>();
        this.type = "Solo";
    }

    public Tournament(String id, String title, String description, String mapName, String rules, 
                      String prizeWinner, String prizeRunnerUp, String creatorId, String creatorName, 
                      int maxPlayers, long startTime, String type) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.mapName = mapName;
        this.rules = rules;
        this.prizeWinner = prizeWinner;
        this.prizeRunnerUp = prizeRunnerUp;
        this.creatorId = creatorId;
        this.creatorName = creatorName;
        this.maxPlayers = maxPlayers;
        this.startTime = startTime;
        this.type = type != null ? type : "Solo";
        this.joinedPlayers = new ArrayList<>();
        this.joinedSquadIds = new ArrayList<>();
        this.announcements = new ArrayList<>();
        this.messages = new ArrayList<>();
        this.createdAt = new Date();
        this.status = "Open";
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getMapName() { return mapName; }
    public void setMapName(String mapName) { this.mapName = mapName; }

    public String getRules() { return rules; }
    public void setRules(String rules) { this.rules = rules; }

    public String getPrizeWinner() { return prizeWinner; }
    public void setPrizeWinner(String prizeWinner) { this.prizeWinner = prizeWinner; }

    public String getPrizeRunnerUp() { return prizeRunnerUp; }
    public void setPrizeRunnerUp(String prizeRunnerUp) { this.prizeRunnerUp = prizeRunnerUp; }

    public String getCreatorId() { return creatorId; }
    public void setCreatorId(String creatorId) { this.creatorId = creatorId; }

    public String getCreatorName() { return creatorName; }
    public void setCreatorName(String creatorName) { this.creatorName = creatorName; }

    public int getMaxPlayers() { return maxPlayers; }
    public void setMaxPlayers(int maxPlayers) { this.maxPlayers = maxPlayers; }

    public List<String> getJoinedPlayers() { return joinedPlayers; }
    public void setJoinedPlayers(List<String> joinedPlayers) { this.joinedPlayers = joinedPlayers; }

    public List<String> getJoinedSquadIds() { return joinedSquadIds; }
    public void setJoinedSquadIds(List<String> joinedSquadIds) { this.joinedSquadIds = joinedSquadIds; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getBannerUrl() { return bannerUrl; }
    public void setBannerUrl(String bannerUrl) { this.bannerUrl = bannerUrl; }

    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }

    public long getStartTime() { return startTime; }
    public void setStartTime(long startTime) { this.startTime = startTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public List<Announcement> getAnnouncements() { return announcements; }
    public void setAnnouncements(List<Announcement> announcements) { this.announcements = announcements; }

    public List<Message> getMessages() { return messages; }
    public void setMessages(List<Message> messages) { this.messages = messages; }

    public boolean isFull() {
        if ("Squad".equalsIgnoreCase(type)) {
            return joinedSquadIds != null && joinedSquadIds.size() >= maxPlayers;
        }
        return joinedPlayers != null && joinedPlayers.size() >= maxPlayers;
    }

    public static class Announcement {
        public String text;
        public long timestamp;

        public Announcement() {}
        public Announcement(String text) {
            this.text = text;
            this.timestamp = System.currentTimeMillis();
        }
    }

    public static class Message {
        public String userId;
        public String userName;
        public String text;
        public long timestamp;

        public Message() {}
        public Message(String userId, String userName, String text) {
            this.userId = userId;
            this.userName = userName;
            this.text = text;
            this.timestamp = System.currentTimeMillis();
        }
    }
}
