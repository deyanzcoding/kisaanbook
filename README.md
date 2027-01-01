# Kisaan Book

**Connecting Farmers, Growing Together**

Kisaan Book is a farmer-focused Android app and agricultural community for
Pakistan. It brings farmers, agricultural experts, students, and sellers
together to share experience, ask questions, follow mandi (market) prices,
and keep simple farm records — in English, Urdu, and Pashto.

> **Status:** under active development. Features and data models may change.

## Features

- **Community** — posts, questions, comments, likes, and saved posts
- **Marketplace** — agricultural listings for seeds, fertilizer, pesticides,
  machinery, and other farm supplies, plus mandi price updates
- **My Crops & crop calendar** — track crops and seasonal planting/harvest
  guidance
- **Khata (ledger)** — record farm income and expenses
- **Plant Doctor & agri guides** — crop-care guidance inside the app
- **Notifications & profile** — alerts, farmer profiles, and settings
- **Languages** — English, Urdu (اردو), and Pashto (پښتو), with RTL support
  for Urdu and Pashto

## Tech stack

- **Language:** Kotlin
- **UI:** Jetpack Compose with Material 3
- **Architecture:** MVVM, with `StateFlow` and Kotlin Coroutines
- **Backend:** Firebase Authentication (including Google Sign-In), Cloud
  Firestore, and Firebase Storage
- **Local data:** Room
- **Networking/images:** Retrofit, Moshi, OkHttp, and Coil
- **Minimum Android version:** API 24 (Android 7.0)

This is a native Android project. It is not a Flutter or Expo app.

## Getting started

### Prerequisites

- A recent version of Android Studio
- JDK 17
- An Android device or emulator running API 24 or newer

### Run locally

1. Clone the repository:

   ```bash
   git clone https://github.com/deyanzcoding/kisaanbook.git
   cd kisaanbook
   ```

2. Open the project in Android Studio and let Gradle sync.
3. For Firebase-backed features, add your own `google-services.json` to the
   `app/` directory, from a Firebase project with Authentication, Firestore,
   and Storage enabled. The Firestore and Storage rules used by the project
   are in `firestore.rules` and `storage.rules`.
4. If you use the Gemini-powered features, copy `.env.example` to `.env`
   and set your own `GEMINI_API_KEY`. Never commit a real key.
5. Build or run the debug app:

   ```bash
   ./gradlew assembleDebug
   ```

## Project structure

```text
kisaanbook/
├── app/src/main/java/com/example/
│   ├── ui/            # Compose screens, components, auth, and theme
│   ├── viewmodel/     # ViewModels and app state
│   ├── data/          # Firebase, repositories, models, and sample data
│   ├── localization/  # English, Urdu, and Pashto strings
│   ├── model/         # App data models
│   └── util/          # Small shared utilities
├── firestore.rules    # Cloud Firestore security rules
├── storage.rules      # Firebase Storage security rules
└── gradle/            # Version catalog and Gradle wrapper
```

## Contributing

Issues and pull requests are welcome. Please keep changes focused, describe
what you changed and why, and avoid committing secrets, keystores, or
personal Firebase configuration.

## License

No license has been added yet. Please contact the repository owner before
reusing this code outside the project.
