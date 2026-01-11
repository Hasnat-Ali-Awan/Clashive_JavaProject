<div align="center">

# 🏆 Clashive
### Dominate the Arena. Organize the Chaos.

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white)](https://www.android.com/)
[![Firebase](https://img.shields.io/badge/Backend-Firebase-FFCA28?style=flat-square&logo=firebase&logoColor=black)](https://firebase.google.com/)
[![Language](https://img.shields.io/badge/Language-Java-ED8B00?style=flat-square&logo=java&logoColor=white)](https://www.java.com/)
[![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)](LICENSE)

**Clashive** is the ultimate esports companion tailored for the **PUBG Mobile** community. We bridge the gap between organizer ambition and player performance, delivering a seamless, real-time tournament experience.

[Features](#-features) • [Tech Stack](#-tech-stack) • [Installation](#-installation--setup) • [Structure](#-project-structure) • [Contributing](#-contributing)

</div>

---

## 🚀 Features

### 🎮 For Players
> *Elevate your game with professional-grade tools.*

*   **🏆 Tournament Discovery**: Instantly browse and secure your slot in high-stakes tournaments.
*   **📊 Pro-Level Stats**: deep-dive into your performance—track K/D ratio, wins, matches, and rank progression.
*   **⚡ Live Leaderboards**: Watch the competition unfold in real-time. See exactly where you stand.
*   **💬 War Rooms**: coordinate with your squad or banter with rivals in tournament-specific chat rooms.
*   **🔔 Instant Intel**: Never miss a match. Get real-time alerts via Firebase Cloud Messaging.

### 📢 For Organizers
> *Command your tournament with ease and precision.*

*   **🛠️ Effortless Management**: Create custom tournaments in seconds.
*   **📣 Blast Announcements**: Push critical updates to all participants instantly.
*   **👥 Roster Control**: clear oversight of every player and team profile.

---

## 🛠 Tech Stack

Built with robust, modern Android technologies to ensure stability and speed.

| Category | Technology |
| :--- | :--- |
| **Language** | Java (JDK 11) |
| **SDK** | Min: `API 24` (Android 7.0) • Target: `API 36` |
| **Backend** | Firebase (Firestore, Auth, Cloud Messaging, Storage) |
| **Architecture** | MVVM / Repository Pattern w/ View Binding |
| **UI/UX** | Lottie Animations `6.5.0` • Glide `4.16.0` • CircleImageView |
| **Networking** | OkHttp |

---

## 📸 Screenshots

| Home Dashboard | Tournament Details | Leaderboard |
|:---:|:---:|:---:|
| *Coming Soon* | *Coming Soon* | *Coming Soon* |

---

## 🏗 Installation & Setup

Ready to deploy? Follow these steps to get **Clashive** running locally.

### Prerequisites
*   Android Studio Ladybug or newer
*   Java Development Kit (JDK) 11
*   A Firebase Project

### Quick Start

1.  **Clone the Repo**
    ```bash
    git clone https://github.com/Hasnat-Ali-Awan/Clashive_JavaProject.git
    ```

2.  **Firebase Configuration**
    *   Create a project in the [Firebase Console](https://console.firebase.google.com/).
    *   Add an Android app: `com.example.clashive`.
    *   Download `google-services.json` and move it to `app/`.
    *   Enable **Authentication** (Email/Google), **Firestore**, and **Storage**.

3.  **Launch**
    *   Open in Android Studio.
    *   Sync Gradle.
    *   **Run** 🚀

---

## 📁 Project Structure

Engineered for scalability and clarity.

```text
com.example.clashive
├── MainActivity.java       # Core navigation
├── *Fragment.java          # UI Screens (Home, Profile, Tournaments)
├── *Adapter.java           # Adapters for RecyclerViews
├── firebase/               # Firestore & Auth Logic
├── models/                 # Data Models (User, Tournament)
├── utils/                  # Helper Utilities
└── ai/                     # Next-Gen AI Features
```

---

## 🤝 Contributing

We love contributions! Got a killer feature idea?

1.  **Fork** the project.
2.  Create your **Feature Branch** (`git checkout -b feature/AmazingFeature`).
3.  **Commit** your changes (`git commit -m 'Add AmazingFeature'`).
4.  **Push** to the branch (`git push origin feature/AmazingFeature`).
5.  Open a **Pull Request**.

---

## 📄 License

Distributed under the MIT License. See `LICENSE` for more information.

<div align="center">
    <i>Developed with ❤️ for the gaming community.</i>
</div>
