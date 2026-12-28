# Armax-AR-FPS — Project State

**Game:** Armax — Offline AR FPS LAN Multiplayer Game  
**Creator:** promyth 74  
**Package:** `com.promyth74.armax`  
**Current Phase:** Phase 5 — Game Modes & BGMI/Free Fire Survival Systems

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
│   │   │   ├── arsenal/WeaponRegistry.kt     # 7 weapons (MP5, UMP45, Deagle, Shotgun, RPG-7, AWM, M416) + skins
│   │   │   ├── game/
│   │   │   │   ├── MatchEngine.kt            # FFA, TDM Red/Blue, Solo (360° Drones & Zombies), BR (5-phase zone)
│   │   │   │   └── SurvivalSystem.kt         # Healing Wheel, DBNO 30s, Revive 5s, Recall Beacon
│   │   │   ├── haptics/HapticsEngine.kt      # VibratorManager (API 31+) / Vibrator (API 30) waveforms
│   │   │   ├── render/HybridRenderer.kt      # Translucent Google Filament 3D + instant 2.5D fallback
│   │   │   ├── vision/ (OfflinePoseHitDetector, TeamColorSampler)
│   │   │   ├── assets/ (ModelCatalog, ProceduralFallback25D)
│   │   │   ├── data/SettingsRepository.kt    # Jetpack DataStore Preferences persistence
│   │   │   ├── navigation/ArmaxNavHost.kt    # Type-safe Compose Navigation graph
│   │   │   └── ui/
│   │   │       ├── ArmaxHomeScreen.kt        # Full live AR combat + game modes + survival HUD
│   │   │       ├── Fallback25DRenderer.kt
│   │   │       ├── arena/
│   │   │       │   ├── CombatOverlayCanvas.kt   # Crosshair, hit markers, muzzle flash, RPG, AWM scope, arrows
│   │   │       │   ├── HitboxSkeletonOverlay.kt # Optional "Show AI Hitbox Skeleton" debug overlay
│   │   │       │   ├── SurvivalHudOverlay.kt    # Blue-Zone VFX, heal cast ring, Healing Wheel, DBNO/Recall, loot
│   │   │       │   └── MatchSummaryScreen.kt    # Booyah/Victory summary with Kills, HS, Accuracy, Damage, Replay
│   │   │       ├── armory/ArmoryScreen.kt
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
- [x] **Phase 5 — Game Modes & BGMI/Free Fire Survival Systems**
  - **`MatchEngine.kt`:** All 4 core modes + Host custom rules (**Standard**, **Headshots Only**, **AWM Only**, **RPG Chaos**):
    - **FFA:** Kill/time limit, live sorted leaderboard, respawn countdown.
    - **TDM (Red vs Blue):** Team scoreboard, HSV torso friendly-fire blocker, squad spawn timer.
    - **Solo (Drones & Zombies):** Escalating 360° orientation-projected waves (3DoF Rotation Vector or 6DoF ARCore), strafing drones with telegraphed lasers, approaching zombies with smooth 2.5D/3D depth scaling, melee attacks, and off-screen directional edge arrows.
    - **Battle Royale:** 5-phase shrinking Safe Zone (GPS distance outdoors or timed virtual zone indoors), blue-zone distortion + tick damage, virtual loot/airdrop pickups (`AWM`, `RPG-7`, `Medkit`, `Bandage`, `Energy Drink`, `Ammo`, `Recall Beacon`), Alive counter, and **Booyah! #1** victory screen.
  - **`SurvivalSystem.kt` + `SurvivalHudOverlay.kt`:** Healing Wheel (**Medkit** 6s → 100%, **Bandage** 3s → +25 up to 75%, **Energy Drink** 3.5s → passive HP regen + 1.2x speed/reload boost) with circular cast ring around crosshair (auto-canceled on fire), **DBNO** 30s bleed-out (red pulse + SOS beacon), **5s Hold Revive**, and **Recall Beacon** respawn timer.
  - **`MatchSummaryScreen.kt`:** Kills, Headshots, Accuracy (%), Damage, mode standings, **Play Again**, and **Return to Lobby**.
  - Unit tests (`SurvivalSystemTest.kt`, `MatchEngineTest.kt`).

## 7. Planned Next Phases

- [ ] **Phase 6:** Offline LAN multiplayer (Host QR code generation, Join QR scanning, UDP/mDNS discovery, authoritative host match sync) & interactive HUD layout editor.
