package com.example.clashive.models;

import java.util.ArrayList;
import java.util.List;

public class Squad {
    private String id;
    private String name;
    private String leaderId;
    private String tournamentId;
    private List<String> memberIds;
    private List<String> memberNames;

    public Squad() {
        this.memberIds = new ArrayList<>();
        this.memberNames = new ArrayList<>();
    }

    public Squad(String id, String name, String leaderId, String tournamentId) {
        this.id = id;
        this.name = name;
        this.leaderId = leaderId;
        this.tournamentId = tournamentId;
        this.memberIds = new ArrayList<>();
        this.memberNames = new ArrayList<>();
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getLeaderId() { return leaderId; }
    public void setLeaderId(String leaderId) { this.leaderId = leaderId; }

    public String getTournamentId() { return tournamentId; }
    public void setTournamentId(String tournamentId) { this.tournamentId = tournamentId; }

    public List<String> getMemberIds() { return memberIds; }
    public void setMemberIds(List<String> memberIds) { this.memberIds = memberIds; }

    public List<String> getMemberNames() { return memberNames; }
    public void setMemberNames(List<String> memberNames) { this.memberNames = memberNames; }

    public void addMember(String userId, String userName) {
        if (!memberIds.contains(userId)) {
            memberIds.add(userId);
            memberNames.add(userName);
        }
    }
}
