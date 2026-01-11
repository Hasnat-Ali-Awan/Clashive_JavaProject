package com.example.clashive.viewmodels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.example.clashive.models.Tournament;
import com.example.clashive.models.User;
import com.example.clashive.repositories.TournamentRepository;

public class TournamentViewModel extends ViewModel {

    private final TournamentRepository repository;
    private LiveData<Tournament> tournamentLiveData;
    private String tournamentId;

    public TournamentViewModel() {
        repository = TournamentRepository.getInstance();
    }

    public void init(String tournamentId) {
        if (this.tournamentId != null && this.tournamentId.equals(tournamentId)) {
            return;
        }
        this.tournamentId = tournamentId;
        tournamentLiveData = repository.getTournamentDetails(tournamentId);
    }

    public LiveData<Tournament> getTournament() {
        return tournamentLiveData;
    }

    public void joinSolo(String userId, String tournamentTitle, TournamentRepository.RepositoryCallback callback) {
        repository.joinTournamentSolo(tournamentId, userId, tournamentTitle, callback);
    }

    public void createSquad(String name, User currentUser, String tournamentTitle,
            TournamentRepository.RepositoryCallback callback) {
        repository.createSquad(tournamentId, name, currentUser, tournamentTitle, callback);
    }

    public void joinSquadWithCode(String code, User currentUser, String tournamentTitle, int teamLimit,
            TournamentRepository.RepositoryCallback callback) {
        repository.joinSquadWithCode(code, tournamentId, currentUser, tournamentTitle, teamLimit, callback);
    }

    public void postAnnouncement(String text, String tournamentTitle, java.util.List<String> joinedPlayers,
            TournamentRepository.RepositoryCallback callback) {
        repository.postAnnouncement(tournamentId, text, tournamentTitle, joinedPlayers, callback);
    }

    public void sendMessage(User currentUser, String text, TournamentRepository.RepositoryCallback callback) {
        repository.sendMessage(tournamentId, currentUser, text, callback);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        repository.removeListener();
    }
}
