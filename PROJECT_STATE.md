# Armax-AR-FPS — Project State

**Game:** Armax — Offline AR FPS LAN Multiplayer Game  
**Creator:** promyth 74  
**Package:** `com.promyth74.armax`  
**Current Phase:** Phase 2 — Tactical Esports UI, Lobby, Splash, Custom Assets & DataStore Persistence

---

## 1. Compatibility & Toolchain Targets

| Property | Value | Notes |
|---|---|---|
| `minSdk` | `30` | Android 11 (supports non-ARCore devices such as OPPO F11) |
| `targetSdk` | `35` | Android 15 (iQOO Z10x and modern devices) |
| `compileSdk` | `35` | Android 15 SDK |
| Gradle | `8.10.2` | Wrapper checked in (`./gradlew`) |
| AGP | `8.7.3` | Meets AGP 8.7+ requirement |
| Kotlin | `2.0.21` | Kotlin 2.0.x with Compose compiler plugin |
| JDK Bytecode | `17` | CI uses Temurin JDK 17 |
| ARCore | **Optional** | `<meta-data android:name="com.google.ar.core" android:value="optional" />` |
| GPS / Location | **Optional** | Recommended when enabled; never required to launch or play |
| Offline Mode | **100% Offline** | LAN sockets only; `pose_landmarker_lite.task` bundled by CI |

---

## 2. Project Structure (modeled after `android/camera-samples`)

```text
Armax-AR-FPS/
├── .github/workflows/
│   └── android-apk.yml            # CI: fetch pose model + verify GLBs + assembleDebug + upload Armax-debug.apk
├── scripts/
│   └── fetch-assets.sh            # Shared asset fetcher/verifier (CC0 GLBs + pose_landmarker_lite.task)
├── gradle/
│   ├── libs.versions.toml         # Centralized Gradle version catalog
│   └── wrapper/                   # Gradle 8.10.2 wrapper
├── core-camera/                   # Reusable CameraX preview, tap-to-focus, rotation & permissions
│   └── com.promyth74.armax.core.camera.*
├── core-theme/                    # Esports obsidian (#0B0F17), amber (#FFB300), cyan (#00E5FF), crimson (#FF2A4B)
│   └── com.promyth74.armax.core.theme.*
├── core-ui/                       # Beveled cyber-tactical cards, buttons, pills, ArmaxEmblem, ArmaxScaffold, Crosshair
│   └── com.promyth74.armax.core.ui.*
├── app/                           # Main Android application (com.promyth74.armax)
│   ├── src/main/
│   │   ├── AndroidManifest.xml    # CAMERA, VIBRATE, LAN-only network, optional GPS & ARCore
│   │   ├── assets/models/
│   │   │   ├── .gitkeep           # CI auto-downloads pose_landmarker_lite.task here (gitignored)
│   │   │   └── basic/             # Workflow B CC0 starter GLB models (~1.4 MB total) + MANIFEST.md
│   │   ├── java/com/promyth74/armax/
│   │   │   ├── ArmaxApplication.kt
│   │   │   ├── MainActivity.kt               # Dark edge-to-edge host launching ArmaxNavHost
│   │   │   ├── ar/RuntimeCapabilities.kt     # Defensive optional ARCore + GPS runtime probes
│   │   │   ├── assets/ModelCatalog.kt        # GLB magic-byte verifier + safe fallback resolver
│   │   │   ├── assets/ProceduralFallback25D.kt # Non-crash layered 2.5D definitions (guns, drone, zombie)
│   │   │   ├── data/SettingsRepository.kt    # Jetpack DataStore Preferences persistence
│   │   │   ├── navigation/ArmaxNavHost.kt    # Type-safe Compose Navigation graph
│   │   │   └── ui/
│   │   │       ├── ArmaxHomeScreen.kt        # Solo Arena viewfinder + runtime status + back to lobby
│   │   │       ├── Fallback25DRenderer.kt    # Compose Canvas 2.5D fallback renderer
│   │   │       ├── splash/SplashLoadingScreen.kt # ARMAX emblem, custom loading_bg.png, tips, progress bar
│   │   │       ├── lobby/
│   │   │       │   ├── LobbyScreen.kt        # BGMI/Free Fire style tactical command lobby
│   │   │       │   ├── WeaponShowcaseStage.kt # Drag-to-rotate weapon pedestal + stats
│   │   │       │   └── CreditsModal.kt       # "Armax — Created & Directed by promyth 74"
│   │   │       ├── settings/SettingsScreen.kt # Full DataStore-backed settings editor
│   │   │       ├── studio/CustomAssetsScreen.kt # Photo Picker importer for custom loading_bg.png
│   │   │       └── common/TacticalModulePlaceholder.kt # Armory + Host/Join LAN + HUD Editor screens
│   │   └── res/                   # Adaptive launcher icon, dark theme, strings
│   └── src/test/java/com/promyth74/armax/
│       ├── assets/ModelCatalogTest.kt
│       └── data/SettingsValidationTest.kt
├── PROJECT_STATE.md
└── README.md
```

---

## 3. Permissions Declared (`app/src/main/AndroidManifest.xml`)

- `CAMERA` — Live AR / non-AR FPS camera viewfinder (runtime prompt).
- `VIBRATE` — Haptic feedback for weapon recoil & hits.
- `INTERNET` — Offline LAN sockets only (no cloud/backend dependency).
- `ACCESS_WIFI_STATE` — LAN interface inspection.
- `CHANGE_WIFI_MULTICAST_STATE` — UDP multicast / mDNS peer discovery on local Wi-Fi / hotspot.
- `ACCESS_FINE_LOCATION` & `ACCESS_COARSE_LOCATION` — Strictly **optional** at runtime; recommended when enabled for future compass/outdoor calibration.

Hardware features (`camera`, `camera.autofocus`, `camera.ar`, `location.gps`, `wifi`) are all marked `android:required="false"` so non-ARCore devices (e.g. OPPO F11) install without restriction.

---

## 4. Key Dependencies (`gradle/libs.versions.toml`)

- **AndroidX & Compose:** `core-ktx:1.15.0`, `lifecycle-runtime-*:2.8.7`, `activity-compose:1.9.3`, `compose-bom:2024.12.01`, Foundation, Material 3, Material Icons Extended
- **Navigation & Persistence:** `navigation-compose:2.8.5` (type-safe `@Serializable` routes), `datastore-preferences:1.1.1`
- **CameraX:** `camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view` (`1.4.1`)
- **Optional ARCore:** `com.google.ar:core:1.46.0` (never throws/blocks when unsupported)
- **Offline ML:** `com.google.mediapipe:tasks-vision:0.10.18` (pairs with `pose_landmarker_lite.task`)
- **Async & Serialization:** `kotlinx-coroutines-android:1.9.0`, `kotlinx-serialization-json:1.7.3`
- **Testing:** `junit:4.13.2`, `androidx.test.ext:junit:1.2.1`, `androidx.test.espresso:espresso-core:3.6.1`

---

## 5. Workflow B Starter Assets (`app/src/main/assets/models/basic/`)

CC0 1.0 public-domain `.glb` models sourced from [`Touhid-HZ/shooter-asset-library`](https://github.com/Touhid-HZ/shooter-asset-library) (Kenney & Quaternius). Every entry is paired with a guaranteed `ProceduralFallback25D` definition in case a file is missing or corrupt.

| File | Asset ID | Source | Size |
|---|---|---|---|
| `pistol.glb` | `pistol` | `assets/weapons/q-guns50-pistol-1.glb` | ~60 KB |
| `rifle.glb` | `rifle` | `assets/weapons/q-guns50-assaultrifle-1.glb` | ~68 KB |
| `shotgun.glb` | `shotgun` | `assets/weapons/q-guns50-shotgun-1.glb` | ~66 KB |
| `smg.glb` | `smg` | `assets/weapons/q-guns50-submachinegun-1.glb` | ~62 KB |
| `sniper.glb` | `sniper` | `assets/weapons/q-guns50-sniperrifle-1.glb` | ~78 KB |
| `drone.glb` | `drone` | `assets/sci-fi/q-scifi-ess-enemy-eyedrone.glb` | ~768 KB |
| `zombie.glb` | `zombie` | `assets/buildings/k-graveyard-character-zombie.glb` | ~240 KB |

Offline pose model (auto-downloaded in CI if missing, gitignored):
- `app/src/main/assets/models/pose_landmarker_lite.task`

Custom user asset storage:
- `filesDir/custom_assets/loading_bg.png` — Optional custom splash/loading wallpaper managed via **Custom Assets Studio**.

---

## 6. Completed Phases

- [x] **Phase 1 — Foundation & CI**
  - Multi-module Android Gradle KTS project (`:app`, `:core-camera`, `:core-theme`, `:core-ui`) modeled after `android/camera-samples`.
  - Compatibility locked to `minSdk = 30`, `targetSdk = 35`, `compileSdk = 35`, Kotlin `2.0.21`, AGP `8.7.3`, JDK `17` bytecode.
  - Strictly optional ARCore and GPS runtime probing (`RuntimeCapabilityProbe`).
  - Workflow B CC0 `.glb` starter models fetched and glTF-header-verified (`scripts/fetch-assets.sh`).
  - Procedural 2.5D fallback silhouettes (`ProceduralFallbacks` + `Fallback25DRenderer`) preventing missing-asset crashes.
  - GitHub Actions workflow `.github/workflows/android-apk.yml` downloading `pose_landmarker_lite.task`, verifying GLBs, building debug APK, and uploading `Armax-debug.apk`.
  - Verified green CI build (`#52337675892`).

- [x] **Phase 2 — Esports Tactical UI, Splash, Lobby & DataStore Persistence**
  - Upgraded `:core-theme` & `:core-ui` to obsidian slate (`#0B0F17`), tactical amber (`#FFB300`), neon cyan (`#00E5FF`), crimson (`#FF2A4B`) with beveled cyber-tactical cards, glow borders, corner ticks, action buttons, and custom `ArmaxEmblem`.
  - Type-safe Jetpack Navigation Compose graph (`ArmaxNavHost`) modeled after `android/camera-samples`.
  - **Splash & Custom Loading Screen** (`SplashLoadingScreen.kt`): `ARMAX` emblem, *"Made by promyth 74"*, animated segmented tactical bar, rotating combat tips, and automatic loading of `filesDir/custom_assets/loading_bg.png`.
  - **Custom Assets Studio** (`CustomAssetsScreen.kt`): Android Photo Picker workflow to upload, preview, and clear `filesDir/custom_assets/loading_bg.png`.
  - **BGMI/Free Fire Style Main Lobby** (`LobbyScreen.kt`): drag-to-rotate interactive weapon showcase stage (`WeaponShowcaseStage.kt`), 4 mode cards (FFA, Team Deathmatch Red/Blue, Battle Royale, Solo Drones & Zombies), Play Solo, Host LAN (QR), Join LAN (Scan QR), Armory & Skins, Custom Assets Studio, HUD Editor, Settings, and Credits modal (*"Armax — Created & Directed by promyth 74"*).
  - **Settings & Profile Persistence** (`SettingsRepository.kt` via DataStore Preferences) storing callsign, team preference, graphics preset, FPS cap, 3D/2.5D render mode, sensitivity, gyro, auto-fire, aim assist, ARCore toggle, GPS toggle, team color tolerance, audio volumes, per-event vibration levels, selected weapon, and selected game mode.
  - Unit tests (`SettingsValidationTest.kt`) covering sanitizer & clamping rules.

## 7. Planned Next Phases

- [ ] **Phase 3:** 3D/2.5D AR rendering engine (optional 3D GLB + 2.5D billboard fallback for non-ARCore phones) & offline MediaPipe `PoseLandmarker` hit-zone detection.
- [ ] **Phase 4:** Offline LAN multiplayer with Host QR code generation, Join QR scanning, UDP/mDNS discovery, and low-latency state sync.
- [ ] **Phase 5:** Full combat loop (weapons, recoil/haptics, audio SFX, HUD editor, zombie/drone waves, and Red/Blue team color detection).
