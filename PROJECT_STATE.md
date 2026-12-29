# Armax-AR-FPS — Project State

**Game:** Armax — Offline AR FPS LAN Multiplayer Game  
**Creator:** promyth 74  
**Package:** `com.promyth74.armax`  
**Version:** `1.0.0` (`versionCode = 1`, universal `arm64-v8a` + `armeabi-v7a`)  
**Current Phase:** `v1.0.0` Production Release Ready (All 8 Phases + Automated GitHub Release)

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
│   └── android-apk.yml            # CI: fetch assets + testDebugUnitTest + assembleDebug + upload Armax-debug.apk
├── scripts/
│   └── fetch-assets.sh            # Shared asset fetcher/verifier (CC0 GLBs + pose_landmarker_lite.task)
├── gradle/
│   ├── libs.versions.toml         # Centralized Gradle version catalog
│   └── wrapper/                   # Gradle 8.10.2 wrapper
├── core-camera/                   # Reusable CameraX preview, tap-to-focus, rotation & permissions
├── core-theme/                    # Esports obsidian (#0B0F17), amber (#FFB300), cyan (#00E5FF), crimson (#FF2A4B)
├── core-ui/                       # Beveled cyber-tactical cards, buttons, pills, ArmaxEmblem, ArmaxScaffold, Crosshair
├── app/                           # Main Android application (com.promyth74.armax)
│   ├── src/main/
│   │   ├── AndroidManifest.xml    # CAMERA, VIBRATE, LAN-only network, optional GPS & ARCore
│   │   ├── assets/models/
│   │   │   ├── .gitkeep           # CI auto-downloads pose_landmarker_lite.task here (gitignored)
│   │   │   └── basic/             # 9 Workflow B CC0 starter GLB models (~1.5 MB total) + MANIFEST.md
│   │   ├── java/com/promyth74/armax/
│   │   │   ├── ArmaxApplication.kt
│   │   │   ├── MainActivity.kt               # Dark edge-to-edge host launching ArmaxNavHost
│   │   │   ├── ar/ (ArCameraEngine, ArCoreHelper, RuntimeCapabilities, ThermalEcoGuard)
│   │   │   ├── arsenal/WeaponRegistry.kt     # 7 weapons + skins
│   │   │   ├── assets/ (CustomAssetRegistry, ModelCatalog, ProceduralFallback25D)
│   │   │   ├── audio/ (ArmaxAudioEngine, ProceduralSfxGenerator)
│   │   │   ├── game/ (MatchEngine, SurvivalSystem)
│   │   │   ├── haptics/HapticsEngine.kt
│   │   │   ├── hud/HudLayout.kt              # 13 elements, 3 claw presets, JSON serialization
│   │   │   ├── lan/
│   │   │   │   ├── LanNetworkManager.kt      # TCP (50741) + UDP (50742) 15Hz & subnet discovery
│   │   │   │   └── QrPairingManager.kt       # Offline ZXing BarcodeEncoder & ScanContract
│   │   │   ├── radar/
│   │   │   │   └── OfflineGpsRadar.kt        # FusedLocation (GNSS) + Haversine + relative bearing
│   │   │   ├── render/HybridRenderer.kt      # Translucent Filament 3D + ModelCalibrationPreview + 2.5D fallback + custom skins
│   │   │   ├── vision/ (OfflinePoseHitDetector, TeamColorSampler)
│   │   │   ├── data/SettingsRepository.kt    # Jetpack DataStore Preferences persistence
│   │   │   ├── navigation/ArmaxNavHost.kt    # Type-safe Compose Navigation graph + singleton audio routing
│   │   │   └── ui/
│   │   │       ├── ArmaxHomeScreen.kt        # Full AR combat + survival + dynamic HUD + audio/haptics
│   │   │       ├── Fallback25DRenderer.kt
│   │   │       ├── arena/ (CombatOverlayCanvas, GpsRadarHud, HitboxSkeletonOverlay, MatchSummaryScreen, SurvivalHudOverlay)
│   │   │       ├── armory/ArmoryScreen.kt
│   │   │       ├── hud/ (CustomHudEditorScreen, HudAnchorModifier)
│   │   │       ├── lan/ (HostLanScreen, JoinLanScreen)
│   │   │       ├── splash/SplashLoadingScreen.kt
│   │   │       ├── lobby/ (LobbyScreen w/ Custom Rules, WeaponShowcaseStage, CreditsModal)
│   │   │       ├── settings/SettingsScreen.kt # 6-tab BGMI/Free Fire Settings UI
│   │   │       ├── studio/ (CustomAssetStudioScreen, CustomAssetsScreen wrapper)
│   │   │       └── common/TacticalModulePlaceholder.kt
│   │   └── res/
│   └── src/test/java/com/promyth74/armax/
│       ├── ar/ThermalEcoGuardTest.kt
│       ├── arsenal/WeaponRegistryTest.kt
│       ├── assets/ (CustomAssetRegistryTest, ModelCatalogTest)
│       ├── audio/ProceduralSfxGeneratorTest.kt
│       ├── data/SettingsValidationTest.kt
│       ├── game/ (MatchEngineTest, SurvivalSystemTest)
│       ├── hud/HudLayoutTest.kt
│       ├── lan/LanAndQrProtocolTest.kt
│       ├── radar/OfflineGpsRadarMathTest.kt
│       └── vision/ (HitDetectorMathTest, TeamColorSamplerTest)
├── PROJECT_STATE.md
└── README.md
```

---

## 3. Permissions Declared (`app/src/main/AndroidManifest.xml`)

- `CAMERA` (required for AR viewfinder, runtime rationale gate), `VIBRATE`, offline LAN (`INTERNET`, `ACCESS_WIFI_STATE`, `CHANGE_WIFI_MULTICAST_STATE`), optional `ACCESS_FINE_LOCATION` & `ACCESS_COARSE_LOCATION` (explained clearly as optional offline GNSS radar).
- All hardware features (`camera`, `camera.autofocus`, `camera.ar`, `location.gps`, `wifi`) marked `android:required="false"`.

---

## 4. Key Dependencies (`gradle/libs.versions.toml`)

- **AndroidX & Compose:** `core-ktx:1.15.0`, `lifecycle-runtime-*:2.8.7`, `activity-compose:1.9.3`, `compose-bom:2024.12.01`, Foundation, Material 3, Material Icons Extended
- **Navigation & Persistence:** `navigation-compose:2.8.5`, `datastore-preferences:1.1.1`
- **CameraX:** `camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view` (`1.4.1`)
- **3D Rendering:** `com.google.android.filament:filament-android / gltfio-android / filament-utils-android:1.56.0` (with instant 2.5D fallback)
- **Optional ARCore:** `com.google.ar:core:1.46.0`
- **Offline ML:** `com.google.mediapipe:tasks-vision:0.10.18`
- **Offline QR & GNSS Radar:** `com.journeyapps:zxing-android-embedded:4.3.0`, `com.google.android.gms:play-services-location:21.3.0`
- **Async & Serialization:** `kotlinx-coroutines-android:1.9.0`, `kotlinx-serialization-json:1.7.3`
- **Testing:** `junit:4.13.2`, `androidx.test.ext:junit:1.2.1`, `androidx.test.espresso:espresso-core:3.6.1`

---

## 5. Assets Architecture (Workflow A Custom + Workflow B Starter)

### Workflow B Starter Assets (`app/src/main/assets/models/basic/`)
CC0 1.0 public-domain `.glb` models from [`Touhid-HZ/shooter-asset-library`](https://github.com/Touhid-HZ/shooter-asset-library) (Kenney & Quaternius).

| File | Weapon / Entity | Source | Size |
|---|---|---|---|
| `pistol.glb` | Desert Eagle | `assets/weapons/q-guns50-pistol-1.glb` | ~61 KB |
| `rifle.glb` | M416 | `assets/weapons/q-guns50-assaultrifle-1.glb` | ~68 KB |
| `shotgun.glb` | Shotgun | `assets/weapons/q-guns50-shotgun-1.glb` | ~67 KB |
| `smg.glb` | MP5 | `assets/weapons/q-guns50-submachinegun-1.glb` | ~62 KB |
| `ump45.glb` | UMP45 | `assets/weapons/q-guns50-submachinegun-2.glb` | ~70 KB |
| `sniper.glb` | AWM | `assets/weapons/q-guns50-sniperrifle-1.glb` | ~78 KB |
| `rpg7.glb` | RPG-7 | `assets/weapons/k-weapon-rocketlaunchermodern.glb` | ~71 KB |
| `drone.glb` | Eye Drone | `assets/sci-fi/q-scifi-ess-enemy-eyedrone.glb` | ~768 KB |
| `zombie.glb` | Zombie | `assets/buildings/k-graveyard-character-zombie.glb` | ~240 KB |

### Workflow A User Custom Storage (`filesDir/custom_assets/`)
- `models/<glbFileName>`: 10 custom `.glb` slots (7 guns + Zombie + Drone + Supply Crate), validated by `"glTF"` binary magic bytes (25 MB max).
- `model_transforms.json`: Per-model FPS calibration (`scale`, `offsetX/Y/Z`, `yawDeg/pitchDeg/rollDeg`).
- `skins/<id>.png`: Custom 2.5D gun, enemy, and supply crate PNG textures (auto-scaled, max 12 MB source).
- `loading_bg.png`: Custom Splash loading wallpaper.
- `bgm/<slot>.{mp3,wav,ogg}`: Lobby, Combat, and Victory/Defeat looping tracks (30 MB max).
- `sfx/<event>.{mp3,wav,ogg}`: 19 per-event SFX overrides (6 MB max) loaded immediately into `SoundPool`.
- `app/src/main/assets/models/pose_landmarker_lite.task`: Auto-downloaded by CI (gitignored).

---

## 6. Completed Phases (All 8 Phases Shipped)

- [x] **Phase 1 — Foundation & CI** (`cb1af57`, CI `#52337675892`)
- [x] **Phase 2 — Esports Tactical UI, Splash, Lobby & DataStore Persistence** (`668225e`, `0ed4679`, CI `#52340159240`)
- [x] **Phase 3 — Vision, Markerless Hit Detection & Optional ARCore** (`ba841fd`, CI `#52341870816`)
- [x] **Phase 4 — Arsenal, Hybrid 3D/2.5D Rendering, Combat HUD VFX & Haptics** (`f02ec60`, CI `#52343125969`)
- [x] **Phase 5 — Game Modes & BGMI/Free Fire Survival Systems** (`29bfeb5`, CI `#52345101625`)
- [x] **Phase 6 — Offline LAN Networking & Optional GPS Direction Radar** (`54ffcf6`, CI `#52346579894`)
- [x] **Phase 7 — Custom HUD Editor & Complete BGMI/Free Fire Settings UI** (`9c28cff`, `3ba5655`, CI `#52409010690`)
- [x] **Phase 8 (Final) — Custom Assets Upload Studio, Audio Engine & Final Polish**
  - **`CustomAssetRegistry.kt`:** SAF copy, file-size limits, `.glb` magic-header validation, audio extension sniffing, image scaling/PNG export, `ModelTransform` JSON persistence, and Reset-to-Default per slot across 10 models (including Supply Crate), 10 skins + loading screen, 3 BGM tracks, and 19 per-event SFX slots.
  - **`CustomAssetStudioScreen.kt`:** 4-tab studio using Android Storage Access Framework (`ActivityResultContracts.OpenDocument`), featuring **FPS Model Transform Calibrator** (Scale, X/Y/Z Offset, Yaw/Pitch/Roll + live 3D Filament / 2.5D fallback preview via `ModelCalibrationPreview`), **Meshy AI Export Guide** modal (3k–8k triangles, Low Poly, `.glb` format), thumbnail previews, and live audio preview/reset controls.
  - **`ArmaxAudioEngine.kt` + `ProceduralSfxGenerator.kt`:** Zero-latency `SoundPool` loading user custom SFX first with built-in PCM-16 WAV fallbacks for all 19 events, plus looping `MediaPlayer` BGM strictly honoring Settings volume sliders (`master`, `sfx`, `music`, `ui`). Wired into `ArmaxNavHost.kt` and `ArmaxHomeScreen.kt`.
  - **Hybrid Renderer Upgrades:** Live calibrated `ModelTransform` applied in `FilamentWeaponView`, plus custom 2.5D PNG skin clipping in `WeaponFallback25DView` & `EnemyLayer25D`.
  - **Final QA & Polish:** Verified required Camera vs optional offline GNSS GPS permission prompts (`strings.xml`), verified **Armax** and **promyth 74** credits across Splash, Lobby, Credits Modal, and Settings About tab, bumped to `1.0.0-phase8` (`versionCode = 8`), added unit tests (`CustomAssetRegistryTest.kt`, `ProceduralSfxGeneratorTest.kt`).
- [x] **CI & Gradle Stability Fix (Post-Phase 8):**
  - Added Google's official Maven Central mirror (`https://maven-central.storage-download.googleapis.com/maven2/`) before `mavenCentral()` in both `pluginManagement` and `dependencyResolutionManagement` inside `settings.gradle.kts` to avoid HTTP 429 rate limits (unblocking local Gradle builds in the VM).
  - Added `./gradlew testDebugUnitTest --no-daemon` to `.github/workflows/android-apk.yml` ahead of `assembleDebug` so all **40 JUnit unit tests** are verified in CI on every build.
  - Fixed a real Energy Drink boost drain timing bug in `SurvivalSystem.tick` caught by `SurvivalSystemTest.energyDrinkAddsBoostAndRegeneratesHp` (boost now drains only for time elapsed after cast completion).
- [x] **Production Release `v1.0.0` — Release Ready:**
  - Configured `versionCode = 1`, `versionName = "1.0.0"`, `ndk.abiFilters = ["arm64-v8a", "armeabi-v7a"]`, env-driven release signing (`ARMAX_KEYSTORE_PATH` etc., with local debug fallback), R8 minification & resource shrinking, and `noCompress += ["task", "glb", "gltf", "tflite"]` in `app/build.gradle.kts`.
  - Hardened `app/proguard-rules.pro` for MediaPipe/Protobuf, Filament, ARCore, `kotlinx.serialization`, ZXing, CameraX, `lan`/`network` packets, and `BuildConfig`.
  - Upgraded adaptive launcher icon (`ic_launcher` + `ic_launcher_round` + Android 13+ monochrome layer) to the dark obsidian/cyan/amber **ARMAX** hexagonal crosshair-chevron emblem.
  - Rewrote `README.md` with full feature overview, device matrix, offline LAN QR guide, Meshy AI `.glb`/audio import guide, build commands, and **promyth 74** credits.
  - Added `.github/workflows/release.yml` using Node 24 actions (`actions/checkout@v7`, `actions/setup-java@v6`, `gradle/actions/setup-gradle@v6`, `softprops/action-gh-release@v3`) with smart keystore setup (Secrets or ephemeral RSA-2048 fallback), SHA-256 checksums, and one-tap `workflow_dispatch` or `v*.*.*` tag publishing.
