package com.example.clashive;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.text.InputType;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.clashive.databinding.FragmentTournamentDetailBinding;
import com.example.clashive.firebase.AuthManager;
import com.example.clashive.firebase.FirestoreManager;
import com.example.clashive.models.Notification;
import com.example.clashive.models.Squad;
import com.example.clashive.models.Tournament;
import com.example.clashive.models.User;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.messaging.FirebaseMessaging;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class TournamentDetailFragment extends Fragment {

    private FragmentTournamentDetailBinding binding;
    private String tournamentId;
    private Tournament tournament;
    private User currentUser;
    private ListenerRegistration tournamentListener;
    
    private AnnouncementsAdapter announcementsAdapter;
    private MessagesAdapter messagesAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentTournamentDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            tournamentId = getArguments().getString("tournamentId");
        }

        if (tournamentId == null) {
            if (isAdded()) getParentFragmentManager().popBackStack();
            return;
        }

        FirebaseMessaging.getInstance().subscribeToTopic("tournament_" + tournamentId);

        setupRecyclerViews();
        loadCurrentUser();
        listenToTournament();
        setupClickListeners();
    }

    private void setupRecyclerViews() {
        announcementsAdapter = new AnnouncementsAdapter(new ArrayList<>());
        binding.rvAnnouncements.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvAnnouncements.setAdapter(announcementsAdapter);

        messagesAdapter = new MessagesAdapter(new ArrayList<>());
        binding.rvMessages.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvMessages.setAdapter(messagesAdapter);
    }

    private void loadCurrentUser() {
        String uid = AuthManager.getAuth().getUid();
        if (uid == null) return;

        FirestoreManager.getDB().collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    if (isAdded() && doc.exists()) {
                        currentUser = doc.toObject(User.class);
                        updateUI();
                    }
                });
    }

    private void listenToTournament() {
        tournamentListener = FirestoreManager.getDB().collection("tournaments").document(tournamentId)
                .addSnapshotListener((value, error) -> {
                    if (!isAdded()) return;
                    if (error != null || value == null || !value.exists()) return;
                    tournament = value.toObject(Tournament.class);
                    updateUI();
                });
    }

    private void updateUI() {
        if (tournament == null || binding == null) return;

        binding.tvDetailTitle.setText(tournament.getTitle());
        String hostName = tournament.getCreatorName() != null ? tournament.getCreatorName() : "Elite Host";
        binding.tvDetailHost.setText("Hosted by: " + hostName);

        // RESOLVED: Display Rules and Description
        binding.tvDetailRules.setText(tournament.getRules() != null ? tournament.getRules() : "Standard rules apply.");
        binding.tvDetailDescription.setText(tournament.getDescription() != null ? tournament.getDescription() : "Join this elite battle!");
        
        // RESOLVED: Display Prize and Fee
        binding.tvDetailPrize.setText("₹" + tournament.getPrizeWinner());
        binding.tvDetailFee.setText("₹" + tournament.getEntryFee());

        // RESOLVED: Display Tournament Banner
        if (tournament.getBannerUrl() != null && !tournament.getBannerUrl().isEmpty()) {
            try {
                byte[] decodedBytes = Base64.decode(tournament.getBannerUrl(), Base64.DEFAULT);
                Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                binding.ivTournamentBanner.setImageBitmap(bitmap);
            } catch (Exception e) {
                binding.ivTournamentBanner.setImageResource(R.drawable.ic_launcher_background);
            }
        } else {
            binding.ivTournamentBanner.setImageResource(R.drawable.ic_launcher_background);
        }

        String type = tournament.getType() != null ? tournament.getType().toUpperCase() : "SOLO";
        binding.tvTournamentType.setText(type);

        int joinedCount = "Solo".equalsIgnoreCase(tournament.getType()) 
                ? (tournament.getJoinedPlayers() != null ? tournament.getJoinedPlayers().size() : 0)
                : (tournament.getJoinedSquadIds() != null ? tournament.getJoinedSquadIds().size() : 0);
        binding.tvSlotsCount.setText(String.format(Locale.getDefault(), "%d/%d", joinedCount, tournament.getMaxPlayers()));

        String currentUid = AuthManager.getAuth().getUid();
        boolean isCreator = currentUid != null && currentUid.equals(tournament.getCreatorId());
        boolean isJoined = currentUid != null && tournament.getJoinedPlayers() != null && tournament.getJoinedPlayers().contains(currentUid);

        binding.btnAddAnnouncement.setVisibility(isCreator ? View.VISIBLE : View.GONE);
        binding.layoutMessageInput.setVisibility(isJoined ? View.VISIBLE : View.GONE);
        binding.tvJoinToChat.setVisibility(isJoined ? View.GONE : View.VISIBLE);

        if (isJoined) {
            binding.btnJoin.setText("JOINED");
            binding.btnJoin.setEnabled(false);
            binding.btnJoin.setAlpha(0.6f);
        } else if (tournament.isFull()) {
            binding.btnJoin.setText("FULL");
            binding.btnJoin.setEnabled(false);
        } else {
            binding.btnJoin.setText("JOIN");
            binding.btnJoin.setEnabled(true);
        }

        updateAnnouncements();
        updateMessages();
    }

    private void updateAnnouncements() {
        List<Tournament.Announcement> list = tournament.getAnnouncements();
        if (list == null || list.isEmpty()) {
            binding.tvNoAnnouncements.setVisibility(View.VISIBLE);
            binding.rvAnnouncements.setVisibility(View.GONE);
        } else {
            binding.tvNoAnnouncements.setVisibility(View.GONE);
            binding.rvAnnouncements.setVisibility(View.VISIBLE);
            announcementsAdapter.setList(list);
        }
    }

    private void updateMessages() {
        List<Tournament.Message> list = tournament.getMessages();
        if (list == null || list.isEmpty()) {
            binding.tvNoMessages.setVisibility(View.VISIBLE);
            binding.rvMessages.setVisibility(View.GONE);
        } else {
            binding.tvNoMessages.setVisibility(View.GONE);
            binding.rvMessages.setVisibility(View.VISIBLE);
            int oldSize = messagesAdapter.getItemCount();
            messagesAdapter.setList(list);
            if (list.size() > oldSize) {
                binding.rvMessages.smoothScrollToPosition(list.size() - 1);
            }
        }
    }

    private void setupClickListeners() {
        binding.toolbar.setNavigationOnClickListener(v -> {
            if (isAdded()) getParentFragmentManager().popBackStack();
        });
        
        binding.btnAddAnnouncement.setOnClickListener(v -> showAddAnnouncementDialog());
        binding.btnSendMessage.setOnClickListener(v -> sendMessage());
        binding.btnJoin.setOnClickListener(v -> handleJoinClick());
    }

    private void handleJoinClick() {
        if (currentUser == null) {
            Toast.makeText(getContext(), "User data not loaded", Toast.LENGTH_SHORT).show();
            return;
        }

        String type = tournament.getType() != null ? tournament.getType() : "Solo";

        if ("Solo".equalsIgnoreCase(type)) {
            joinAsSolo();
        } else {
            showSquadJoinOptions();
        }
    }

    private void joinAsSolo() {
        FirestoreManager.getDB().collection("tournaments").document(tournamentId)
                .update("joinedPlayers", FieldValue.arrayUnion(currentUser.getUid()))
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(getContext(), "Joined Successfully!", Toast.LENGTH_SHORT).show();
                    sendNotification(currentUser.getUid(), "Registration Success", 
                        "You have successfully joined the tournament: " + tournament.getTitle(), 
                        "TOURNAMENT_JOIN");
                })
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Failed to join", Toast.LENGTH_SHORT).show());
    }

    private void showSquadJoinOptions() {
        String[] options = {"Create Team", "Join with Code"};
        new AlertDialog.Builder(getContext())
                .setTitle("Tournament Registration")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) showCreateSquadDialog();
                    else showJoinWithCodeDialog();
                }).show();
    }

    private void showCreateSquadDialog() {
        EditText et = new EditText(getContext());
        et.setHint("Enter Team Name");
        new AlertDialog.Builder(getContext())
                .setTitle("Create Team")
                .setView(et)
                .setPositiveButton("Create", (dialog, which) -> {
                    String teamName = et.getText().toString().trim();
                    if (!teamName.isEmpty()) createSquad(teamName);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void createSquad(String name) {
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
                                    "Your squad \"" + name + "\" is ready for " + tournament.getTitle(), 
                                    "TOURNAMENT_JOIN");
                            });
                    
                    new AlertDialog.Builder(getContext())
                            .setTitle("Team Created!")
                            .setMessage("Share this code with your teammates: " + squadId)
                            .setPositiveButton("OK", null)
                            .show();
                });
    }

    private void showJoinWithCodeDialog() {
        EditText et = new EditText(getContext());
        et.setHint("Enter 6-digit Code");
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        new AlertDialog.Builder(getContext())
                .setTitle("Join Team")
                .setView(et)
                .setPositiveButton("Join", (dialog, which) -> {
                    String code = et.getText().toString().trim().toUpperCase();
                    if (!code.isEmpty()) joinSquadWithCode(code);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void joinSquadWithCode(String code) {
        FirestoreManager.getDB().collection("squads").document(code).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Squad squad = doc.toObject(Squad.class);
                        if (squad != null && squad.getTournamentId().equals(tournamentId)) {
                            int limit = "Duo".equalsIgnoreCase(tournament.getType()) ? 2 : 4;
                            if (squad.getMemberIds().size() < limit) {
                                performSquadJoin(code, squad.getName());
                            } else {
                                Toast.makeText(getContext(), "Team is full!", Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            Toast.makeText(getContext(), "Invalid Code for this tournament", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(getContext(), "Code not found", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void performSquadJoin(String code, String teamName) {
        FirestoreManager.getDB().collection("squads").document(code)
                .update("memberIds", FieldValue.arrayUnion(currentUser.getUid()),
                        "memberNames", FieldValue.arrayUnion(currentUser.getUsername()))
                .addOnSuccessListener(aVoid -> {
                    FirestoreManager.getDB().collection("tournaments").document(tournamentId)
                            .update("joinedPlayers", FieldValue.arrayUnion(currentUser.getUid()))
                            .addOnSuccessListener(v -> {
                                sendNotification(currentUser.getUid(), "Joined Team", 
                                    "You joined team \"" + teamName + "\" for " + tournament.getTitle(), 
                                    "TOURNAMENT_JOIN");
                            });
                    Toast.makeText(getContext(), "Joined Team!", Toast.LENGTH_SHORT).show();
                });
    }

    private void showAddAnnouncementDialog() {
        if (getContext() == null) return;
        EditText et = new EditText(getContext());
        et.setHint("Enter announcement...");
        new AlertDialog.Builder(getContext())
                .setTitle("New Announcement")
                .setView(et)
                .setPositiveButton("Post", (dialog, which) -> {
                    String text = et.getText().toString().trim();
                    if (!text.isEmpty()) {
                        postAnnouncement(text);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void postAnnouncement(String text) {
        Tournament.Announcement announcement = new Tournament.Announcement(text);
        FirestoreManager.getDB().collection("tournaments").document(tournamentId)
                .update("announcements", FieldValue.arrayUnion(announcement))
                .addOnSuccessListener(aVoid -> {
                    // Notify all joined players
                    if (tournament.getJoinedPlayers() != null) {
                        for (String uid : tournament.getJoinedPlayers()) {
                            sendNotification(uid, "New Announcement", 
                                tournament.getTitle() + ": " + text, 
                                "ANNOUNCEMENT");
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) Toast.makeText(getContext(), "Failed to post", Toast.LENGTH_SHORT).show();
                });
    }

    private void sendNotification(String userId, String title, String msg, String type) {
        String notifId = UUID.randomUUID().toString();
        Notification notification = new Notification(notifId, title, msg, type, tournamentId);
        FirestoreManager.getDB().collection("users").document(userId)
                .collection("notifications").document(notifId).set(notification);
    }

    private void sendMessage() {
        if (binding.etMessage.getText() == null) return;
        String text = binding.etMessage.getText().toString().trim();
        if (text.isEmpty() || currentUser == null) return;

        Tournament.Message msg = new Tournament.Message(currentUser.getUid(), currentUser.getUsername(), text);
        binding.etMessage.setText("");

        FirestoreManager.getDB().collection("tournaments").document(tournamentId)
                .update("messages", FieldValue.arrayUnion(msg))
                .addOnFailureListener(e -> {
                    if (isAdded()) Toast.makeText(getContext(), "Failed to send", Toast.LENGTH_SHORT).show();
                });
    }

    private static class AnnouncementsAdapter extends RecyclerView.Adapter<AnnouncementsAdapter.VH> {
        private List<Tournament.Announcement> list;
        private final SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault());

        AnnouncementsAdapter(List<Tournament.Announcement> list) { this.list = list; }
        
        void setList(List<Tournament.Announcement> newList) {
            this.list = newList;
            notifyDataSetChanged();
        }

        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            View v = LayoutInflater.from(p.getContext()).inflate(R.layout.item_announcement, p, false);
            return new VH(v);
        }
        @Override public void onBindViewHolder(@NonNull VH h, int p) {
            Tournament.Announcement a = list.get(list.size() - 1 - p);
            h.text.setText(a.text);
            h.time.setText(sdf.format(new Date(a.timestamp)));
        }
        @Override public int getItemCount() { return list != null ? list.size() : 0; }
        static class VH extends RecyclerView.ViewHolder {
            android.widget.TextView text, time;
            VH(View v) { super(v); text = v.findViewById(R.id.tvAnnouncementText); time = v.findViewById(R.id.tvAnnouncementTime); }
        }
    }

    private static class MessagesAdapter extends RecyclerView.Adapter<MessagesAdapter.VH> {
        private List<Tournament.Message> list;
        private final SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());

        MessagesAdapter(List<Tournament.Message> list) { this.list = list; }

        void setList(List<Tournament.Message> newList) {
            this.list = newList;
            notifyDataSetChanged();
        }

        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            View v = LayoutInflater.from(p.getContext()).inflate(R.layout.item_message, p, false);
            return new VH(v);
        }
        @Override public void onBindViewHolder(@NonNull VH h, int p) {
            Tournament.Message m = list.get(p);
            h.name.setText(m.userName);
            h.text.setText(m.text);
            h.time.setText(sdf.format(new Date(m.timestamp)));
        }
        @Override public int getItemCount() { return list != null ? list.size() : 0; }
        static class VH extends RecyclerView.ViewHolder {
            android.widget.TextView name, text, time;
            VH(View v) { super(v); name = v.findViewById(R.id.tvUserName); text = v.findViewById(R.id.tvMessageText); time = v.findViewById(R.id.tvMessageTime); }
        }
    }

    @Override
    public void onDestroyView() {
        if (tournamentListener != null) {
            tournamentListener.remove();
        }
        super.onDestroyView();
        binding = null;
    }
}
