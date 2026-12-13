<div align="center">

<img src="docs/assets/logo.svg" alt="PocketVault Logo" width="112" height="112" />

# PocketVault

**On-device Pokémon TCG card scanner, live market price lookup, and local collection vault for Android.**

[![Unit Tests](https://img.shields.io/github/actions/workflow/status/Gamowy/ProjektAppML/unit-tests.yml?branch=main&label=Unit%20Tests&logo=githubactions&logoColor=white&style=flat-square)](https://github.com/Gamowy/ProjektAppML/actions/workflows/unit-tests.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.10-7F52FF?logo=kotlin&logoColor=white&style=flat-square)
![Android](https://img.shields.io/badge/Android-API%2024%2B-3DDC84?logo=android&logoColor=white&style=flat-square)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white&style=flat-square)
![LiteRT](https://img.shields.io/badge/LiteRT-On--Device%20ML-FF6F00?logo=tensorflow&logoColor=white&style=flat-square)

</div>

---

## About

**PocketVault** lets you point your phone's camera at a Pokémon TCG card to identify it offline in milliseconds, inspect live market prices, and build a personal card collection — no account or cloud vision API required.

> *Educational Android ML project (ProjektAppML).*

## Features

- **On-Device Card Scanner** — Pokédex-styled CameraX viewfinder with tap-to-focus, flashlight, camera flip, scanner tips dialog, and top-5 candidate selection across **5,242 cards (29 sets)**.
- **Manual Card Search** — Search the bundled catalog or TCGdex online to preview card details or quick-add cards directly to your collection without scanning.
- **Live Market Pricing** — Pulls card metadata, high-res artwork, and variant pricing from **TCGdex** for both **Cardmarket (EUR)** and **TCGplayer (USD)**, backed by a 24-hour local Room cache.
- **Collection Vault** — Tracks each copy with 6 condition grades (`MT`–`DMG`), live total collection value, search, condition/set filtering, and 7 sort modes.
- **Personalization** — Light/Dark/System Material 3 themes, **English & Polish** localization, and configurable default pricing provider.

## How Card Recognition Works

Recognition runs **100% on-device** with automatic GPU acceleration and CPU fallback:

1. **Crop & Preprocess** — The captured frame is cropped to the card viewfinder across multiple slight insets and `0° / 180°` orientations, then resized to `224 × 224` RGB (`[0.0, 1.0]`).
2. **Neural Embedding (LiteRT)** — `card_embedder.tflite` produces an L2-normalized **960-dim** embedding vector.
3. **Hybrid Matching** — Cosine similarity against precomputed float16 embeddings (`card_embeddings.f16`) is combined with 256-bit full-card and art-box perceptual hashes (`card_phash.bin`) using `score = emb_sim + 0.5 × phash_sim` to rank the top matches.

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Language & Build** | Kotlin `2.4.10`, Android Gradle Plugin `9.5.3`, KSP, Gradle `9.6.0` |
| **UI & Navigation** | Jetpack Compose (Material 3), Navigation 3, Coil 3 |
| **ML & Camera** | LiteRT (GPU + CPU), CameraX (`camera-compose`) |
| **Data & Networking** | Room SQLite, DataStore Preferences, Ktor Client, Kotlinx Serialization, TCGdex API |
| **DI & Testing** | Koin, JUnit 4, Robolectric, Compose UI Test, Ktor MockEngine, JaCoCo |

## Getting Started

### Prerequisites
- **Android Studio** supporting AGP `9.5.3` and Android SDK `37`
- **JDK 25** (auto-provisioned by Gradle via Foojay toolchain if not installed locally)
- An Android device or emulator running **Android 7.0 (API 24)+** *(a physical device with a camera is recommended for scanning)*

### Run the App
```bash
git clone https://github.com/Gamowy/ProjektAppML.git
cd ProjektAppML

# Build debug APK (use .\gradlew.bat on Windows)
./gradlew :app:assembleDebug

# Install onto a connected device
./gradlew :app:installDebug
```
Or simply open the folder in **Android Studio**, wait for Gradle sync, and press **Run**.

## Testing

All automated tests (pure JVM unit tests, in-memory Room database tests, ML pipeline tests, Koin DI verification, and Robolectric Compose UI tests) run **locally without an emulator or device**:

```bash
# Run the full local test suite
./gradlew :app:testDebugUnitTest

# Run tests and generate the JaCoCo coverage report
./gradlew :app:createDebugUnitTestCoverageReport
```

Tests also run automatically on every pull request via GitHub Actions ([`.github/workflows/unit-tests.yml`](.github/workflows/unit-tests.yml)).  
For test architecture, fakes, coverage reports, and authoring conventions, see the **[Testing Guide](docs/testing.md)**.

---

<div align="center">
<sub>Card data & pricing powered by <a href="https://tcgdex.dev/">TCGdex</a>. Pokémon and Pokémon TCG are trademarks of Nintendo, Creatures Inc., and GAME FREAK Inc.</sub>
</div>
