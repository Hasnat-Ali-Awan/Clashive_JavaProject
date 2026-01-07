package com.example.clashive;

import android.app.AlertDialog;
import android.os.Bundle;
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
import com.example.clashive.models.Tournament;
import com.example.clashive.models.User;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.messaging.FirebaseMessaging;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class TournamentDetailFragment extends Fragment {

    private FragmentTournamentDetailBinding binding;
    private String tournamentId;
    private Tournament tournament;
    private User currentUser;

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

        // Subscribe to this tournament's topic for notifications
        FirebaseMessaging.getInstance().subscribeToTopic("tournament_" + tournamentId)
                .addOnCompleteListener(task -> {
                    // Subscription successful
                });

        loadCurrentUser();
        listenToTournament();
        setupClickListeners();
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
        FirestoreManager.getDB().collection("tournaments").document(tournamentId)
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
        String hostText = getString(R.string.host_label, tournament.getCreatorName());
        binding.tvDetailHost.setText(hostText);

        String currentUid = AuthManager.getAuth().getUid();
        boolean isCreator = currentUid != null && currentUid.equals(tournament.getCreatorId());
        boolean isJoined = currentUid != null && tournament.getJoinedPlayers() != null && tournament.getJoinedPlayers().contains(currentUid);

        binding.btnAddAnnouncement.setVisibility(isCreator ? View.VISIBLE : View.GONE);
        binding.layoutMessageInput.setVisibility(isJoined ? View.VISIBLE : View.GONE);
        binding.tvJoinToChat.setVisibility(isJoined ? View.GONE : View.VISIBLE);

        setupAnnouncements();
        setupMessages();
    }

    private void setupAnnouncements() {
        if (tournament.getAnnouncements() == null || tournament.getAnnouncements().isEmpty()) {
            binding.tvNoAnnouncements.setVisibility(View.VISIBLE);
            binding.rvAnnouncements.setVisibility(View.GONE);
        } else {
            binding.tvNoAnnouncements.setVisibility(View.GONE);
            binding.rvAnnouncements.setVisibility(View.VISIBLE);
            binding.rvAnnouncements.setLayoutManager(new LinearLayoutManager(getContext()));
            binding.rvAnnouncements.setAdapter(new AnnouncementsAdapter(tournament.getAnnouncements()));
        }
    }

    private void setupMessages() {
        if (tournament.getMessages() == null || tournament.getMessages().isEmpty()) {
            binding.tvNoMessages.setVisibility(View.VISIBLE);
            binding.rvMessages.setVisibility(View.GONE);
        } else {
            binding.tvNoMessages.setVisibility(View.GONE);
            binding.rvMessages.setVisibility(View.VISIBLE);
            binding.rvMessages.setLayoutManager(new LinearLayoutManager(getContext()));
            binding.rvMessages.setAdapter(new MessagesAdapter(tournament.getMessages()));
            if (!tournament.getMessages().isEmpty()) {
                binding.rvMessages.scrollToPosition(tournament.getMessages().size() - 1);
            }
        }
    }

    private void setupClickListeners() {
        binding.toolbar.setNavigationOnClickListener(v -> {
            if (isAdded()) getParentFragmentManager().popBackStack();
        });
        
        binding.btnAddAnnouncement.setOnClickListener(v -> showAddAnnouncementDialog());
        
        binding.btnSendMessage.setOnClickListener(v -> sendMessage());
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
                .addOnFailureListener(e -> {
                    if (isAdded()) Toast.makeText(getContext(), "Failed to post", Toast.LENGTH_SHORT).show();
                });
    }

    private void sendMessage() {
        if (binding.etMessage.getText() == null) return;
        String text = binding.etMessage.getText().toString().trim();
        if (text.isEmpty() || currentUser == null) return;

        Tournament.Message msg = new Tournament.Message(currentUser.getUid(), currentUser.getDisplayName(), text);
        binding.etMessage.setText("");

        FirestoreManager.getDB().collection("tournaments").document(tournamentId)
                .update("messages", FieldValue.arrayUnion(msg))
                .addOnFailureListener(e -> {
                    if (isAdded()) Toast.makeText(getContext(), "Failed to send", Toast.LENGTH_SHORT).show();
                });
    }

    private static class AnnouncementsAdapter extends RecyclerView.Adapter<AnnouncementsAdapter.VH> {
        private final java.util.List<Tournament.Announcement> list;
        AnnouncementsAdapter(java.util.List<Tournament.Announcement> list) { this.list = list; }
        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            View v = LayoutInflater.from(p.getContext()).inflate(R.layout.item_announcement, p, false);
            return new VH(v);
        }
        @Override public void onBindViewHolder(@NonNull VH h, int p) {
            Tournament.Announcement a = list.get(list.size() - 1 - p);
            h.text.setText(a.text);
            h.time.setText(new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(new Date(a.timestamp)));
        }
        @Override public int getItemCount() { return list.size(); }
        static class VH extends RecyclerView.ViewHolder {
            android.widget.TextView text, time;
            VH(View v) { super(v); text = v.findViewById(R.id.tvAnnouncementText); time = v.findViewById(R.id.tvAnnouncementTime); }
        }
    }

    private static class MessagesAdapter extends RecyclerView.Adapter<MessagesAdapter.VH> {
        private final java.util.List<Tournament.Message> list;
        MessagesAdapter(java.util.List<Tournament.Message> list) { this.list = list; }
        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            View v = LayoutInflater.from(p.getContext()).inflate(R.layout.item_message, p, false);
            return new VH(v);
        }
        @Override public void onBindViewHolder(@NonNull VH h, int p) {
            Tournament.Message m = list.get(p);
            h.name.setText(m.userName);
            h.text.setText(m.text);
            h.time.setText(new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(new Date(m.timestamp)));
        }
        @Override public int getItemCount() { return list.size(); }
        static class VH extends RecyclerView.ViewHolder {
            android.widget.TextView name, text, time;
            VH(View v) { super(v); name = v.findViewById(R.id.tvUserName); text = v.findViewById(R.id.tvMessageText); time = v.findViewById(R.id.tvMessageTime); }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
