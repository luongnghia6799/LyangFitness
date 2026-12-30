#!/usr/bin/env bash
set -euo pipefail

# Syncs all 684 3D exercise assets (~200-300 MB) from cihataykas/talktofit-3d-exercises
# into app/src/main/assets/data for 100% offline use in LyangFitness.

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
TARGET_DIR="$ROOT_DIR/app/src/main/assets/data"
TMP_DIR="$(mktemp -d)"

cleanup() {
  rm -rf "$TMP_DIR"
}
trap cleanup EXIT

echo ">>> Cloning data/ from cihataykas/talktofit-3d-exercises (sparse checkout)..."
git clone --depth=1 --filter=blob:none --sparse \
  https://github.com/cihataykas/talktofit-3d-exercises.git "$TMP_DIR/repo"
git -C "$TMP_DIR/repo" sparse-checkout set data

echo ">>> Copying data/ into $TARGET_DIR..."
rm -rf "$TARGET_DIR"
mkdir -p "$(dirname "$TARGET_DIR")"
mv "$TMP_DIR/repo/data" "$TARGET_DIR"

echo ">>> Done! $(ls -1 "$TARGET_DIR/clips" | wc -l | tr -d ' ') clip files synced to app/src/main/assets/data."
