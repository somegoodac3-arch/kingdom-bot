#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
PROJECT="$ROOT/ev-os-j2lte"

python3 "$PROJECT/scripts/verify-ev-integration.py"
DEVICE_MK="$ROOT/device/samsung/j2lte/device.mk"
MANIFEST_DIR="$ROOT/.repo/local_manifests"
MANIFEST="$MANIFEST_DIR/j2lte.xml"

# Install the pinned device/common/kernel manifest BEFORE checking for the
# device tree. This makes the first run useful in a fresh Lineage source tree.
if [[ ! -d "$ROOT/.repo" ]]; then
  echo "This is not an initialized Android repo checkout: $ROOT" >&2
  echo "Initialize the LineageOS 19.1 source tree first, then rerun this script." >&2
  exit 1
fi

mkdir -p "$MANIFEST_DIR"
cp "$PROJECT/local_manifests/j2lte.xml" "$MANIFEST"
echo "Installed pinned J2 device, common and kernel manifest: $MANIFEST"

if [[ ! -f "$DEVICE_MK" ]]; then
  echo "The J2 device tree is not synced yet." >&2
  echo "Next step: run 'repo sync -c' from the Android source root, then rerun this script." >&2
  exit 2
fi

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
echo "Next: source build/envsetup.sh; lunch lineage_j2lte-userdebug"
echo "Build: mka bacon"
