# Clashive 🎮

Clashive is a feature-rich Android application designed for competitive gamers to organize, join, and track performance in gaming tournaments. Specifically tailored for the PUBG Mobile community, it bridges the gap between tournament organizers and players with real-time updates and comprehensive stat tracking.

## 🚀 Features

### For Players
- **Tournament Discovery:** Browse and join active tournaments easily.
- **Player Statistics:** Track your gaming progress including K/D ratio, total wins, matches played, and current rank.
- **Live Leaderboards:** See where you stand against the competition.
- **Real-time Chat:** Communicate with fellow participants within tournament-specific chat rooms.
- **Instant Notifications:** Stay updated with tournament announcements via Firebase Cloud Messaging.

### For Organizers
- **Tournament Management:** Create and manage tournaments with ease.
- **Announcements:** Post real-time updates to all participants.
- **Player Management:** Keep track of joined players and their profiles.

## 🛠 Tech Stack

- **Language:** Java
- **Database & Backend:** Firebase Firestore (NoSQL)
- **Authentication:** Firebase Auth (Email/Password, Google Sign-In)
- **Cloud Messaging:** Firebase Cloud Messaging (FCM) for push notifications
- **Image Processing:** Glide (for efficient image loading) & CircleImageView
- **Animations:** Lottie for smooth, interactive UI transitions
- **Architecture:** 
    - MVVM (Model-View-ViewModel) / Repository Pattern
    - View Binding for robust UI interactions
    - Fragment-based navigation

## 📸 Screenshots

| Home Dashboard | Tournament Details | Leaderboard |
|:---:|:---:|:---:|
| *Coming Soon* | *Coming Soon* | *Coming Soon* |

## 🏗 Installation & Setup

1.  **Clone the repository:**
    ```bash
    git clone https://github.com/yourusername/Clashive.git
    ```
2.  **Firebase Configuration:**
    - Create a new project in the [Firebase Console](https://console.firebase.google.com/).
    - Add an Android app with the package name `com.example.clashive`.
    - Download the `google-services.json` file and place it in the `app/` directory.
    - Enable **Authentication**, **Firestore Database**, and **Storage**.
3.  **Build the Project:**
    - Open the project in Android Studio.
    - Sync Gradle files.
    - Run the application on an emulator or physical device.

## 📁 Project Structure

- `com.example.clashive.firebase`: Contains Firestore and Auth management logic.
- `com.example.clashive.models`: Data models for User, Tournament, and PlayerStats.
- `com.example.clashive.ui`: Fragments and Activities for different screens.
- `com.example.clashive.adapters`: RecyclerView adapters for lists.

## 🤝 Contributing

Contributions are welcome! If you have suggestions for improvement or new features, feel free to fork the repo and create a pull request.

1. Fork the Project
2. Create your Feature Branch (`git checkout -b feature/AmazingFeature`)
3. Commit your Changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the Branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

## 📄 License

Distributed under the MIT License. See `LICENSE` for more information.

---
*Developed with ❤️ for the gaming community.*
