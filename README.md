# Armax-AR-FPS

**Armax** is a native Android (**Kotlin, Jetpack Compose, Gradle KTS**) offline AR FPS LAN multiplayer game created by **promyth 74**.

## Highlights
- **Wide Android compatibility:** `minSdk = 30` (Android 11, non-ARCore devices like OPPO F11) to `targetSdk = 35` / `compileSdk = 35` (Android 15, iQOO Z10x).
- **Strictly optional ARCore & GPS:** ARCore is marked `optional` in the manifest with automatic 2.5D camera fallback. GPS is optional (recommended when enabled).
- **100% offline LAN architecture:** Local Wi-Fi / hotspot multiplayer permissions only; MediaPipe `pose_landmarker_lite.task` is auto-downloaded during CI for offline inference.
- **Workflow B starter assets + crash-safe fallbacks:** Lightweight CC0 `.glb` starter models (guns, drone, zombie) from [`Touhid-HZ/shooter-asset-library`](https://github.com/Touhid-HZ/shooter-asset-library) paired with procedural 2.5D fallbacks.

## Quick Start

```bash
# 1. Fetch/verify Workflow B CC0 GLB models + offline pose_landmarker_lite.task
./scripts/fetch-assets.sh

# 2. Run unit tests
./gradlew testDebugUnitTest --no-daemon

# 3. Build debug APK
./gradlew assembleDebug --no-daemon
```

See [`PROJECT_STATE.md`](PROJECT_STATE.md) for architecture details and phase tracking.
