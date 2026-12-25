<div align="center">
  <img src="public/app-icon.png" alt="GlassEdge App Icon" width="140" height="140" />

  <h1>GlassEdge <small>v2.1</small></h1>
  <p><strong>A fluid, offline-first liquid-glass Trading Journal with Confluence Lab analytics, Firebase Google Sign-In, cloud sync, and safe bidirectional Obsidian Vault integration.</strong></p>

  <p>
    <img src="https://img.shields.io/badge/Version-v2.1-8B5CF6?style=for-the-badge" alt="Version v2.1" />
    <img src="https://img.shields.io/badge/Android-API%2024%2B-10B981?style=for-the-badge&logo=android&logoColor=white" alt="Android API 24+" />
    <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin Jetpack Compose" />
    <img src="https://img.shields.io/badge/Storage-Room%20%7C%20Drive%20%7C%20Obsidian-22D3EE?style=for-the-badge" alt="Room Drive Obsidian" />
    <a href="https://www.instagram.com/imato_san/">
      <img src="https://img.shields.io/badge/MADE%20by-IMATO%20(%40imato__san)-E4405F?style=for-the-badge&logo=instagram&logoColor=white" alt="Made by IMATO" />
    </a>
  </p>

  <img src="public/readme-banner.jpg" alt="GlassEdge Liquid Glass Hero Banner" width="100%" />
</div>

---

## What is GlassEdge?

**GlassEdge** is a native Android personal trading journal built for futures and prop-firm traders who want institutional-grade analytics wrapped in a serene, continuously alive liquid-glass dark interface.

- **Offline-First & Standalone:** Fast local Room database + internal WebP chart cache (`filesDir/charts/`) — works 100% without internet or Obsidian.
- **Safe Bidirectional Obsidian Bridge:** Connects to `02 - Trading/` and `99 - System/Attachments/` via Storage Access Framework (`ACTION_OPEN_DOCUMENT_TREE`), preserving unknown YAML frontmatter keys, prose, and `[[YYYY-MM-DD]]` links untouched.
- **Google Drive Cloud Sync:** Uses `drive.file` scope inside a dedicated `GlassEdge/` folder with manifest hashes, background WorkManager sync, and zero hardcoded secrets.
- **Mandatory Zero-Data-Loss Safety Gates:** Never overwrites an empty vault, never wipes Room records on blank/missing files, excludes `*.sync-conflict-*.md` from metrics, and queues 3-way diffs for manual approval.
- **Native Confluence Lab & Risk Lab:** Off-main-thread analytics computing dual equity curves, drawdown, rolling edge, FundedNext prop consistency checks, MFE/MAE efficiency, ablation studies, and 1x–4x confluence combinations.
- **Single-Clock Liquid Glass UI:** One lifecycle-aware `LocalLiquidClock` drives continuous draw-phase aurora orbs, specular rim sweeps, liquid progress rings, and glowing chart glints across 4 selectable dark themes.

---

## Architecture (`v2.1`)

```
+-----------------------------------------------------------------------+
|                        GlassEdge v2.1 (Android)                       |
|      MainActivity + SplashScreen + Edge-to-Edge + LiquidClock         |
+-----------------------------------------------------------------------+
|  UI Screens (Jetpack Compose + Material 3)                            |
|  +-----------+  +-----------+  +------------+  +-------------------+  |
|  | Home      |  | Trades    |  | Analytics  |  | Playbook & Rules  |  |
|  | Command   |  | 14 Views  |  | Curves/Lab |  | Checklist/Reviews |  |
|  +-----------+  +-----------+  +------------+  +-------------------+  |
|  | Quick-Log Sheet  |  Trade Detail (Pinch-Zoom)  |  Sync Center      |  |
+-----------------------------------------------------------------------+
|  State Layer (MVVM + Unidirectional Data Flow)                        |
|  GlassEdgeViewModel  (StateFlow, Dispatchers.Default Analytics)       |
+-----------------------------------------------------------------------+
|  Core Engines & Repositories                                          |
|  +---------------------+  +--------------------+  +----------------+  |
|  | AnalyticsEngine     |  | ConfluenceLabEngine|  | TradeCalculator|  |
|  +---------------------+  +--------------------+  +----------------+  |
|  | GlassEdgeRepository -> SyncEngine (3-Way Merge + Approval Gates)   |  |
+-----------------------------------------------------------------------+
|  Storage & External Integrations                                      |
|  [Room DB + DataStore]   [Obsidian SAF Bridge]   [Google Drive API]   |
|  [filesDir/charts WebP]  [WorkManager Worker]    [GitHub Releases]    |
+-----------------------------------------------------------------------+
```

---

## Core Modules

### Domain & Analytics (`core/`)
| File | Description |
| --- | --- |
| `core/model/TradeModels.kt` | Immutable models for trades, settings, weekly reviews, strategy docs, approval gates, themes, and taxonomy defaults. |
| `core/model/AnalyticsModels.kt` | Snapshot models for CoreMetrics, curves, Risk Lab, Confluence Lab, ablation rows, synergy cells, and calendar weeks. |
| `core/math/TradeCalculator.kt` | Dynamic computation of result, realized R, weekday, NY killzone, hold buckets, alias normalization, and SHA-256 hashing. |
| `core/math/AnalyticsEngine.kt` | Equity/plan curves, drawdown, rolling edge, prop consistency monitor, simulated RR, BE audit, tilt matrix, hygiene audit, and heatmaps. |
| `core/math/ConfluenceLabEngine.kt` | 1x–4x combo miner, structured model triplets, golden stacks, trap combos, ablation study, stack size curve, and synergy matrix. |
| `core/math/DemoDataGenerator.kt` | Clearly-tagged 15-trade sample dataset and default Markdown docs loaded only if the user taps Try Demo. |

### Data, Sync & Updates (`data/`)
| File | Description |
| --- | --- |
| `data/local/GlassEdgeEntities.kt` | Room entities with Moshi JSON serialization for lists/maps and bidirectional domain mappers. |
| `data/local/GlassEdgeDao.kt` | Reactive `Flow<T>` DAOs for trades, settings, weekly reviews, strategy docs, and pending approval queue items. |
| `data/local/GlassEdgeDatabase.kt` | Singleton Room database (`glassedge.db`). |
| `data/local/PreferencesRepository.kt` | DataStore Preferences for theme, motion mode, glass sliders, SAF URI, Google account, and daily checklist state. |
| `data/local/ChartStorageManager.kt` | Compresses picked charts to `.webp` in `filesDir/charts/` and creates shareable ZIP backups via `FileProvider`. |
| `data/obsidian/ObsidianYamlCodec.kt` | Round-trip YAML frontmatter parser/serializer preserving unknown keys, prose, `[[links]]`, and sexagesimal times. |
| `data/obsidian/ObsidianVaultManager.kt` | SAF `DocumentFile` scanner/writer for `02 - Trading/` & `99 - System/Attachments/` with `.trash/` soft-delete. |
| `data/cloud/GoogleAuthManager.kt` | Jetpack Credential Manager Google Sign-In and `AuthorizationClient` for `drive.file` OAuth access token. |
| `data/cloud/GoogleDriveClient.kt` | OkHttp Google Drive API v3 client syncing `GlassEdge/` folders, JSON records, Markdown docs, and WebP charts. |
| `data/sync/SyncEngine.kt` | 3-way merge coordinator enforcing Empty Vault, Blank File, Missing File, and Edit Conflict approval gates. |
| `data/sync/SyncWorker.kt` | WorkManager periodic background sync with exponential backoff. |
| `data/updater/GitHubUpdateChecker.kt` | Checks `SudoIMATO/GlassEdge` GitHub Releases on launch and manually, opening release APK downloads cleanly in browser. |

### UI System & Screens (`ui/`)
| File | Description |
| --- | --- |
| `ui/theme/Color.kt`, `Type.kt`, `Theme.kt` | 4 crossfading dark glass palettes (`Obsidian AMOLED`, `Midnight Prism`, `Emerald Vault`, `Graphite Smoked`) + Space Grotesk / Inter / JetBrains Mono. |
| `ui/glass/LiquidClock.kt` | Single shared `LocalLiquidClock` frame loop auto-pausing in background and honoring `MotionMode` + system animation scale. |
| `ui/glass/LiquidShaders.kt` | AGSL `RuntimeShader` caustic shader (API 33+) and `RenderEffect` blur helper (API 31+) with clean fallbacks. |
| `ui/glass/LiquidGlassSurface.kt` | `AmbientLiquidBackground`, `HeroLiquidGlassCard`, `SmokedGlassRowCard`, and `FloatingGlassCapsule`. |
| `ui/components/GlassComponents.kt` | `GlassEdgeLogo`, `StatusPulseDot`, `GradeBadge`, `CategoryBadge`, `LiquidChip`, `LiquidProgressRing`, `RollingMetricText`, `AnimatedEmptyState`. |
| `ui/components/LiquidCharts.kt` | Native Compose `Canvas` sparkline, dual equity curve with touch crosshair, drawdown area, rolling edge, MFE/MAE bar, and heatmap. |
| `ui/components/UpdateDialog.kt` | Liquid-glass release dialog showing version diff, release notes, and browser download CTA. |
| `ui/screens/HomeScreen.kt` | Command Center with prop target liquid ring, charter card, best stack, sparkline, interactive month calendar, and recent trades. |
| `ui/screens/TradesScreen.kt` | All 14 Obsidian `Trades.base` views, live search, filters, grouping, and 16:9 Chart Gallery. |
| `ui/screens/TradeDetailScreen.kt` | Full trade breakdown, pinch-zoom chart viewer, taxonomy badges, MFE/MAE bar, inline Markdown editor, and safe trash delete. |
| `ui/screens/QuickLogSheet.kt` | Step-free entry modal with Points/Price SL toggle, 8 taxonomy chip sets (+ custom tags), and Photo Picker `.webp` chart slots. |
| `ui/screens/AnalyticsScreen.kt` | Segmented analytics hub covering Curves, Risk Lab, Breakdown, and Confluence Lab. |
| `ui/screens/PlaybookScreen.kt` | Daily pre-trade checklist, 9 non-negotiable rules, PO3+LRL setups, weekly reviews, and live prop config editor. |
| `ui/screens/SyncCenterScreen.kt` | Pending Approval Queue, Google Drive/Obsidian controls, theme & glass sliders, ZIP export, and GitHub update checker. |
| `ui/screens/OnboardingScreen.kt` | First-launch liquid-glass walkthrough (Obsidian Vault, Google Drive, Try Demo, or Start Fresh). |

---

## Navigation Controls (Floating Glass Capsule)

| Tab | Action | Destination |
| --- | --- | --- |
| **Home** | Tap icon | Command Center, prop target ring, calendar & recent trades |
| **Trades** | Tap icon | Journal with all 14 views, live search, filters & Chart Gallery |
| **+ (Center)** | Tap violet capsule button | Opens modal Quick-Log Sheet (< 20s entry) |
| **Analytics** | Tap icon | Curves, Risk Lab, Breakdown heatmaps & Confluence Lab |
| **Playbook** | Tap icon | Daily checklist, rules, setups, reviews & live settings |

---

## Privacy & Permissions

GlassEdge requests only minimal, transparent permissions:

| Permission / API | Why It Is Used |
| --- | --- |
| `android.permission.INTERNET` | Optional Google Drive sync (`drive.file` scope) and checking GitHub Releases for app updates. |
| `android.permission.ACCESS_NETWORK_STATE` | Schedules WorkManager sync only when online. |
| `android.permission.VIBRATE` | Subtle tactile haptic ticks on chips, checklist items, and navigation capsules. |
| **Storage Access Framework (`ACTION_OPEN_DOCUMENT_TREE`)** | Zero-permission scoped read/write access solely to the Obsidian folder you pick. Never reads unrelated folders. |
| **Android Photo Picker (`PickVisualMedia`)** | Zero-permission chart screenshot selection — no broad storage or media permissions required. |

> **Creator Program Compliance:** App updates check `https://api.github.com/repos/SudoIMATO/GlassEdge/releases/latest` and hand off APK downloads to your browser via zero-permission `Intent.ACTION_VIEW` (omitting `REQUEST_INSTALL_PACKAGES`).

---

## Quick Start & Build

### Prerequisites
- Android Studio (Ladybug+ / AGP 9.x)
- JDK 17
- Android SDK Platform 37 & Build-Tools 37.0.0

### Local Build
```bash
git clone https://github.com/SudoIMATO/GlassEdge.git
cd GlassEdge
./gradlew :app:assembleDebug --no-daemon --stacktrace
```
APK output: `app/build/outputs/apk/debug/app-debug.apk`

### Automated GitHub Actions Releases
- Workflow: `.github/workflows/build-apk.yml`
- Triggers on pushes to `main`, `v*` tags, and manual `workflow_dispatch`.
- Outputs renamed artifact: **`GlassEdge-v2.1.apk`** and attaches it to GitHub Releases on `v*` tags.
- **Persistent Signing Setup (Required Once):** Add a GitHub Actions secret named `DEBUG_KEYSTORE_BASE64` under **GitHub → Settings → Secrets and variables → Actions** matching your project's `debug.keystore.base64` so every APK update shares the same signature (avoiding `INSTALL_FAILED_UPDATE_INCOMPATIBLE`).

---

## Project Structure

```
GlassEdge/
├── .github/workflows/build-apk.yml
├── public/
│   ├── app-icon.png
│   └── readme-banner.jpg
├── gradle/
│   └── libs.versions.toml
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── res/
│       │   ├── drawable/         # adaptive icon layers & glassedge_logo.png
│       │   ├── font/             # Space Grotesk, Inter, JetBrains Mono
│       │   ├── mipmap-*/         # adaptive & round launcher icons
│       │   └── xml/              # file_paths.xml, backup rules
│       └── java/com/example/
│           ├── GlassEdgeApplication.kt
│           ├── AppContainer.kt
│           ├── MainActivity.kt
│           ├── core/{model,math}/
│           ├── data/{local,obsidian,cloud,sync,updater}/
│           └── ui/{theme,glass,components,screens}/
├── settings.gradle.kts
├── metadata.json
└── README.md
```

---

## Data & Sync Flow

```mermaid
sequenceDiagram
    actor Trader
    participant UI as Compose UI (LiquidGlass)
    participant VM as GlassEdgeViewModel
    participant DB as Room + WebP Cache
    participant Sync as SyncEngine (3-Way Gates)
    participant Obs as Obsidian Vault (SAF)
    participant Drive as Google Drive (drive.file)

    Trader->>UI: Log trade (+ Photo Picker chart)
    UI->>VM: saveTrade(trade, syncNow = true)
    VM->>DB: Upsert TradeEntity + compress .webp
    DB-->>UI: Reactive Flow update (recompute Analytics)
    VM->>Sync: syncAll()
    Sync->>Obs: Pull latest 02 - Trading/ first
    Obs-->>Sync: Detect conflicts / empty vault / blank files
    alt Conflict or Empty Vault Detected
        Sync->>DB: Queue ApprovalQueueItem (pause overwrite)
        DB-->>UI: Show Safety Gate badge in Sync Center
    else Clean Merge
        Sync->>Obs: Atomic YAML write + preserve unknown keys
        Sync->>Drive: Upload manifest.json, trades, charts
    end
```

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language & UI | Kotlin, Jetpack Compose, Material 3, Edge-to-Edge |
| Glass & Motion | Shared `LocalLiquidClock`, AGSL `RuntimeShader` (API 33+), `RenderEffect` (API 31+), Compose `Canvas` |
| Persistence | Room Database (KSP), DataStore Preferences, internal WebP cache |
| Sync & Cloud | Storage Access Framework (`DocumentFile`), Credential Manager, Google Drive API v3 (`OkHttp`), WorkManager |
| Media & JSON | Coil 2, Android Photo Picker, Moshi (KSP) |
| Typography | Space Grotesk, Inter, JetBrains Mono (bundled `.ttf` resources) |
| CI/CD | GitHub Actions, persistent `DEBUG_KEYSTORE_BASE64`, GitHub Releases |

---

<div align="center">
  <p><strong>MADE by IMATO (<a href="https://www.instagram.com/imato_san/">@imato_san</a>)</strong></p>
</div>
