# PocketVault

An Android application for real-time, on-device **Pokémon Trading Card Game (TCG)** card recognition, live market pricing lookup, and local collection tracking.

> *Projekt na aplikacje uczenia maszynowego w systemach interakcji człowiek-maszyna (ProjektAppML)*

---

## Features

- **On-Device Card Scanner (LiteRT + CameraX)**
  - Custom `2.5 : 3.5` Pokédex-styled camera viewfinder with tap-to-focus, flashlight toggle, and front/back camera switching.
  - Runs neural embedding inference completely on-device via **LiteRT** (automatic GPU delegate with CPU fallback).
  - Recognizes **5,242 Pokémon TCG cards** across **29 sets** (`base1`, `base2`, `swsh3`, `sv01`–`sv10.5`, `svp`, `me01`–`me06`, `30th`) using hybrid embedding + perceptual hash matching with `0° / 180°` orientation invariance.
  - Displays recognition confidence, top-5 candidate fallback selection, and inference diagnostics.
- **Card Details & Live Market Pricing (TCGdex)**
  - Fetches full card metadata, set logos/symbols, high-resolution artwork, and live pricing from the **TCGdex API**.
  - Supports both **Cardmarket (EUR)** and **TCGplayer (USD)** pricing breakdowns across card variants (Normal, Holo, Reverse Holo, 1st Edition, Unlimited).
  - Two-tier caching (in-memory + Room SQLite with 24-hour TTL and automatic cache pruning that protects collected cards).
- **Local Collection Vault**
  - Save scanned cards to an on-device **Room** database where each scan is tracked as an independent entry with timestamp and 6-tier condition grading (`MT`, `NM`, `LP`, `MP`, `HP`, `DMG`).
  - Live per-card price chips and a top-bar **total collection value** chip driven by your preferred pricing provider.
  - Full search (name, set, card number, ID), **7 sort options** (date added, name, price, condition), multi-select condition filter, and set filter.
- **Customization & Localization**
  - **Light**, **Dark**, and **System** Material 3 themes with edge-to-edge rendering and custom adaptive/monochrome launcher icons.
  - Full **English** and **Polish** localization with in-app language switching.
  - Configurable default pricing provider (**Cardmarket** / **TCGplayer**), manual cache refresh, and collection wipe controls.

---

## On-Device Recognition Pipeline

| Component | Details |
| :--- | :--- |
| **Model** | `app/src/main/assets/card_embedder.tflite` (`best.pt:ce231e73d25f`) |
| **Input Tensor** | `1 × 224 × 224 × 3`, `float32`, RGB in `[0.0, 1.0]` (`NHWC`) |
| **Output Tensor** | `1 × 960`, L2-normalized `float32` embedding |
| **Reference Index** | 5,242 cards (`cards_meta.json`, IEEE-754 float16 `card_embeddings.f16`, 256-bit full & art-box `card_phash.bin`) |
| **Hybrid Scoring** | `hybrid = emb_sim + 0.5 * phash_sim` across multi-inset crops and `0° / 180°` rotations |

---

## Tech Stack

| Layer | Libraries / Tools |
| :--- | :--- |
| **Language & Build** | Kotlin `2.4.10`, Android Gradle Plugin `9.5.3`, KSP `2.3.15`, Gradle Version Catalog |
| **UI & Navigation** | Jetpack Compose (BOM `2026.02.01`), Material 3, Navigation 3 (`1.2.2`), Coil 3 (`3.3.0`) |
| **Dependency Injection** | Koin (`4.2.2`, `koin-bom`, `koin-android`, `koin-androidx-compose`) |
| **Camera & ML** | CameraX (`1.7.0` with `camera-compose`), LiteRT (`2.3.0`, CPU + GPU) |
| **Persistence** | Room (`2.8.5`, DB v2 with `MIGRATION_1_2`), Jetpack DataStore Preferences (`1.3.0`) |
| **Networking** | Ktor Client (`3.6.2` OkHttp + Content Negotiation), Kotlinx Serialization (`1.9.0`), TCGdex API |
| **SDK Targets** | `minSdk = 24` (Android 7.0), `compileSdk = 37`, `targetSdk = 37`, Java 11 bytecode |

---

## Project Structure

```text
app/src/main/
├── assets/
│   ├── card_embedder.tflite     # LiteRT embedding model
│   ├── card_embeddings.f16      # Precomputed float16 card embeddings (5,242 × 960)
│   ├── card_phash.bin           # Precomputed 256-bit full-card & art-box pHashes
│   ├── cards_meta.json          # Card metadata index
│   └── model_info.json          # Model & index specification
├── java/com/app/tcgscanner/
│   ├── MainActivity.kt          # Edge-to-edge host activity & theme/locale wiring
│   ├── TcgScannerApplication.kt # Application class initializing Koin DI
│   ├── core/
│   │   ├── db/                  # Room database, entities, DAOs & MIGRATION_1_2
│   │   ├── di/                  # Koin dependency injection modules
│   │   └── ml/                  # CardEmbedder, CardRecognizer, CardImageProcessor & reference script
│   ├── models/                  # Domain models (recognition, pricing, condition, filters, prefs)
│   ├── repositories/            # CardRepository, CollectionRepository, UserPreferencesRepository
│   ├── services/                # TcgDexFetch (TCGdex REST client & 24h cache)
│   ├── ui/
│   │   ├── TcgScannerApp.kt     # Root scaffold, floating nav bar & Nav3 entry graph
│   │   ├── components/          # Viewfinder, pricing cards, Pokédex chrome, AppLogo & custom icons
│   │   ├── navigation/          # NavigationState, Navigator, serializable NavKey routes
│   │   ├── theme/               # Pokémon TCG Material 3 color, shape & typography tokens
│   │   └── views/               # ScannerScreen, ScanResultScreen, CollectionScreen, CardDetailScreen, SettingsScreen & AboutScreen
│   ├── utils/                   # CameraCaptureUtils
│   └── viewmodels/              # CardScannerViewModel, CollectionViewModel, UserPreferencesViewModel, CardDetailViewModel
└── res/                         # Adaptive/monochrome launcher icons, EN & PL string resources
docs/
└── testing.md                   # Testing strategy (Koin, unit tests, Room & E2E tests)
```

---

## Getting Started

### Prerequisites
- **Android Studio** supporting AGP `9.5.3` and Android SDK `37`
- **JDK 17+** (Gradle toolchain configured via Foojay resolver)
- An Android device or emulator running **Android 7.0 (API 24) or higher** (physical device with a rear camera recommended for live scanning)

### Build & Run
1. Clone the repository:
   ```bash
   git clone <repository-url>
   cd ProjektAppML
   ```
2. Open the project in **Android Studio**, let Gradle sync, and run the `app` configuration — or build from the command line:
   ```bash
   # Linux / macOS
   ./gradlew :app:assembleDebug

   # Windows
   .\gradlew.bat :app:assembleDebug
   ```
3. Install the debug APK onto a connected device:
   ```bash
   ./gradlew :app:installDebug
   ```

### Permissions
- `android.permission.CAMERA` — required for live card scanning.
- `android.permission.INTERNET` — required to fetch card details, artwork, and live Cardmarket/TCGplayer prices from TCGdex (previously cached and collected cards remain viewable offline).

---

## Testing

Koin dependency injection (`core/di/AppModules.kt`) and injectable service/repository boundaries are already in place. The planned test suites (local JVM unit tests, in-memory Room database tests, and 1–2 focused E2E smoke tests) are documented in [docs/testing.md](docs/testing.md).

---

## Acknowledgments

- Card metadata, artwork, and market pricing powered by [TCGdex](https://tcgdex.dev/).
- Pokémon and Pokémon TCG are trademarks of Nintendo, Creatures Inc., and GAME FREAK Inc. This project is an unofficial educational application.
