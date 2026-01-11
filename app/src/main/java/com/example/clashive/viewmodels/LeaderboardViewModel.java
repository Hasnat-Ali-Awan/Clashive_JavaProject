package com.example.clashive.viewmodels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.clashive.firebase.StatsRepository;
import com.example.clashive.models.PlayerStats;

import java.util.List;

public class LeaderboardViewModel extends ViewModel {

    private final StatsRepository repository;
    private final MutableLiveData<List<PlayerStats>> leaderboardList = new MutableLiveData<>();
    private final MutableLiveData<RankingInfo> userRank = new MutableLiveData<>();
    private final MutableLiveData<String> filterField = new MutableLiveData<>("kdRatio");
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();

    public LeaderboardViewModel() {
        repository = StatsRepository.getInstance();
        refresh();
    }

    public LiveData<List<PlayerStats>> getLeaderboardList() {
        return leaderboardList;
    }

    public LiveData<RankingInfo> getUserRank() {
        return userRank;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public LiveData<String> getError() {
        return error;
    }

    public void setFilter(String field) {
        if (!field.equals(filterField.getValue())) {
            filterField.setValue(field);
            refresh();
        }
    }

    public void refresh() {
        String field = filterField.getValue();
        if (field == null)
            return;

        isLoading.setValue(true);
        repository.getTopPlayers(field, new StatsRepository.RepoCallback<List<PlayerStats>>() {
            @Override
            public void onSuccess(List<PlayerStats> result) {
                leaderboardList.setValue(result);
                isLoading.setValue(false);
            }

            @Override
            public void onError(String err) {
                error.setValue(err);
                isLoading.setValue(false);
            }
        });
    }

    public void calculateUserRank(String userId, Number myValue) {
        String field = filterField.getValue();
        if (field == null)
            return;

        repository.getUserRank(userId, field, myValue, new StatsRepository.RepoCallback<Integer>() {
            @Override
            public void onSuccess(Integer rank) {
                userRank.setValue(new RankingInfo(rank, myValue));
            }

            @Override
            public void onError(String err) {
                // Silently fail or log for rank calc
            }
        });
    }

    public void setUserRank(int rank, Number value) {
        userRank.setValue(new RankingInfo(rank, value));
    }

    public static class RankingInfo {
        public int rank;
        public Number value;

        public RankingInfo(int rank, Number value) {
            this.rank = rank;
            this.value = value;
        }
    }
}
