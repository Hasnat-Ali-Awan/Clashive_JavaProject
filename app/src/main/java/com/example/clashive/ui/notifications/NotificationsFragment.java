package com.example.clashive.ui.notifications;

import com.example.clashive.R;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.clashive.databinding.FragmentNotificationsBinding;
import com.example.clashive.databinding.ItemNotificationBinding;
import com.example.clashive.firebase.AuthManager;
import com.example.clashive.firebase.FirestoreManager;
import com.example.clashive.models.Notification;
import com.example.clashive.ui.tournament.TournamentDetailFragment;
import androidx.navigation.fragment.NavHostFragment;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class NotificationsFragment extends Fragment {

    private FragmentNotificationsBinding binding;
    private NotificationsAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentNotificationsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupRecyclerView();
        loadNotifications();
    }

    private void setupRecyclerView() {
        adapter = new NotificationsAdapter(new ArrayList<>(), notification -> {
            markAsRead(notification);
            if (notification.getRelatedId() != null) {
                openTournamentDetail(notification.getRelatedId());
            }
        });
        binding.rvNotifications.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvNotifications.setAdapter(adapter);
    }

    private void markAsRead(Notification notification) {
        String uid = AuthManager.getAuth().getUid();
        if (uid == null)
            return;
        FirestoreManager.getDB().collection("users").document(uid)
                .collection("notifications").document(notification.getId())
                .update("read", true);
    }

    private void openTournamentDetail(String tournamentId) {
        Bundle args = new Bundle();
        args.putString("tournamentId", tournamentId);
        NavHostFragment.findNavController(this)
                .navigate(R.id.nav_tournament_detail, args);
    }

    private void loadNotifications() {
        String uid = AuthManager.getAuth().getUid();
        if (uid == null)
            return;

        FirestoreManager.getDB().collection("users").document(uid).collection("notifications")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null || binding == null)
                        return;

                    List<Notification> list = new ArrayList<>();
                    for (com.google.firebase.firestore.QueryDocumentSnapshot doc : value) {
                        Notification n = doc.toObject(Notification.class);
                        n.setId(doc.getId());
                        list.add(n);
                    }

                    if (list.isEmpty()) {
                        binding.tvNoNotifications.setVisibility(View.VISIBLE);
                        binding.rvNotifications.setVisibility(View.GONE);
                    } else {
                        binding.tvNoNotifications.setVisibility(View.GONE);
                        binding.rvNotifications.setVisibility(View.VISIBLE);
                        adapter.setList(list);
                    }
                });
    }

    private interface OnNotificationClickListener {
        void onNotificationClick(Notification notification);
    }

    private static class NotificationsAdapter extends RecyclerView.Adapter<NotificationsAdapter.VH> {
        private List<Notification> list;
        private final OnNotificationClickListener listener;
        private final SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault());

        NotificationsAdapter(List<Notification> list, OnNotificationClickListener listener) {
            this.list = list;
            this.listener = listener;
        }

        void setList(List<Notification> newList) {
            this.list = newList;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            ItemNotificationBinding b = ItemNotificationBinding.inflate(LayoutInflater.from(p.getContext()), p, false);
            return new VH(b);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int p) {
            Notification n = list.get(p);
            h.b.tvNotifTitle.setText(n.getTitle());
            h.b.tvNotifMessage.setText(n.getMessage());
            if (n.getTimestamp() != null) {
                h.b.tvNotifTime.setText(sdf.format(n.getTimestamp()));
            } else {
                h.b.tvNotifTime.setText("Just now");
            }
            h.b.viewUnread.setVisibility(n.isRead() ? View.GONE : View.VISIBLE);

            h.itemView.setOnClickListener(v -> listener.onNotificationClick(n));
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            ItemNotificationBinding b;

            VH(ItemNotificationBinding b) {
                super(b.getRoot());
                this.b = b;
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
