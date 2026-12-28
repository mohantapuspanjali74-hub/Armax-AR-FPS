#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MODELS_DIR="${ROOT_DIR}/app/src/main/assets/models"
BASIC_DIR="${MODELS_DIR}/basic"
BASE_URL="https://raw.githubusercontent.com/Touhid-HZ/shooter-asset-library/main"
POSE_URL="https://storage.googleapis.com/mediapipe-models/pose_landmarker/pose_landmarker_lite/float16/latest/pose_landmarker_lite.task"

INCLUDE_POSE=true
if [[ "${1:-}" == "--basic-only" ]]; then
  INCLUDE_POSE=false
fi

mkdir -p "${MODELS_DIR}" "${BASIC_DIR}"

verify_glb() {
  local file="$1"
  if [[ ! -s "${file}" ]]; then
    return 1
  fi
  local magic
  magic="$(head -c 4 "${file}" | tr -d '\0')"
  [[ "${magic}" == "glTF" ]]
}

download_glb() {
  local target_name="$1"
  local remote_path="$2"
  local dest="${BASIC_DIR}/${target_name}"

  if verify_glb "${dest}"; then
    echo "OK   ${target_name} ($(stat -c%s "${dest}") bytes, valid glTF binary)"
    return 0
  fi

  echo "PULL ${target_name} <- ${remote_path}"
  curl -fsSL --retry 3 --retry-delay 2 "${BASE_URL}/${remote_path}" -o "${dest}.tmp"
  if verify_glb "${dest}.tmp"; then
    mv "${dest}.tmp" "${dest}"
    echo "OK   ${target_name} ($(stat -c%s "${dest}") bytes, valid glTF binary)"
  else
    rm -f "${dest}.tmp"
    echo "WARN Failed glTF verification for ${target_name}; procedural 2.5D fallback remains active" >&2
    return 1
  fi
}

# Workflow B CC0 Starter Models (Kenney & Quaternius via Touhid-HZ/shooter-asset-library)
FAILED=0
download_glb "pistol.glb"  "assets/weapons/q-guns50-pistol-1.glb"              || FAILED=1
download_glb "rifle.glb"   "assets/weapons/q-guns50-assaultrifle-1.glb"        || FAILED=1
download_glb "shotgun.glb" "assets/weapons/q-guns50-shotgun-1.glb"             || FAILED=1
download_glb "smg.glb"     "assets/weapons/q-guns50-submachinegun-1.glb"       || FAILED=1
download_glb "ump45.glb"   "assets/weapons/q-guns50-submachinegun-2.glb"       || FAILED=1
download_glb "sniper.glb"  "assets/weapons/q-guns50-sniperrifle-1.glb"         || FAILED=1
download_glb "rpg7.glb"    "assets/weapons/k-weapon-rocketlaunchermodern.glb"  || FAILED=1
download_glb "drone.glb"   "assets/sci-fi/q-scifi-ess-enemy-eyedrone.glb"      || FAILED=1
download_glb "zombie.glb"  "assets/buildings/k-graveyard-character-zombie.glb" || FAILED=1

if [[ "${INCLUDE_POSE}" == "true" ]]; then
  POSE_PATH="${MODELS_DIR}/pose_landmarker_lite.task"
  if [[ -s "${POSE_PATH}" ]]; then
    echo "OK   pose_landmarker_lite.task ($(stat -c%s "${POSE_PATH}") bytes, already present)"
  else
    echo "PULL pose_landmarker_lite.task (100% offline runtime model)"
    curl -fsSL --retry 3 --retry-delay 2 "${POSE_URL}" -o "${POSE_PATH}.tmp"
    mv "${POSE_PATH}.tmp" "${POSE_PATH}"
    echo "OK   pose_landmarker_lite.task ($(stat -c%s "${POSE_PATH}") bytes)"
  fi
fi

if [[ "${FAILED}" -ne 0 ]]; then
  echo "WARN One or more Workflow B GLB models could not be fetched; Armax will use procedural 2.5D fallbacks." >&2
  exit 1
fi
