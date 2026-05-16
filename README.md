# CryptoNews & Financial Planner

A premium, modern Android application built with Jetpack Compose that combines real-time cryptocurrency news, market data, and a personal financial planner.

## ✨ Features

- **Personalized Dashboard**: Real-time market overview and portfolio tracking.
- **Crypto News Feed**: Stay updated with the latest trends and articles from the crypto world.
- **Financial Goal Planner**: 
    - Create custom financial goals (e.g., Emergency Fund, BTC Accumulation).
    - Track progress with manual fund entry.
    - Prioritize goals (High, Medium, Low).
- **Portfolio Management**: Add and manage your crypto assets with real-time value calculation.
- **Research Hub**: Access research papers and technical articles for deep-dives, with offline saving capabilities.
- **Secure Authentication**: Private session management with user-specific data isolation.
- **Modern UI/UX**: 
    - Stunning "Dark Mode" aesthetics.
    - High-readability solid modals.
    - Smooth animations and responsive design.

## 🛠 Tech Stack

- **UI**: Jetpack Compose (Modern Declartive UI)
- **Language**: Kotlin
- **Architecture**: MVVM (Model-View-ViewModel) + Repository Pattern
- **Local Database**: Room DB (Offline support & user preferences)
- **Networking**: Retrofit + OkHttp (CoinCap API & News Integration)
- **Dependency Injection**: Manual Repository DI (Simplicity & Control)
- **Asynchronous**: Kotlin Coroutines & Flow

## 🚀 Getting Started

### Prerequisites
- Android Studio Ladybug or newer.
- JDK 17+.
- Android SDK 34+.

### Installation
1. Clone the repository.
2. Open the project in Android Studio.
3. Sync Project with Gradle Files.
4. Run the app on an Emulator or Physical Device (API Level 26+).

## 📁 Project Structure

```text
app/src/main/java/com/example/cryptonews/
├── data/
│   ├── local/      # Room Database, DAOs, Entities
│   ├── model/      # Data Classes & API Models
│   ├── remote/     # Retrofit API Interfaces
│   └── repository/ # Single source of truth for data
├── ui/
│   ├── navigation/ # Compose Navigation setup
│   ├── screens/    # Feature screens (Auth, Main, Tabs)
│   └── theme/      # Color palettes, Typography, Shapes
└── MainActivity.kt # Entry point
```

## 🔐 Security & Privacy
- User data is stored locally using Room Database.
- Passwords are saved locally for authentication (future integration: encrypted storage).
- Sessions are cleared completely upon logout for multi-user safety on the same device.

---
*Created with ❤️ for Crypto Enthusiasts.*
