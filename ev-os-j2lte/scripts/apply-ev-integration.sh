#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
PROJECT="$ROOT/ev-os-j2lte"
DEVICE_MK="$ROOT/device/samsung/j2lte/device.mk"
MANIFEST_DIR="$ROOT/.repo/local_manifests"
MANIFEST="$MANIFEST_DIR/j2lte.xml"

if [[ ! -f "$DEVICE_MK" ]]; then
  echo "Missing device tree: $DEVICE_MK" >&2
  echo "Sync the pinned j2lte manifest before applying E.V. integration." >&2
  exit 1
fi

mkdir -p "$MANIFEST_DIR"
cp "$PROJECT/local_manifests/j2lte.xml" "$MANIFEST"

mkdir -p "$ROOT/vendor/ev/apps/EVModeManager/src/org/ev/os/manager"
mkdir -p "$ROOT/vendor/ev/product"
cp "$PROJECT/vendor/ev/apps/EVModeManager/Android.bp" "$ROOT/vendor/ev/apps/EVModeManager/"
cp "$PROJECT/vendor/ev/apps/EVModeManager/AndroidManifest.xml" "$ROOT/vendor/ev/apps/EVModeManager/"
cp "$PROJECT/vendor/ev/apps/EVModeManager/src/org/ev/os/manager/"*.java "$ROOT/vendor/ev/apps/EVModeManager/src/org/ev/os/manager/"
cp "$PROJECT/vendor/ev/product/ev_j2lte.mk" "$ROOT/vendor/ev/product/"

INCLUDE='$(call inherit-product, vendor/ev/product/ev_j2lte.mk)'
if ! grep -Fq "$INCLUDE" "$DEVICE_MK"; then
  printf '\n# E.V. OS integration\n%s\n' "$INCLUDE" >> "$DEVICE_MK"
fi

echo "E.V. OS sources integrated."
echo "Next: repo sync -c; source build/envsetup.sh; lunch lineage_j2lte-userdebug"
echo "Build: mka bacon"
