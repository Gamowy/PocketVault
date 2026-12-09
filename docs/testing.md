# PocketVault Testing Strategy

This document describes the testing architecture, dependency injection setup (**Koin**), planned test suites, remaining prerequisites, and Gradle commands for **TcgScanner**.

> **Scope:** Focused on fast **unit tests**, **short integration/database tests**, and **1–2 end-to-end (E2E) smoke tests**. Component/screen UI tests (Robolectric Compose UI tests, Espresso view tests) and Compose screenshot tests are intentionally out of scope.

---

## 1. Current Baseline

| Area | Current Status |
| :--- | :--- |
| **DI Framework** | **Koin `4.2.2`** (`koin-bom`, `koin-android`, `koin-androidx-compose`) implemented in `core/di/AppModules.kt` and initialized in `TcgScannerApplication`. All ViewModels, repositories, and services use constructor injection. |
| **Core Packages** | Organized into `core/db` (Room), `core/di` (Koin modules), and `core/ml` (`CardEmbedder` / `CardEmbeddingEngine`, `CardRecognizer`, `CardImageProcessor`). |
| **Unit Tests (`app/src/test`)** | `junit:4.13.2` configured in `app/build.gradle.kts`; test dependencies and test files not yet added. |
| **Instrumented Tests (`app/src/androidTest`)** | `androidx.test.ext:junit`, `espresso-core`, `ui-test-junit4`, and `ui-test-manifest` configured; no test files yet. |
| **Database** | Room `2.8.5` (`core/db/TcgScannerDatabase` v2 with `MIGRATION_1_2`, `exportSchema = false`). |
| **Preferences / Network / ML** | DataStore Preferences `1.3.0`, Ktor `3.6.2` (OkHttp), LiteRT `2.3.0`. |

---

## 2. Testing Stack

### Dependency Injection — Koin (`4.2.2`)
- **Installed (runtime)**: `io.insert-koin:koin-bom:4.2.2`, `koin-android`, `koin-androidx-compose`.
- **To add for tests**: `io.insert-koin:koin-test` & `io.insert-koin:koin-test-junit4` (`testImplementation` / `androidTestImplementation`) for `KoinTest`, `KoinTestRule`, and `module.verify()` graph verification.

### Unit & Short Integration Testing Libraries (To Add)
- **JUnit 4** (`junit:junit:4.13.2`, already installed) — test runner for both `test` and `androidTest`
- **Kotlin Coroutines Test** (`org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0`) — `runTest`, `StandardTestDispatcher`, `TestScope`, `MainDispatcherRule`
- **Ktor Mock Client** (`io.ktor:ktor-client-mock:3.6.2`) — deterministic offline HTTP tests for `TcgDexFetch`
- **Room Testing** (`androidx.room:room-testing:2.8.5` in `androidTestImplementation`) — `Room.inMemoryDatabaseBuilder` and `MigrationTestHelper`
- **Fakes over Mocks** — prefer small handwritten in-memory fakes (e.g., `FakeCollectionCardDao`, `FakeCachedCardDao`, `FakeCardEmbeddingEngine`) over mocking libraries. Only introduce `io.mockk:mockk` if a final third-party class genuinely cannot be faked.
- **JaCoCo** (Gradle `jacoco` plugin) — local unit test code coverage reports

### E2E Smoke Testing Libraries (`androidTest`)
- **Compose UI Test** (`androidx.compose.ui:ui-test-junit4`, already installed) — drives the real `MainActivity` for the 1–2 E2E journeys
- **UI Automator** (`androidx.test.uiautomator:uiautomator:2.4.1`, optional) — only needed if an E2E test interacts with system permission dialogs (e.g., runtime Camera permission)

---

## 3. Refactoring & Infrastructure Checklist

### Completed
- [x] **Koin modules (`core/di/AppModules.kt`) & `TcgScannerApplication`**:
  - `databaseModule`: `TcgScannerDatabase`, `CachedCardDao`, `CollectionCardDao`
  - `networkModule`: `Json`, Ktor `HttpClient`, `TcgDexFetch`
  - `preferencesModule`: `DataStore<Preferences>`, `UserPreferencesRepository`
  - `mlModule`: `CardIndexLoader`, `CardEmbedderFactory`
  - `repositoryModule`: `CollectionRepository`
  - `viewModelModule`: `UserPreferencesViewModel`, `CollectionViewModel`, `CardScannerViewModel`, `CardDetailViewModel`
- [x] **Core package layout**: `core/db`, `core/di`, `core/ml`.
- [x] **Injectable platform/IO boundaries**:
  - `UserPreferencesRepository` accepts `DataStore<Preferences>`.
  - `TcgDexFetch` accepts `CachedCardDao`, `Json`, `HttpClient`, and `clock: () -> Long`.
  - `CardEmbeddingEngine` & `CardEmbedderFactory` decouple `CardRecognizer` and `CardScannerViewModel` from LiteRT natives.
  - `CardIndexLoader` decouples `CardScannerViewModel` from asset loading.
  - `CollectionViewModel`, `UserPreferencesViewModel`, and `CardDetailViewModel` extend plain `ViewModel`.

### Remaining Before Writing Tests
- [ ] **Add test-only Gradle dependencies** (`koin-test`, `koin-test-junit4`, `kotlinx-coroutines-test`, `ktor-client-mock`, `room-testing`, and JaCoCo plugin).
- [ ] **Extract `CollectionQueryEngine`**: Move the pure search, sort, filter, and total-value aggregation logic out of `CollectionScreen.kt` into a standalone Kotlin helper for direct unit testing.
- [ ] **Enable Room schema export**: Set `exportSchema = true` on `TcgScannerDatabase` and configure KSP `room.schemaLocation` (`$projectDir/schemas`) so `MigrationTestHelper` can validate `MIGRATION_1_2` and future migrations.
- [ ] **Custom Koin test runner** (`app/src/androidTest`): Add a `KoinTestApplication` + custom `AndroidJUnitRunner` so E2E tests can swap production modules with in-memory Room/DataStore modules cleanly.
- [ ] **Shared test fakes & harnesses** (`app/src/test/java/com/app/tcgscanner/fakes/`):
  - `MainDispatcherRule` — swaps `Dispatchers.Main` with a `TestDispatcher` for ViewModel tests.
  - `FakeCollectionCardDao` & `FakeCachedCardDao` — in-memory `MutableStateFlow`-backed DAO implementations.
  - `FakeCardEmbeddingEngine` — returns deterministic synthetic embedding vectors.
  - `TestCardFixtures` — reusable `CardMeta`, `CollectionCardEntity`, `CachedCardEntity`, and `TcgDexCardDto` builders.

---

## 4. Planned Test Suites

### A. Local Unit Tests (`app/src/test`)
Fast JVM tests (no device/emulator required) covering all business logic, ViewModels, repositories, services, and DI configuration:

1. **Koin Graph Verification (`KoinModulesTest`)**:
   - Verifies `appModules` (`core/di/AppModules.kt`) with Koin's `verify(...)` API to catch missing bindings or constructor mismatches at unit-test time.

2. **Navigation Logic (`NavigatorTest`)**:
   - Switching between top-level tabs (`ScannerRoute`, `CollectionRoute`, `SettingsRoute`) preserves per-tab backstacks.
   - Pushing nested routes (`ScanResultRoute`, `CardDetailRoute`, `AboutRoute`) and popping with `goBack()`.
   - "Exit through home" behavior when `goBack()` is called at the root of a non-start tab.
   - Reselecting the active tab pops nested entries or emits on `reselectEvents`.
   - `returnToScanner()` switches to `ScannerRoute` and clears any nested scan routes.

3. **Collection Business Logic (`CollectionViewModelTest`, `CollectionQueryEngineTest`)**:
   - Search matching across card name, set name, set ID, `localId`, `#number`, and `cardId` (case-insensitive, trimmed).
   - All 7 sort modes (`DATE_ADDED_DESC`, `DATE_ADDED_ASC`, `NAME_ASC`, `NAME_DESC`, `PRICE_DESC`, `PRICE_ASC` with unpriced cards sorted last, `CONDITION_BEST`).
   - Multi-select `CardCondition` filter, set filter, combined filters, clearing stale set filters, and `clearAllFilters()`.
   - `addCardToCollection` metadata fallback priority (`CardDetailsState.Loaded` → `CardMeta` → `cardId` parsing).
   - `updateCardCondition`, `backfillImageUrls`, `removeCardFromCollection`, and `clearCollection` (including filter reset).
   - Total collection value calculation and currency selection for `PricingProvider.CARDMARKET` (EUR) vs `PricingProvider.TCGPLAYER` (USD).

4. **TCGdex Caching & DTO Mapping (`TcgDexFetchTest`)**:
   - In-memory cache hit skips Room and network.
   - Room cache hit within 24h TTL skips network and populates memory cache.
   - Expired cache entry (`clock` advanced past 24h) triggers network refresh and updates Room.
   - Concurrent calls for the same `cardId` coalesce into a single HTTP request.
   - HTTP 404 / 5xx / malformed response handling and stale cache fallback without crashing.
   - DTO mapping helpers (`resolveCardDetailInfo`, `resolveCardPricing` for Cardmarket & TCGplayer variants, `resolveImageUrl`).

5. **User Preferences (`UserPreferencesRepositoryTest`, `UserPreferencesViewModelTest`)**:
   - Default values (`ThemeMode.SYSTEM`, `AppLanguage.SYSTEM`, `PricingProvider.CARDMARKET`).
   - Persisting and emitting updates for theme, language, and default pricing provider.
   - Graceful fallback when stored enum values are unknown/corrupted or `IOException` occurs.

6. **ML Recognition & Image Math (`CardRecognizerTest`, `CardRepositoryTest`, `CardImageProcessorTest`)**:
   - IEEE-754 float16 (`halfToFloat`) decoding (normal, subnormal, zero, negative, special values).
   - 256-bit pHash Hamming distance & similarity calculation.
   - Hybrid score formula (`embSim + 0.5 * phashSim`), `computeConfidence` & margin math, status thresholds (`RECOGNIZED`, `UNCERTAIN`, `NOT_RECOGNIZED`), `confidenceToPercent`, and `topKIndices` ordering.
   - `CardImageProcessor.rotate180` geometry correctness.

---

### B. Short Integration & Database Tests (`app/src/androidTest`)
Focused SQLite tests running against the real Android SQLite engine using an in-memory Room database (fast, deterministic, no network):

1. **`TcgScannerDatabaseMigrationTest`**:
   - Verifies `MIGRATION_1_2` preserves existing `cached_cards` rows and creates `collection_cards` with all three indexes (`index_collection_cards_cardId`, `index_collection_cards_addedAtMs`, `index_collection_cards_setId`).

2. **`CollectionCardDaoTest` & `CachedCardDaoTest`**:
   - `CollectionCardDao.observeAll()` `LEFT JOIN` returns both priced and unpriced collection entries cleanly.
   - Inserting the same `cardId` twice creates two independent rows with distinct `id` and independent `updateCondition` updates.
   - `backfillImageUrls` only fills missing URLs and leaves existing values intact.
   - `clearAll()` wipes the collection table completely.
   - **Cache pruning invariant**: `CachedCardDao.pruneToLimit(maxEntries)` evicts oldest non-collected cached cards beyond the limit while **never** deleting cached entries referenced by `collection_cards`.

---

### C. End-to-End Smoke Tests (`app/src/androidTest`)
Only **1–2 concise E2E journeys** verifying the full app wiring (`MainActivity` + Koin + real in-memory Room/DataStore):

1. **Collection Lifecycle E2E (`CollectionLifecycleE2ETest`)**:
   - Launches `MainActivity` with a pre-seeded in-memory Room database (via Koin test module override) so no camera hardware is required.
   - Navigates to **Collection**, verifies total value and card count chips, opens a card's **Card Detail** screen, changes its condition, removes the card via the confirmation dialog, and verifies the empty collection state.

2. **Settings & Persistence E2E (`SettingsPersistenceE2ETest`)**:
   - Navigates to **Settings**, switches default pricing provider (`Cardmarket` ↔ `TCGplayer`) and theme mode, opens the **About** screen, navigates back, and verifies preferences persisted in DataStore and reflected on the Collection pricing chip.

---

## 5. Running Tests (Planned Gradle Commands)

Once implemented, tests will be executed with:

```bash
# Run all local JVM unit tests
./gradlew :app:testDebugUnitTest

# Run a single unit test class
./gradlew :app:testDebugUnitTest --tests "com.app.tcgscanner.ui.navigation.NavigatorTest"

# Generate JaCoCo local unit test coverage report
./gradlew :app:jacocoTestReport

# Run Room database & E2E instrumented tests on a connected device/emulator
./gradlew :app:connectedDebugAndroidTest

# Run only database instrumented tests
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.package=com.app.tcgscanner.core.db
```

On Windows PowerShell/CMD, replace `./gradlew` with `.\gradlew.bat`.

---

## 6. Next Implementation Steps

1. Add test-only dependencies (`koin-test`, `koin-test-junit4`, `kotlinx-coroutines-test`, `ktor-client-mock`, `room-testing`, JaCoCo) to `gradle/libs.versions.toml` and `app/build.gradle.kts`, extract `CollectionQueryEngine`, and enable Room schema export.
2. Implement `app/src/test` fakes & unit tests (including `KoinModulesTest`).
3. Implement `app/src/androidTest` Room DAO & `MIGRATION_1_2` tests.
4. Implement the 1–2 `app/src/androidTest` E2E smoke tests and verify coverage with JaCoCo.
