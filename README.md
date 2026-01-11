<div align="center">

# 🏆 Clashive: Elite Protocol
### Dominate the Arena. Organize the Chaos.

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white)](https://www.android.com/)
[![Firebase](https://img.shields.io/badge/Backend-Firebase-FFCA28?style=flat-square&logo=firebase&logoColor=black)](https://firebase.google.com/)
[![Language](https://img.shields.io/badge/Language-Java-ED8B00?style=flat-square&logo=java&logoColor=white)](https://www.java.com/)
[![Architecture](https://img.shields.io/badge/Architecture-MVVM-673AB7?style=flat-square)](https://developer.android.com/topic/architecture)
[![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)](LICENSE)

**Clashive** is the ultimate esports companion tailored for the **PUBG Mobile** community. We bridge the gap between organizer ambition and player performance, delivering a seamless, real-time tournament experience with a cutting-edge **Cyberpunk** aesthetic.

[Features](#-features) • [Elite Protocol](#-elite-protocol-visual-overhaul) • [Tech Stack](#-tech-stack) • [Installation](#-installation--setup) • [Architecture](#-architecture)

</div>

---

## ✨ Elite Protocol: Visual Overhaul
The app has undergone a massive UI/UX transformation, moving away from generic material design to a premium **Cyberpunk Gaming Aesthetic**.

*   **🌌 Deep Space Design System**: A unified dark theme using a curated palette of neon accents. 
*   **💎 Glassmorphism**: Semi-transparent "Glass" cards with glowing borders for a high-tech terminal feel.
*   **📜 Mission Intel Cards**: Redesigned tournament items with neon indicators and compact mission-style controls.
*   **📟 Datapad Input**: Enhanced tournament creation forms with neon focus states and "Terminal" typography.
*   **✨ Haptic Visuals**: Seamless Lottie animations for loading states, empty lists, and successful tournament publishes (Confetti!).

---

## 🚀 Key Features

### 🎮 For Players
> *Elevate your game with professional-grade tools.*

*   **🏆 Tournament Discovery**: Instantly browse and secure your slot in high-stakes tournaments.
*   **📊 Pro-Level Stats**: Deep-dive into your performance—track K/D ratio, wins, matches, and rank progression.
*   **⚡ Live Leaderboards**: Watch the competition unfold in real-time with color-coded rankings and "Elite" styling.
*   **🔔 System Notifications**: Real-time alerts for tournament updates, result announcements, and invitations.
*   **🤖 AI Bio Generation**: Let our AI "Neural Link" craft the perfect gaming bio based on your playstyle.

### 📢 For Organizers
> *Command your tournament with ease and precision.*

*   **🛠️ Effortless Creation**: Launch custom tournaments in seconds with our refined "Datapad" creator.
*   **🧠 AI Mission Briefings**: Generate professional titles, rules, and descriptions automatically using AI.
*   **📣 Signal Broadcasts**: Push critical updates to all participants instantly.
*   **👥 Tactical Oversight**: Clear control over player rosters and results.

---

## 🏗 Architecture
**Clashive** is built on a rock-solid foundation, ensuring scalability and performance.

*   **MVVM Architecture**: Clean separation of concerns between UI (Fragments), Logic (ViewModels), and Data (Repositories).
*   **Jetpack Navigation**: Single-activity architecture utilizing a unified `nav_graph.xml` for robust and fluid transitions.
*   **Real-time Data Sync**: Powered by Firestore Snapshot Listeners for instant updates across all clients.
*   **View Binding**: Safe, efficient access to UI components.

---

## 🛠 Tech Stack

| Category | Technology |
| :--- | :--- |
| **Language** | Java (JDK 17) |
| **Platform** | Android SDK (Min API 24, Target API 36) |
| **Backend** | Firebase (Auth, Firestore, Messaging, Storage) |
| **Architecture** | MVVM, Jetpack Navigation, LiveData, ViewModels |
| **UI/UX** | Lottie animations (`6.5.0`), Glide (`4.16.0`), CircleImageView |
| **Networking** | OkHttp3 |

---

## 📁 Project Structure

```text
com.example.clashive
├── ui/              
│   ├── home/           # Main dashboard & Activity
│   ├── auth/           # Login & Register flows
│   ├── tournament/     # List, Details, & Creation logic
│   ├── leaderboard/    # Global ranking system
│   ├── profile/        # Player stats & AI bio
│   └── notifications/  # System alerts & signals
├── viewmodels/         # UI State & logic (LiveData)
├── repositories/       # Single source of truth for Firestore data
├── models/             # Data structures (User, Notification, etc.)
├── firebase/           # Backend singleton access
├── ai/                 # OpenRouter AI integration
└── utils/              # UI helpers & formatting logic
```

---

## 🏗 Installation & Setup

### Prerequisites
*   **Android Studio Ladybug** or newer.
*   **Java Development Kit (JDK) 17**.
*   A **Firebase Project**.

### Quick Start

1.  **Clone the Repository**
    ```bash
    git clone https://github.com/Hasnat-Ali-Awan/Clashive_JavaProject.git
    ```

2.  **Firebase Integration**
    *   Create a project in the [Firebase Console](https://console.firebase.google.com/).
    *   Register the app package: `com.example.clashive`.
    *   Place your `google-services.json` in the `app/` folder.
    *   Enable **Email Auth**, **Firestore** (Standard Mode), and **Cloud Storage**.

3.  **Sync & Build**
    *   Open the project in Android Studio.
    *   Allow Gradle to sync and download dependencies.
    *   **Run** 🚀

---

## 🤝 Community & Support
We are building the future of mobile esports management. If you encounter bugs or want to suggest the next "Elite Protocol" feature:

1.  **Fork** the repo.
2.  Create your **Strategic Branch** (`git checkout -b feature/AmazingUpgrade`).
3.  **Deploy** your changes (`git commit -m 'Implement AmazingUpgrade'`).
4.  **Signal** your update via a **Pull Request**.

---

<div align="center">
    <i>Developed with ❤️ by the Clashive Protocol Team.</i>
</div>
