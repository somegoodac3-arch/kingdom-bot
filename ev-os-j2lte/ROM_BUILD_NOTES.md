# E.V. OS J2 — ROM build handoff

This project is an integration layer for the community LineageOS 19.1 / Android 12.1 J2 device tree. It is not a complete Android source checkout and no flashable ROM ZIP has been built yet.

## Source setup

1. Use a Linux x86_64 host with a large SSD, at least 16 GB RAM (32 GB recommended), and roughly 250 GB free space.
2. Initialize and sync the LineageOS 19.1 source tree.
3. Copy this repository's `ev-os-j2lte/` folder into the Android source root.
4. Run `bash ev-os-j2lte/scripts/apply-ev-integration.sh` once. It installs the pinned J2 device/common/kernel manifest first. On a fresh checkout it exits with code 2 after telling you to sync; this is expected.
5. Run `repo sync -c` from the Android source root.
6. Run `bash ev-os-j2lte/scripts/apply-ev-integration.sh` again. It now copies the E.V. app sources and product fragment, and adds the product include to the J2 device makefile.
7. Extract the exact J2 proprietary vendor blobs from the matching Android 12.1 ROM or a compatible running build. Do not reuse Android 9 blobs.
8. Run `source build/envsetup.sh`, `lunch lineage_j2lte-userdebug`, then `mka bacon`.

The script is intentionally two-stage: it can install the local manifest before the device tree exists, then complete integration after the repo sync. It refuses to claim integration when the device tree is absent.

## Launcher replacement

E.V. Home declares HOME and DEFAULT categories. The product fragment removes `Trebuchet` from `PRODUCT_PACKAGES` and adds `EVModeManager`. This is the intended default launcher replacement. The actual final package list and HOME resolver must be checked in the built image; do not assume the fragment was included just because the script ran.

## Google Apps

Google apps remain a separate optional recovery package. See `GAPPS.md`. Install the ROM and a matching ARM32 Android 12.1 MindTheGapps package consecutively in recovery before the first boot. They are not redistributed or embedded in the ROM.

## Release gate

A flashable ZIP must not be published until the source sync, vendor extraction, clean build, signing, recovery installation and J2 hardware checks all succeed. No release build is currently available.
