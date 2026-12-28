# Armax-AR-FPS — Project State

**Game:** Armax — Offline AR FPS LAN Multiplayer Game  
**Creator:** promyth 74  
**Package:** `com.promyth74.armax`  
**Current Phase:** Phase 7 — Custom HUD Editor & Complete BGMI/Free Fire Settings UI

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
│   │   │   ├── ar/ (ArCameraEngine, ArCoreHelper, RuntimeCapabilities)
│   │   │   ├── arsenal/WeaponRegistry.kt     # 7 weapons + skins
│   │   │   ├── game/ (MatchEngine, SurvivalSystem)
│   │   │   ├── haptics/HapticsEngine.kt
│   │   │   ├── lan/
│   │   │   │   ├── LanNetworkManager.kt      # TCP (50741) + UDP (50742) 15Hz & subnet discovery
│   │   │   │   └── QrPairingManager.kt       # Offline ZXing BarcodeEncoder & ScanContract
│   │   │   ├── radar/
│   │   │   │   └── OfflineGpsRadar.kt        # FusedLocation (GNSS) + Haversine + relative bearing
│   │   │   ├── render/HybridRenderer.kt      # Translucent Filament 3D + instant 2.5D fallback
│   │   │   ├── vision/ (OfflinePoseHitDetector, TeamColorSampler)
│   │   │   ├── assets/ (ModelCatalog, ProceduralFallback25D)
│   │   │   ├── data/SettingsRepository.kt    # Jetpack DataStore Preferences persistence
│   │   │   ├── navigation/ArmaxNavHost.kt    # Type-safe Compose Navigation graph
│   │   │   └── ui/
│   │   │       ├── ArmaxHomeScreen.kt        # Full AR combat + survival + compass/UAV radar HUD
│   │   │       ├── Fallback25DRenderer.kt
│   │   │       ├── arena/ (CombatOverlayCanvas, GpsRadarHud, HitboxSkeletonOverlay, MatchSummaryScreen, SurvivalHudOverlay)
│   │   │       ├── armory/ArmoryScreen.kt
│   │   │       ├── lan/ (HostLanScreen, JoinLanScreen)
│   │   │       ├── splash/SplashLoadingScreen.kt
│   │   │       ├── lobby/ (LobbyScreen w/ Custom Rules, WeaponShowcaseStage, CreditsModal)
│   │   │       ├── settings/SettingsScreen.kt
│   │   │       ├── studio/CustomAssetsScreen.kt
│   │   │       └── common/TacticalModulePlaceholder.kt
│   │   └── res/
│   └── src/test/java/com/promyth74/armax/
│       ├── arsenal/WeaponRegistryTest.kt
│       ├── assets/ModelCatalogTest.kt
│       ├── data/SettingsValidationTest.kt
│       ├── game/ (MatchEngineTest, SurvivalSystemTest)
│       ├── lan/LanAndQrProtocolTest.kt
│       ├── radar/OfflineGpsRadarMathTest.kt
│       └── vision/ (HitDetectorMathTest, TeamColorSamplerTest)
├── PROJECT_STATE.md
└── README.md
```

---

## 3. Permissions Declared (`app/src/main/AndroidManifest.xml`)

- `CAMERA`, `VIBRATE`, offline LAN (`INTERNET`, `ACCESS_WIFI_STATE`, `CHANGE_WIFI_MULTICAST_STATE`), optional `ACCESS_FINE_LOCATION` & `ACCESS_COARSE_LOCATION`.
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

## 5. Workflow B Starter Assets (`app/src/main/assets/models/basic/`)

CC0 1.0 public-domain `.glb` models from [`Touhid-HZ/shooter-asset-library`](https://github.com/Touhid-HZ/shooter-asset-library) (Kenney & Quaternius). Workflow A custom overrides in `filesDir/custom_assets/models/<name>.glb` take automatic priority.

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

Offline ML & Custom Assets:
- `app/src/main/assets/models/pose_landmarker_lite.task` (auto-downloaded in CI, gitignored)
- `filesDir/custom_assets/loading_bg.png` (Custom Assets Studio wallpaper)
- `filesDir/custom_assets/weapon_skin.png` (Armory custom PNG skin texture)

---

## 6. Completed Phases

- [x] **Phase 1 — Foundation & CI** (`cb1af57`, CI `#52337675892`)
- [x] **Phase 2 — Esports Tactical UI, Splash, Lobby & DataStore Persistence** (`668225e`, `0ed4679`, CI `#52340159240`)
- [x] **Phase 3 — Vision, Markerless Hit Detection & Optional ARCore** (`ba841fd`, CI `#52341870816`)
- [x] **Phase 4 — Arsenal, Hybrid 3D/2.5D Rendering, Combat HUD VFX & Haptics** (`f02ec60`, CI `#52343125969`)
- [x] **Phase 5 — Game Modes & BGMI/Free Fire Survival Systems** (`29bfeb5`, CI `#52345101625`)
- [x] **Phase 6 — Offline LAN Networking & Optional GPS Direction Radar** (`54ffcf6`, CI `#52346579894`)
  - **`LanNetworkManager.kt`:** KryoNet-inspired pure Kotlin Coroutines **TCP (`50741`) + UDP (`50742`)** engine with zero cloud/internet dependencies: reliable lobby join/ready, team sync, mode & custom rules, weapon/skin IDs, shot/hit verification, survival events, safe zone sync, kill feed, **15Hz** player telemetry UDP loop, and local subnet broadcast discovery for **Nearby LAN Rooms**.
  - **`QrPairingManager.kt` + `HostLanScreen.kt` + `JoinLanScreen.kt`:** Offline ZXing `BarcodeEncoder` QR generation encoding `{ip, tcpPort, udpPort, roomName, mode, hostName}`, manual IP fallback, offline `ScanContract` QR scanner, and one-tap Nearby Room discovery.
  - **`OfflineGpsRadar.kt` + `GpsRadarHud.kt`:** Offline GNSS `FusedLocationProviderClient` + `TYPE_ROTATION_VECTOR` compass azimuth, exact **Haversine distance (m)** and **relative bearing (`-180°..+180°`)**, BGMI-style **Top HUD Compass Bar**, and **Corner UAV Sweep Radar** with shrinking BR Safe Zone circle. Cleanly degrades to Compass-Only / Indoor Virtual mode when GPS is off or unavailable.
  - Unit tests (`LanAndQrProtocolTest.kt`, `OfflineGpsRadarMathTest.kt`).
- [x] **Phase 7 — Custom HUD Editor & Complete BGMI/Free Fire Settings UI**
  - **`HudLayout.kt` + `HudAnchorModifier.kt` (`HudAnchorBox`):** `@Serializable` schema for all 13 customizable HUD elements (**Fire Left, Fire Right, Scope/ADS, Reload, Weapon Slots 1–3, Medkit Wheel, Revive/Recall, Top Compass, Corner UAV Radar, Kill Feed, HP/Armor Bar**) with bounds clamping (`[0.05..0.95]` pos, `50%–180%` scale, `20%–100%` opacity), 3 saveable presets (**2-FINGER, 3-FINGER CLAW, 4-FINGER CLAW**), and a shared `Layout`-based `HudAnchorBox` ensuring exact per-element hit-testing bounds.
  - **`CustomHudEditorScreen.kt`:** Fullscreen interactive editor over a tactical grid with drag-to-move, Scale/Opacity sliders, collapsible inspector card, 3 preset chips, Undo stack, Reset to Default, and DataStore Save. Dynamically applied live inside `ArmaxHomeScreen.kt`.
  - **`SettingsScreen.kt` (6 Tabs):**
    - **Graphics & Performance:** Low / Balanced / HD presets, 30 / 60 FPS cap, Camera 480p / 720p, Renderer (`Auto / 3D Filament GLB / 2.5D Fast Sprite`), **Thermal / Eco Guard**, and Operator Profile (callsign + team preference).
    - **Controls & Sensitivity:** Gyroscope (`OFF / SCOPE ON / ALWAYS ON`), Auto-Fire, Aim Assist + Radius slider, Camera / ADS / 4x / 8x / Gyro sensitivities, and **Open HUD Editor** launcher.
    - **AR & GPS:** ARCore (`AUTO / FORCE OFF`) with live hardware badge via `RuntimeCapabilityProbe`, GPS Radar (`ON / OFF / COMPASS ONLY`), Team HSV Friendly-Fire Tolerance slider, Debug AI Hitbox Skeleton toggle.
    - **Audio:** Master, SFX, BGM, and UI sliders + **Open Custom Audio Studio** link.
    - **Haptics:** Master toggle + `OFF / LIGHT / MEDIUM / HEAVY` chip selectors for Gunfire, Hit Confirm, Headshot, Damage Taken, and Explosions with live preview taps (`HapticsEngine.previewLevel`).
    - **About:** Armax emblem, version (`0.7.0-phase7`), **"Created by promyth 74"**, and open-source attributions.
  - **`ThermalEcoGuard.kt`:** Wired into `ArCameraEngine.kt` using `PowerManager.OnThermalStatusChangedListener` (API 29+) to auto-throttle MediaPipe pose inference (`15 / 8 / 4 FPS`) when heating up.
  - Unit tests (`HudLayoutTest.kt`, `ThermalEcoGuardTest.kt`, extended `SettingsValidationTest.kt`).

## 7. Planned Next Phases

- [ ] **Phase 8 (Optional Polish):** Procedural offline SFX audio engine, LAN in-match state binding polish, and release signing checklist.
