package com.example.clashive.viewmodels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.clashive.ai.GroqManager;
import com.example.clashive.firebase.AuthManager;
import com.example.clashive.firebase.StatsRepository;
import com.example.clashive.firebase.UserRepository;
import com.example.clashive.models.PlayerStats;
import com.example.clashive.models.User;
import com.google.firebase.auth.FirebaseUser;

public class ProfileViewModel extends ViewModel {

    private final UserRepository userRepository;
    private final StatsRepository statsRepository;
    private final GroqManager groqManager;

    private final MutableLiveData<User> currentUser = new MutableLiveData<>();
    private final MutableLiveData<PlayerStats> playerStats = new MutableLiveData<>();
    private final MutableLiveData<String> toastMessage = new MutableLiveData<>();
    private final MutableLiveData<Boolean> aiLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> aiGeneratedBio = new MutableLiveData<>();

    public ProfileViewModel() {
        userRepository = UserRepository.getInstance();
        statsRepository = StatsRepository.getInstance();
        groqManager = new GroqManager();
    }

    public void loadUser(String userId) {
        userRepository.getUser(userId).observeForever(user -> {
            currentUser.setValue(user);
        });
        statsRepository.getPlayerStats(userId).observeForever(stats -> {
            playerStats.setValue(stats);
        });
    }

    public LiveData<User> getUser() {
        return currentUser;
    }

    public LiveData<PlayerStats> getStats() {
        return playerStats;
    }

    public LiveData<String> getToastMessage() {
        return toastMessage;
    }

    public LiveData<Boolean> isAiLoading() {
        return aiLoading;
    }

    public LiveData<String> getAiGeneratedBio() {
        return aiGeneratedBio;
    }

    public void updateProfile(String name, String pubgId, String bio, String base64Image) {
        User user = currentUser.getValue();
        if (user == null)
            return;

        user.setUsername(name);
        user.setPubgId(pubgId);
        user.setBio(bio);
        if (base64Image != null) {
            user.setProfileImageBase64(base64Image);
            user.setHasProfileImage(true);
        }

        userRepository.updateProfile(user, new UserRepository.RepositoryCallback() {
            @Override
            public void onSuccess() {
                toastMessage.setValue("Profile Updated!");
                // Sync with stats
                statsRepository.syncProfileToStats(user.getUid(), name, base64Image);
                // Refresh local data
                currentUser.setValue(user);
            }

            @Override
            public void onError(String message) {
                toastMessage.setValue("Update Failed: " + message);
            }
        });
    }

    public void generateAiBio(String name, String pubgId) {
        aiLoading.setValue(true);
        groqManager.generateGamingBio(name, pubgId, new GroqManager.GroqCallback() {
            @Override
            public void onSuccess(String bio) {
                aiLoading.postValue(false);
                aiGeneratedBio.postValue(bio);
            }

            @Override
            public void onFailure(Exception e) {
                aiLoading.postValue(false);
                toastMessage.postValue("AI Generation Failed");
            }
        });
    }

    public void deleteAccount(UserRepository.RepositoryCallback callback) {
        User user = currentUser.getValue();
        if (user == null)
            return;

        userRepository.deleteUser(user.getUid(), new UserRepository.RepositoryCallback() {
            @Override
            public void onSuccess() {
                // Now delete Auth
                FirebaseUser fUser = AuthManager.getAuth().getCurrentUser();
                if (fUser != null) {
                    fUser.delete().addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            callback.onSuccess();
                        } else {
                            callback.onError("Auth deletion failed. Re-login required.");
                        }
                    });
                } else {
                    callback.onSuccess(); // Data deleted, but auth user null?
                }
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }
}
