package com.example.clashive.repositories;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.clashive.firebase.AuthManager;
import com.example.clashive.firebase.FirestoreManager;
import com.example.clashive.models.Notification;
import com.example.clashive.models.Squad;
import com.example.clashive.models.Tournament;
import com.example.clashive.models.User;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.UUID;

public class TournamentRepository {

    private static TournamentRepository instance;
    private ListenerRegistration tournamentListener;

    public static TournamentRepository getInstance() {
        if (instance == null) {
            instance = new TournamentRepository();
        }
        return instance;
    }

    public LiveData<java.util.List<Tournament>> getAllTournaments() {
        MutableLiveData<java.util.List<Tournament>> allTournaments = new MutableLiveData<>();

        FirestoreManager.getDB().collection("tournaments")
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null) {
                        allTournaments.setValue(new java.util.ArrayList<>());
                        return;
                    }
                    allTournaments.setValue(value.toObjects(Tournament.class));
                });
        return allTournaments;
    }

    public void deleteTournament(String tournamentId, RepositoryCallback callback) {
        FirestoreManager.getDB().collection("tournaments").document(tournamentId).delete()
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    public LiveData<Tournament> getTournamentDetails(String tournamentId) {
        MutableLiveData<Tournament> tournamentData = new MutableLiveData<>();

        if (tournamentListener != null) {
            tournamentListener.remove();
        }

        tournamentListener = FirestoreManager.getDB().collection("tournaments").document(tournamentId)
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null || !value.exists()) {
                        tournamentData.setValue(null);
                        return;
                    }
                    tournamentData.setValue(value.toObject(Tournament.class));
                });

        return tournamentData;
    }

    public void removeListener() {
        if (tournamentListener != null) {
            tournamentListener.remove();
            tournamentListener = null;
        }
    }

    public void joinTournamentSolo(String tournamentId, String userId, String tournamentTitle,
            RepositoryCallback callback) {
        FirestoreManager.getDB().collection("tournaments").document(tournamentId)
                .update("joinedPlayers", FieldValue.arrayUnion(userId))
                .addOnSuccessListener(aVoid -> {
                    sendNotification(userId, "Registration Success",
                            "You have successfully joined the tournament: " + tournamentTitle,
                            "TOURNAMENT_JOIN", tournamentId);
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    public void createSquad(String tournamentId, String name, User currentUser, String tournamentTitle,
            RepositoryCallback callback) {
        String squadId = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Squad squad = new Squad(squadId, name, currentUser.getUid(), tournamentId);
        squad.addMember(currentUser.getUid(), currentUser.getUsername());

        FirestoreManager.getDB().collection("squads").document(squadId).set(squad)
                .addOnSuccessListener(aVoid -> {
                    FirestoreManager.getDB().collection("tournaments").document(tournamentId)
                            .update("joinedSquadIds", FieldValue.arrayUnion(squadId),
                                    "joinedPlayers", FieldValue.arrayUnion(currentUser.getUid()))
                            .addOnSuccessListener(v -> {
                                sendNotification(currentUser.getUid(), "Team Created",
                                        "Your squad \"" + name + "\" is ready for " + tournamentTitle,
                                        "TOURNAMENT_JOIN", tournamentId);
                                callback.onSquadCreated(squadId);
                            });
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    public void joinSquadWithCode(String code, String tournamentId, User currentUser, String tournamentTitle,
            int teamLimit, RepositoryCallback callback) {
        FirestoreManager.getDB().collection("squads").document(code).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Squad squad = doc.toObject(Squad.class);
                        if (squad != null && squad.getTournamentId().equals(tournamentId)) {
                            if (squad.getMemberIds().size() < teamLimit) {
                                performSquadJoin(code, squad.getName(), tournamentId, currentUser, tournamentTitle,
                                        callback);
                            } else {
                                callback.onError("Team is full!");
                            }
                        } else {
                            callback.onError("Invalid Code for this tournament");
                        }
                    } else {
                        callback.onError("Code not found");
                    }
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    private void performSquadJoin(String code, String teamName, String tournamentId, User currentUser,
            String tournamentTitle, RepositoryCallback callback) {
        FirestoreManager.getDB().collection("squads").document(code)
                .update("memberIds", FieldValue.arrayUnion(currentUser.getUid()),
                        "memberNames", FieldValue.arrayUnion(currentUser.getUsername()))
                .addOnSuccessListener(aVoid -> {
                    FirestoreManager.getDB().collection("tournaments").document(tournamentId)
                            .update("joinedPlayers", FieldValue.arrayUnion(currentUser.getUid()))
                            .addOnSuccessListener(v -> {
                                sendNotification(currentUser.getUid(), "Joined Team",
                                        "You joined team \"" + teamName + "\" for " + tournamentTitle,
                                        "TOURNAMENT_JOIN", tournamentId);
                                callback.onSuccess();
                            });
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    public void postAnnouncement(String tournamentId, String text, String tournamentTitle,
            java.util.List<String> joinedPlayers, RepositoryCallback callback) {
        Tournament.Announcement announcement = new Tournament.Announcement(text);
        FirestoreManager.getDB().collection("tournaments").document(tournamentId)
                .update("announcements", FieldValue.arrayUnion(announcement))
                .addOnSuccessListener(aVoid -> {
                    if (joinedPlayers != null) {
                        for (String uid : joinedPlayers) {
                            sendNotification(uid, "New Announcement",
                                    tournamentTitle + ": " + text,
                                    "ANNOUNCEMENT", tournamentId);
                        }
                    }
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    public void sendMessage(String tournamentId, User currentUser, String text, RepositoryCallback callback) {
        Tournament.Message msg = new Tournament.Message(currentUser.getUid(), currentUser.getUsername(), text);
        FirestoreManager.getDB().collection("tournaments").document(tournamentId)
                .update("messages", FieldValue.arrayUnion(msg))
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
        // No success callback needed for chat usually, optimistic update or just
        // listener update
    }

    private void sendNotification(String userId, String title, String msg, String type, String tournamentId) {
        String notifId = UUID.randomUUID().toString();
        Notification notification = new Notification(notifId, title, msg, type, tournamentId);
        FirestoreManager.getDB().collection("users").document(userId)
                .collection("notifications").document(notifId).set(notification);
    }

    public interface RepositoryCallback {
        default void onSuccess() {
        }

        default void onSquadCreated(String squadId) {
        }

        void onError(String message);
    }
}
