# Armax-AR-FPS — Project State

**Game:** Armax — Offline AR FPS LAN Multiplayer Game  
**Creator:** promyth 74  
**Package:** `com.promyth74.armax`  
**Current Phase:** Phase 1 — Foundation, Modular Architecture, Assets & CI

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
├── core-theme/                    # Tactical dark Material 3 color palette & monospace HUD typography
│   └── com.promyth74.armax.core.theme.*
├── core-ui/                       # Edge-to-edge ArmaxScaffold, CrosshairOverlay, PermissionGateCard
│   └── com.promyth74.armax.core.ui.*
├── app/                           # Main Android application (com.promyth74.armax)
│   ├── src/main/
│   │   ├── AndroidManifest.xml    # CAMERA, VIBRATE, LAN-only network, optional GPS & ARCore
│   │   ├── assets/models/
│   │   │   ├── .gitkeep           # CI auto-downloads pose_landmarker_lite.task here (gitignored)
│   │   │   └── basic/             # Workflow B CC0 starter GLB models (~1.4 MB total) + MANIFEST.md
│   │   ├── java/com/promyth74/armax/
│   │   │   ├── ArmaxApplication.kt
│   │   │   ├── MainActivity.kt
│   │   │   ├── ar/RuntimeCapabilities.kt     # Defensive optional ARCore + GPS runtime probes
│   │   │   ├── assets/ModelCatalog.kt        # GLB magic-byte verifier + safe fallback resolver
│   │   │   ├── assets/ProceduralFallback25D.kt # Non-crash layered 2.5D definitions (guns, drone, zombie)
│   │   │   └── ui/
│   │   │       ├── ArmaxHomeScreen.kt        # Phase 1 viewfinder + runtime status + model strip
│   │   │       └── Fallback25DRenderer.kt    # Compose Canvas 2.5D fallback renderer
│   │   └── res/                   # Adaptive launcher icon, dark theme, strings
│   └── src/test/java/com/promyth74/armax/assets/ModelCatalogTest.kt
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

- **AndroidX & Compose:** `core-ktx:1.15.0`, `lifecycle-runtime-*:2.8.7`, `activity-compose:1.9.3`, `compose-bom:2024.12.01`, Material 3, Material Icons Extended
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

---

## 6. Completed Phases

- [x] **Phase 1 — Foundation & CI**
  - Multi-module Android Gradle KTS project (`:app`, `:core-camera`, `:core-theme`, `:core-ui`) modeled after `android/camera-samples`.
  - Compatibility locked to `minSdk = 30`, `targetSdk = 35`, `compileSdk = 35`, Kotlin `2.0.21`, AGP `8.7.3`, JDK `17` bytecode.
  - Strictly optional ARCore and GPS runtime probing (`RuntimeCapabilityProbe`).
  - Workflow B CC0 `.glb` starter models fetched and glTF-header-verified (`scripts/fetch-assets.sh`).
  - Procedural 2.5D fallback silhouettes (`ProceduralFallbacks` + `Fallback25DRenderer`) preventing missing-asset crashes.
  - GitHub Actions workflow `.github/workflows/android-apk.yml` downloading `pose_landmarker_lite.task`, verifying GLBs, building debug APK, and uploading `Armax-debug.apk`.
  - Unit tests (`ModelCatalogTest`) covering fallback definitions and GLB magic-byte validation.

## 7. Planned Next Phases

- [ ] **Phase 2:** 3D/2.5D AR rendering engine (Filament/Sceneview optional 3D GLB + 2.5D billboard fallback for non-ARCore phones).
- [ ] **Phase 3:** Offline MediaPipe `PoseLandmarker` hit-zone detection pipeline (head/torso/limb hitboxes).
- [ ] **Phase 4:** Offline LAN UDP/mDNS discovery & low-latency state sync multiplayer.
- [ ] **Phase 5:** Weapons, recoil/haptics, HUD combat loop, audio SFX, and bot/zombie/drone wave modes.
