package com.example.clashive.models;

import java.util.Date;

public class Notification {
    private String id;
    private String title;
    private String message;
    private String type; // e.g., "TOURNAMENT_JOIN", "ANNOUNCEMENT", "UPCOMING_MATCH"
    private String relatedId; // e.g., tournamentId
    private Date timestamp;
    private boolean read;

    public Notification() {
        this.timestamp = new Date();
        this.read = false;
    }

    public Notification(String id, String title, String message, String type, String relatedId) {
        this.id = id;
        this.title = title;
        this.message = message;
        this.type = type;
        this.relatedId = relatedId;
        this.timestamp = new Date();
        this.read = false;
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getRelatedId() { return relatedId; }
    public void setRelatedId(String relatedId) { this.relatedId = relatedId; }

    public Date getTimestamp() { return timestamp; }
    public void setTimestamp(Date timestamp) { this.timestamp = timestamp; }

    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
}
