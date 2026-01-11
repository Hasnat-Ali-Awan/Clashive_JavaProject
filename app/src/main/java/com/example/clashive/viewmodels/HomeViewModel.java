package com.example.clashive.viewmodels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.clashive.firebase.StatsRepository;
import com.example.clashive.firebase.UserRepository;
import com.example.clashive.models.PlayerStats;
import com.example.clashive.models.User;

public class HomeViewModel extends ViewModel {

    private final UserRepository userRepository;
    private final StatsRepository statsRepository;

    private final MutableLiveData<User> user = new MutableLiveData<>();
    private final MutableLiveData<PlayerStats> stats = new MutableLiveData<>();

    public HomeViewModel() {
        userRepository = UserRepository.getInstance();
        statsRepository = StatsRepository.getInstance();
    }

    public void loadDashboard(String userId) {
        if (userId == null)
            return;

        // Load User Data
        userRepository.getUser(userId).observeForever(u -> {
            if (u != null)
                user.setValue(u);
        });

        // Load Stats Data
        statsRepository.getPlayerStats(userId).observeForever(s -> {
            if (s != null)
                stats.setValue(s);
        });
    }

    public LiveData<User> getUser() {
        return user;
    }

    public LiveData<PlayerStats> getStats() {
        return stats;
    }
}
