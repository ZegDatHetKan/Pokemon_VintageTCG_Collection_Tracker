# Pokemon Vintage Tracker

![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)
![Platform: Android](https://img.shields.io/badge/Platform-Android-green.svg)
![Min SDK: 26](https://img.shields.io/badge/Min%20SDK-26-blue.svg)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-purple.svg)

An Android app for tracking and managing vintage Pokemon card collections from the original WOTC era (Base Set through Neo series) and Japanese counterparts.

## Features

- **Collection Tracking** - Track owned cards across all vintage sets with edition, language, and condition details
- **Dashboard** - Overview of your collection with completion statistics and breakdowns by language
- **Set Browser** - Browse all available sets with logos and card counts
- **Set Analytics** - Detailed analytics per set showing completion rates and missing cards
- **Missing Cards** - View cards you still need to complete your sets
- **Card Details** - Full card information with variant tracking (1st Edition, Unlimited, etc.)
- **Card Preview** - Visual card previews with high-resolution images
- **Search** - Search across your entire collection
- **Tradables** - Track cards available for trade
- **Promo Support** - Full support for Western and Japanese promo cards
- **CSV Export** - Export your collection data
- **Nerd Mode** - Toggle between simple and detailed collection views

## 🧭 Roadmap / TODO

The project is actively developed. The following items are planned and tracked publicly
as a reminder for contributors and maintainers.

### High priority
- [ ] **Finalize Japanese Unnumbered Promos**
  - Review completeness of 1996–1999 unnumbered promos
  - Verify descriptions, variants, and image mapping

- [ ] **Include Variants & Errors section / Finalize Nerd Mode**
  - Add a dedicated section for card variants, print errors, and known anomalies
  - Expose advanced metadata through *Nerd Mode* (clearly marked as experimental)

- [ ] **Promotional Inserts**
  - Add promotional inserts (flyers, magazine inserts, special distributions)
  - Define clear separation between cards and non-card promotional material
  
  ---> when searching for cards, and user opens one and swaps to previous or next, it should show previous and next cards within the search. right now it points to the right card but then when swipe it swipes within the collection where the card is from.
  
  ---> maybe bugs in missing cards have to do a check
  
  --->some times when opening a card from the set, it opens instead the first card of the set (not able to reproduce when it happens)

### Medium priority
- [ ] Improve filtering and sorting in Trade / Collection views
- [ ] Polish UI for smoother experience
- [ ] check for better quality images OR use API to fetch highquality and use offline database as a fallback?




## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose (Material 3)
- **Architecture:** MVVM + Clean Architecture
- **Dependency Injection:** Hilt
- **Database:** Room
- **Image Loading:** Coil
- **Serialization:** Moshi
- **Async:** Kotlin Coroutines + Flow
- **Navigation:** Jetpack Navigation Compose
- **Paging:** Jetpack Paging 3

## Requirements

- Android Studio Hedgehog or later
- JDK 17
- Android SDK 34
- Min SDK 26 (Android 8.0)

## Build & Run

1. Clone the repository:
   ```
   git clone https://github.com/YOUR_USERNAME/pokemon-vintage-tracker.git
   ```

2. Open the project in Android Studio.

3. Sync Gradle and let dependencies download.

4. Run the app on an emulator or device (API 26+):
   ```
   ./gradlew :app:assembleDebug
   ```

Alternatively, build from the command line:
```
./gradlew :app:assembleDebug    # Debug APK
./gradlew :app:assembleRelease  # Release APK
```

## Project Structure

```
app/src/main/java/com/pokemonvintage/tracker/
├── data/                    # Data layer
│   ├── dao/                 # Room DAOs
│   ├── entity/              # Room entities
│   └── repository/          # Repository implementations
├── di/                      # Hilt dependency injection modules
├── domain/                  # Domain layer
│   ├── model/               # Domain models
│   └── rules/               # Business rule engines
├── ui/                      # UI layer
│   ├── components/          # Reusable Compose components
│   ├── navigation/          # Navigation graph
│   ├── screens/             # Feature screens
│   │   ├── carddetail/      # Card detail view
│   │   ├── cardpreview/     # Card image preview
│   │   ├── dashboard/       # Collection dashboard
│   │   ├── home/            # Home/set browser
│   │   ├── missing/         # Missing cards tracker
│   │   ├── promos/          # Promo card browser
│   │   ├── search/          # Collection search
│   │   ├── setanalytics/    # Set completion analytics
│   │   ├── setdetail/       # Set card list
│   │   ├── settings/        # App settings
│   │   └── tradables/       # Trade list
│   └── theme/               # Material 3 theme
└── util/                    # Utility classes
```

## Data

Card data is bundled as JSON seed files in `app/src/main/assets/seed/`. The app seeds its Room database on first launch. Card images are loaded from external URLs via Coil.

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) for guidelines on how to contribute to this project.
