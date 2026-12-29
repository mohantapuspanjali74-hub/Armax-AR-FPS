# Armax — Offline AR FPS (LAN Multiplayer)

**Made by promyth 74**

**Armax** (`com.promyth74.armax`) is a native Android (**Kotlin, Jetpack Compose, Gradle KTS**) offline augmented-reality first-person shooter with local hotspot/Wi-Fi LAN multiplayer, markerless MediaPipe hit detection, hybrid 3D/2.5D rendering, and a full built-in custom asset studio.

---

## Features

- **100% Offline Markerless Hit Detection:** Bundles MediaPipe `pose_landmarker_lite.task` locally with GPU→CPU fallback. Detects Head (`0..10`) and Torso (`11, 12, 23, 24`) polygons without printed markers or internet access.
- **4 Core Game Modes + Custom Host Rules:**
  - **Free-For-All (FFA):** Kill/time limits, live scoreboard, respawn loop.
  - **Team Deathmatch (TDM — Red vs Blue):** HSV torso color friendly-fire blocker with configurable tolerance slider.
  - **Battle Royale (BR):** 5-phase shrinking Safe Zone, blue-zone tick damage, airdrops, loot pickups, and Victory/Booyah screen.
  - **Solo Ops (Drones & Zombies):** 360° escalating waves using 3DoF Rotation Vector or optional 6DoF ARCore tracking.
  - **Survival Systems:** Healing Wheel (Medkit 6s, Bandage 3s, Energy Drink 3.5s), DBNO 30s bleed-out, 5s Hold Revive, and Recall Beacon.
- **Arsenal & Hybrid 3D/2.5D Rendering:** 7 weapons (**MP5, UMP45, Desert Eagle, Shotgun, RPG-7, AWM with 4x/8x scope, M416**) rendered via translucent Google Filament `.glb` or instant 2.5D fallback, plus dynamic hit markers, floating damage numbers, edge threat arrows, and per-event Android `VibrationEffect` haptics.
- **Offline LAN Multiplayer + QR Pairing:** Pure Kotlin Coroutines **TCP (`50741`) + UDP (`50742`)** transport with 15 Hz telemetry, subnet room discovery, and offline ZXing QR code host/join pairing.
- **Optional ARCore & Offline GNSS Radar:** Never blocks gameplay on non-ARCore phones or without GPS; displays Haversine distance/bearing compass bar and UAV sweep radar when enabled.
- **BGMI / Free Fire Style Customization:**
  - **Custom HUD Editor:** Drag, resize (`50%–180%`), and fade (`20%–100%`) all 13 controls across 3 saveable presets (**2-Finger, 3-Finger Claw, 4-Finger Claw**) with Undo & Reset.
  - **6-Tab Settings:** Graphics (incl. **Thermal / Eco Guard**), Controls & Scope Sensitivities, AR & GPS, Audio, Per-Event Haptics, and About.
  - **Custom Asset Studio:** Import custom `.glb` 3D models (e.g., Meshy AI), calibrate first-person transforms live, upload `.png/.jpg` skins & loading wallpapers, and override Lobby/Combat/Victory BGM & all 19 SFX cues.

---

## Supported Devices

| Requirement | Supported Range |
|---|---|
| **Minimum OS** | Android 11 (`minSdk = 30`, e.g., **OPPO F11**, non-ARCore) |
| **Target OS** | Android 15 (`targetSdk = 35` / `compileSdk = 35`, e.g., **iQOO Z10x**) |
| **ABIs** | Universal APK: `arm64-v8a` & `armeabi-v7a` |
| **ARCore** | **Strictly optional** (`3DoF Rotation Vector` fallback built in) |
| **GPS / Location** | **Strictly optional** (works offline via GNSS; indoor virtual/compass mode built in) |
| **Internet** | **Not required** — 100% offline gameplay and local hotspot/Wi-Fi LAN |

---

## How to Host & Join Offline LAN (Hotspot & QR)

1. **Create a Local Network:** Turn on the Host phone's **Portable Wi-Fi Hotspot** (mobile data can stay OFF) and connect all player phones to that hotspot—or connect everyone to the same local Wi-Fi router.
2. **Host a Room:** Open **Armax → Host LAN (QR)**, choose your game mode/rule, and tap **Start Hosting**. An offline QR code encoding the host IP, TCP (`50741`), and UDP (`50742`) ports appears alongside the manual IP fallback.
3. **Join a Room:** On other phones, open **Armax → Join LAN (Scan QR)** and scan the Host's QR code—or tap the auto-discovered room under **Nearby LAN Rooms** (or enter the Host IP manually).
4. **Deploy:** Once players ready up, the Host starts the match.

---

## How to Import Custom Assets (Meshy AI `.glb`, Skins, Audio & SFX)

Open **Armax → Custom Assets Studio** (files are copied persistently to `filesDir/custom_assets/` using Android Storage Access Framework):

- **3D Models (`.glb` — Workflow A):**
  - Export **Low Poly (3,000–8,000 triangles)** binary **`.glb`** files with embedded textures from **Meshy AI** (under 25 MB).
  - Tap **Upload .GLB** for any weapon (**MP5, UMP45, Desert Eagle, Shotgun, RPG-7, AWM, M416**), **Zombie**, **Eye Drone**, or **Supply Crate**.
  - Tap **Calibrate** to adjust **Scale**, **X/Y/Z Offset**, and **Yaw/Pitch/Roll** over a live preview so any custom model sits cleanly in first-person view.
  - Tap **Meshy** in the top bar anytime for the in-app export checklist.
- **2.5D Skins & Loading Screen (`.png` / `.jpg`):**
  - Upload a custom **Loading Screen Wallpaper** (shown automatically on launch) or per-weapon/enemy/crate 2.5D skin textures (max 12 MB).
- **Custom BGM (`.mp3` / `.wav` / `.ogg`):**
  - Upload looping tracks for **Lobby**, **Combat**, and **Victory / Defeat** (max 30 MB).
- **Custom Per-Event SFX (`.mp3` / `.wav` / `.ogg`):**
  - Override any of the **19 game events** (each weapon's fire SFX, reload, empty click, hit marker, headshot ding, kill confirm, medkit/heal, revive, RPG explosion, zombie growl, drone hum, zone warning, UI tap; max 6 MB). Test live inside Studio; uncustomized slots use built-in procedural WAV cues.
- Tap the **Reset** icon on any slot to revert instantly to Armax defaults.

---

## Building from Source

```bash
# 1. Fetch/verify Workflow B CC0 GLB starter models + offline pose_landmarker_lite.task
./scripts/fetch-assets.sh

# 2. Run JUnit unit tests (all 40 tests)
./gradlew testDebugUnitTest --no-daemon

# 3. Build debug APK
./gradlew assembleDebug --no-daemon

# 4. Build minified & signed universal release APK
./gradlew assembleRelease --no-daemon
```

> **Release Signing:** Provide `ARMAX_KEYSTORE_PATH`, `ARMAX_STORE_PASSWORD`, `ARMAX_KEY_ALIAS`, and `ARMAX_KEY_PASSWORD` as environment variables (or configure the matching `ARMAX_KEYSTORE_BASE64` GitHub Actions Secrets). If unset locally, `app/build.gradle.kts` falls back to debug signing for non-CI builds.

---

## Credits & Open-Source Attributions

- **Armax — Created, Designed & Directed by promyth 74**
- **Architecture:** `android/camera-samples` (CameraX Compose & backpressure patterns)
- **Starter 3D Models (CC0 1.0):** Kenney & Quaternius via [`Touhid-HZ/shooter-asset-library`](https://github.com/Touhid-HZ/shooter-asset-library)
- **Offline ML Vision:** MediaPipe Tasks Vision (`pose_landmarker_lite.task`)
- **3D Rendering:** Google Filament (`gltfio`)
- **Optional AR & Location:** Google ARCore SDK & Google Play Services Location (GNSS)
- **Offline QR Pairing:** ZXing Android Embedded
- **Project State:** See [`PROJECT_STATE.md`](PROJECT_STATE.md) for full architecture and phase history.
