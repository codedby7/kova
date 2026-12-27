<div align="center">
  <img src="https://via.placeholder.com/1200x400?text=Kova+Launcher" alt="Kova Launcher Banner" />
</div>

# Kova

Minimalist Android launcher home screen with a transparent looping top widget strip, undisturbed focus canvas, thumb gestures, and an outlined dock.

[![Android](https://img.shields.io/badge/Platform-Android-green?style=for-the-badge&logo=android)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-blue?style=for-the-badge&logo=kotlin)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-blueviolet?style=for-the-badge&logo=android)](https://developer.android.com/compose)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg?style=for-the-badge)](LICENSE)

---

## Description

Kova is a minimalist Android launcher designed for focus and simplicity. It replaces your default home screen with a clean, gesture-driven interface that puts your apps and widgets front and center without visual clutter.

## Key Features

- **Transparent looping top widget strip** — glanceable information at the top of your home screen
- **Undisturbed focus canvas** — distraction-free space for your most important apps
- **Thumb gestures** — intuitive one-handed navigation
- **Outlined dock** — clean app dock with visual separation
- **Weather widget** — current conditions powered by Open-Meteo
- **App auto-categorization** — automatic grouping of installed apps
- **Custom themes** — personalize colors and typography
- **Digital wellbeing** — app usage limits and focus controls
- **Home canvas widgets** — placeable widgets on your focus canvas
- **Accessibility gestures** — quick access to settings and system actions

## Screenshots

> Screenshots will be added here. Replace the placeholder images below with actual app screenshots.

<div align="center">
  <img src="https://via.placeholder.com/300x600?text=Home+Screen" width="300" alt="Home Screen" />
  <img src="https://via.placeholder.com/300x600?text=App+Drawer" width="300" alt="App Drawer" />
  <img src="https://via.placeholder.com/300x600?text=Settings" width="300" alt="Settings" />
</div>

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose
- **Database:** Room (local persistence)
- **Preferences:** DataStore
- **Networking:** Retrofit + OkHttp
- **JSON:** Moshi
- **Concurrency:** Kotlin Coroutines
- **Minimum SDK:** 24 (Android 7.0)
- **Target SDK:** 37

## Prerequisites

- Android Studio (latest stable)
- JDK 17 or higher
- Android SDK 37
- An Android emulator or physical device (API 24+)

## Getting Started

1. Clone the repository:

   ```bash
   git clone https://github.com/your-username/kova.git
   cd kova
   ```

2. Open the project in Android Studio:
   - Select **Open** and choose the `kova` directory
   - Allow Android Studio to sync Gradle and install dependencies

3. Run the app:
   - Select a device or emulator
   - Click **Run** (or press `Shift + F10`)

## Project Structure

```
app/src/main/java/com/example/
├── data/          # Data layer: repositories, preferences, database, weather API, gestures
├── ui/            # UI layer: screens, components, themes
└── system/        # System integration: launcher intents, accessibility, media, wellbeing
```

## Weather Integration

Weather data is provided by [Open-Meteo](https://open-meteo.com/), a free public weather API.

Endpoints used:
- `https://api.open-meteo.com/v1/forecast` — current weather by coordinates
- `https://geocoding-api.open-meteo.com/v1/search` — city name to coordinates lookup

## Contributing

Contributions are welcome! Please:

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/your-feature`)
3. Commit your changes (`git commit -m 'Add your feature'`)
4. Push to the branch (`git push origin feature/your-feature`)
5. Open a Pull Request

Please follow the existing Kotlin code style and keep commits focused.

## License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.

## Disclaimer

Kova is an independent open-source project and is not affiliated with Google LLC or Android. Open-Meteo is a third-party public service; review their terms of use before integrating in production.
