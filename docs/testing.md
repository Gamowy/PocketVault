# Testing Guide

This project uses a **local-only automated testing setup** designed to run fast on any developer machine or CI runner without an Android emulator or physical device. Instrumented tests (`androidTest`) are intentionally skipped for now; every layer from pure domain logic to Room SQLite persistence and Jetpack Compose screens is verified locally through `:app:testDebugUnitTest`.

---

## Quick Commands

Run from the repository root (`./gradlew` on macOS/Linux, `.\gradlew.bat` on Windows):

| Goal | Command |
| :--- | :--- |
| Run all local tests | `./gradlew :app:testDebugUnitTest` |
| Run a single test class | `./gradlew :app:testDebugUnitTest --tests "com.app.tcgscanner.viewmodels.CollectionViewModelTest"` |
| Run a single test method | `./gradlew :app:testDebugUnitTest --tests "com.app.tcgscanner.services.TcgDexFetchTest.fetchCardById_returnsCachedValueWithoutNetworkCall"` |
| Run a whole package | `./gradlew :app:testDebugUnitTest --tests "com.app.tcgscanner.ui.views.*"` |
| Run tests + generate JaCoCo coverage report | `./gradlew :app:createDebugUnitTestCoverageReport` |

### Report Locations

- **JUnit HTML report**: `app/build/reports/tests/testDebugUnitTest/index.html`
- **JaCoCo HTML coverage report**: `app/build/reports/coverage/test/debug/index.html`
- **JaCoCo XML coverage report**: `app/build/reports/coverage/test/debug/report.xml`

---

## Continuous Integration (GitHub Actions)

The workflow in [`.github/workflows/unit-tests.yml`](../.github/workflows/unit-tests.yml) runs the full local unit and Robolectric test suite on `ubuntu-latest` with JDK 25 and Gradle caching:

- **Automatic trigger**: Runs on every pull request (`pull_request`).
- **Manual trigger**: Can be triggered on demand from the GitHub **Actions** tab (`workflow_dispatch`), with an optional `generate_coverage` toggle (enabled by default).
- **Artifacts**: Always uploads `unit-test-reports` (JUnit HTML + XML) and uploads `jacoco-coverage-report` when coverage generation is enabled.

---

## Testing Strategy & Layers

All tests live under `app/src/test/java/com/app/tcgscanner/` and fall into four tiers:

1. **Pure JVM Unit Tests** (fastest, no Android framework):
   - Domain models, price formatting/selection, Navigation 3 `Navigator` backstack & tab behavior, Ktor API client + cache logic (`MockEngine`), DataStore preferences (`PreferenceDataStoreFactory` with `TemporaryFolder`), and ViewModel state flows (`CollectionViewModel`, `ManualCardSearchViewModel`).
2. **Robolectric Runtime & Integration Tests**:
   - Real SQLite Room database tests (`Room.inMemoryDatabaseBuilder`) covering schema queries, SQL joins with `cached_cards`, `backfillImageUrls`, and cache pruning.
   - ML pipeline tests (`CardRecognizer`) exercising image preprocessing (`CardImageProcessor`), pHash generation, cosine similarity ranking, and margin thresholds against a deterministic fake embedding engine.
   - `AndroidViewModel` and `AppCompatDelegate` tests (`CardScannerViewModel`, `UserPreferencesViewModel`) plus Koin dependency graph wiring (`AppModulesTest`).
3. **Local Compose UI Behavior Tests (Robolectric + Compose Test Rule)**:
   - Renders real Compose screens (`CollectionScreen`, `ManualAddCardScreen`, `CardDetailScreen`, `ScanResultScreen`, `ScannerScreen`, `SettingsScreen`) using `androidx.compose.ui.test.junit4.v2.createAndroidComposeRule` and asserts visible UI state and user callbacks.
4. **Test Doubles — Fakes Over Mocks**:
   - No runtime mocking framework (MockK/Mockito) is used. Production boundaries (`CollectionCardDao`, `CachedCardDao`, `CardEmbeddingEngine`, `CardIndexLoader`, `CardCatalogLoader`, Ktor `HttpClient`) are interfaces or functional types backed by reusable in-memory fakes.

---

## Gradle & Coverage Configuration

Key configuration lives in `gradle/libs.versions.toml` and `app/build.gradle.kts`:

- **Plugins**: `jacoco` plugin is applied in `app/build.gradle.kts`, with `buildTypes.debug.enableUnitTestCoverage = true`.
- **Unit Test Options**:
  ```kotlin
  testOptions {
      unitTests {
          isIncludeAndroidResources = true
          isReturnDefaultValues = true
          all {
              it.extensions.configure(JacocoTaskExtension::class.java) {
                  isIncludeNoLocationClasses = true
                  excludes = listOf("jdk.internal.*")
              }
          }
      }
  }
  ```
  - `isIncludeAndroidResources = true` lets Robolectric resolve string resources, themes, and manifest entries for Compose UI tests.
  - `isIncludeNoLocationClasses = true` with `excludes = listOf("jdk.internal.*")` is required so JaCoCo captures coverage for classes loaded by Robolectric's instrumenting classloader (including Room DAOs, ML pipeline, and Compose screens).
- **Test Dependencies**:
  - `junit` (JUnit 4)
  - `kotlinx-coroutines-test`
  - `ktor-client-mock`
  - `robolectric`
  - `androidx-test-core-ktx`
  - `androidx-compose-ui-test-junit4` + `debugImplementation(androidx-compose-ui-test-manifest)`
  - `androidx-room-testing`
  - `koin-test-junit4`

---

## Test Suite Inventory

### Shared Test Harnesses & Fakes (`app/src/test/java/com/app/tcgscanner/testing/`)

| File | Purpose |
| :--- | :--- |
| `MainDispatcherRule.kt` | JUnit 4 `TestWatcher` replacing `Dispatchers.Main` with `UnconfinedTestDispatcher` for deterministic ViewModel coroutine execution. |
| `FakeCollectionCardDao.kt` | In-memory `CollectionCardDao` backed by `MutableStateFlow`, supporting inserts, condition updates, `backfillImageUrls`, deletions, and price joins. |
| `FakeCachedCardDao.kt` | In-memory `CachedCardDao` implementing `pruneToLimit` while preserving cards referenced by the collection. |
| `FakeCardEmbeddingEngine.kt` | Deterministic `CardEmbeddingEngine` stub returning fixed normalized vectors or throwing `LiteRtException` to test GPU-to-CPU fallback. |
| `TestFixtures.kt` | Reusable builders for `CardMeta`, `CardDetailInfo`, `CardPricing`, `CollectionCardEntity`, `CollectionCardWithPrice`, TCGdex DTOs, and `RecognitionResult`. |

### Test Classes (`app/src/test/java/com/app/tcgscanner/`)

| Layer | File | What It Verifies |
| :--- | :--- | :--- |
| **Models** | `models/CardPricingModelsTest.kt` | CardMarket/TCGplayer pricing formatting, currency fallback, condition enum parsing, and preferred price resolution. |
| **ML** | `core/ml/CardRecognizerTest.kt` | Top-K ranking, `RECOGNIZED` / `UNCERTAIN` / `NOT_RECOGNIZED` thresholds, pHash blending, and tie/margin behavior. |
| **Database** | `core/db/TcgScannerDatabaseTest.kt` | Real in-memory Room SQLite queries: `observeAll` price joins, `backfillImageUrls`, condition updates, and `pruneToLimit` protection of collection cards. |
| **DI** | `core/di/AppModulesTest.kt` | Koin module graph resolves all repositories, `TcgDexFetch`, and ViewModels (including assisted `CardDetailRoute` parameter). |
| **Networking** | `services/TcgDexFetchTest.kt` | Cache-first fetches, HTTP error handling, DTO-to-domain mapping, search query normalization, and `searchCardsAsync` fallback behavior via Ktor `MockEngine`. |
| **Preferences** | `repositories/UserPreferencesRepositoryTest.kt` | Default preferences, DataStore persistence for theme mode, app language, and pricing provider, and fallback on unknown stored values. |
| **Navigation** | `ui/navigation/NavigatorTest.kt` | Navigation 3 multi-backstack switching, re-selecting active top-level tabs (`reselectEvents`), `goBack`, and `returnToCollection()`. |
| **ViewModels** | `viewmodels/CollectionViewModelTest.kt` | Reactive collection stats, search/set/condition filtering, sorting, add/update/delete/clear mutations, and `backfillImageUrls`. |
| **ViewModels** | `viewmodels/ManualCardSearchViewModelTest.kt` | Local catalog search ranking, debounced online TCGdex fallback, query clearing, and empty/error states. |
| **ViewModels** | `viewmodels/CardScannerViewModelTest.kt` | Model warm-up, GPU-to-CPU `LiteRtException` fallback, image recognition state transitions, and reset/cleanup. |
| **ViewModels** | `viewmodels/UserPreferencesViewModelTest.kt` | Initial `StateFlow` emission and updates to theme mode, pricing provider, and app language. |
| **Compose UI** | `ui/views/CollectionScreenTest.kt` | Empty state + CTA, card list rendering, total count/value header, filter sheet interactions, and manual-add FAB callback. |
| **Compose UI** | `ui/views/ManualAddCardScreenTest.kt` | Idle prompt, search results list, row tap to open details, quick-add `+` button, and empty/error states. |
| **Compose UI** | `ui/views/CardDetailScreenTest.kt` | Card metadata/specs display, CardMarket vs. TCGplayer pricing display, condition picker, and add/remove collection actions. |
| **Compose UI** | `ui/views/ScanResultScreenTest.kt` | Recognized top match card, alternatives list, manual search header button, add-to-collection action, and retry scan action. |
| **Compose UI** | `ui/views/ScannerScreenTest.kt` | Upper-right info button opens and dismisses the scanner usage & ML info dialog. |
| **Compose UI** | `ui/views/SettingsScreenTest.kt` | Theme, language, and pricing provider selectors, collection stats/clear confirmation dialog, and about navigation. |

---

## Conventions for Writing New Tests

1. **Isolate Robolectric from `TcgScannerApplication`**:
   `TcgScannerApplication.onCreate()` starts real Koin modules (Room, CameraX, LiteRT). Always annotate Robolectric tests with:
   ```kotlin
   @RunWith(RobolectricTestRunner::class)
   @Config(application = Application::class, sdk = [35])
   ```
   For Compose UI tests, also specify a realistic phone viewport so buttons and lists are not clipped by Robolectric's default 320x470dp screen:
   ```kotlin
   @Config(
       application = Application::class,
       sdk = [35],
       qualifiers = "w411dp-h915dp-xxhdpi",
   )
   ```
2. **Use the v2 Compose Test Rule**:
   Import `androidx.compose.ui.test.junit4.v2.createAndroidComposeRule` (not the deprecated v1 import).
3. **Prefer Semantic Matchers**:
   Query UI nodes with `onNodeWithText`, `onNodeWithContentDescription`, and `hasClickAction` instead of adding production `testTag` modifiers unless disambiguation is genuinely needed. Use `performScrollTo()` / `performScrollToNode(...)` for elements inside `LazyColumn` or scrollable containers.
4. **Coroutines with Real Background Threads**:
   - Use `runTest` + `MainDispatcherRule` when all work stays on `TestDispatcher` / `Dispatchers.Main`.
   - Use `runBlocking` with `withTimeout(...)` when the class under test explicitly switches to real background threads (`Dispatchers.IO`, `Dispatchers.Default`, or `Executors.newSingleThreadExecutor`), because `runTest` advances virtual time immediately before background threads finish.
5. **Avoid Brittle Assertions**:
   Keep test input strings distinct from displayed result text (for example, search query `"Char"` when asserting a result row `"Charizard"`) so text matchers target a single node.
