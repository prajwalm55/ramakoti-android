# Ramakoti — Count Every Chant. Continue Every Journey.

Ramakoti is a beautiful, offline-first Android application that counts a devotee's
recitations of sacred names in real time using on-device speech recognition. It is
built with Jetpack Compose, Material 3, and a Clean Architecture MVVM stack.

## Highlights

- 🎤 Continuous real-time chant counting via Android `SpeechRecognizer`
- 🕉️ Multiple built-in chants (Sri Rama, Jai Sri Ram, Om Namah Shivaya, Om Namo
  Narayanaya, Hare Rama Hare Krishna)
- 📊 Persistent daily / total counts, session history, statistics charts, and goals
- 🔔 Daily reminder notifications via WorkManager
- 🎨 Premium spiritual Material 3 theme (Saffron / Gold) with light + dark modes
- 📴 Fully offline-first — Room is the single source of truth
- ♿ Accessible large fonts, high contrast, large touch targets

## Tech stack

| Layer          | Technology                                                    |
|----------------|---------------------------------------------------------------|
| Language       | Kotlin 2.0, Coroutines, Flow                                  |
| UI             | Jetpack Compose (BOM 2024.12), Material 3                     |
| Architecture   | Clean Architecture + MVVM + Repository Pattern                |
| DI             | Hilt (with `@HiltWorker` support)                             |
| Persistence    | Room 2.6 + DataStore Preferences                              |
| Navigation     | Navigation Compose                                            |
| Background     | WorkManager 2.10                                              |
| Charts         | Vico (Compose-native)                                         |
| Animations     | Lottie Compose                                                |
| Speech         | Android `SpeechRecognizer` (on-device where supported)        |
| Min / Target   | API 28 / API 35                                               |

## Module layout

```
app/
 ├── core/                    reminder scheduler, boot receiver, common utilities
 ├── data/
 │    ├── database/           Room entities, DAOs, database, converters
 │    ├── preferences/        DataStore-backed preferences
 │    ├── speech/             SpeechRecognizer manager + chant normalization
 │    └── repository/         Repository implementations
 ├── domain/
 │    ├── model/              Domain models
 │    ├── repository/         Repository interfaces
 │    └── usecase/            Use cases (single-responsibility)
 ├── ui/
 │    ├── theme/              Colors, Typography, Shapes, MaterialTheme
 │    ├── navigation/         Type-safe navigation graph
 │    ├── components/         Reusable Compose components
 │    ├── splash/, home/, history/, statistics/, goal/, settings/, about/
 └── di/                      Hilt modules
```

## Building

1. Open the project in Android Studio Ladybug (or newer).
2. Sync Gradle — dependency versions are managed in `gradle/libs.versions.toml`.
3. Run on a device with a microphone (recommended over emulator for speech).

The project uses Kotlin DSL Gradle scripts and a Version Catalog. Minimum SDK is
API 28 (Android 9), targeting the latest stable Android SDK.

## Privacy

- Speech processing stays on-device whenever the platform supports offline
  recognition.
- No audio is recorded, stored, or transmitted.
- The only runtime permission requested is `RECORD_AUDIO`; notifications require
  `POST_NOTIFICATIONS` on Android 13+.

## License

Copyright © 2026 Ramakoti. All rights reserved.
