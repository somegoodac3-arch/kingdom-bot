# E.V. OS J2 — ROM build handoff

This project is based on the community LineageOS 19.1 / Android 12.1 J2 device tree. The current repository is an integration layer, not a complete Android source checkout.

## Source setup

1. Use a Linux x86_64 host with a large SSD, at least 16 GB RAM (32 GB recommended), and roughly 250 GB free space.
2. Install the Android build dependencies for the LineageOS 19.1 branch.
3. Initialize the LineageOS 19.1 manifest and sync the source tree.
4. Copy this repository's `ev-os-j2lte/` folder into the source checkout.
5. Run `bash ev-os-j2lte/scripts/apply-ev-integration.sh`.
6. Extract the exact J2 proprietary vendor blobs from the matching Android 12.1 ROM or a compatible running build. Do not reuse Android 9 blobs.
7. Run `source build/envsetup.sh`, `lunch lineage_j2lte-userdebug`, then `mka bacon`.

The script installs the pinned local manifest, E.V. system app sources, Soong namespace, and product integration. It appends the product fragment include to the pinned j2lte `device.mk`; it refuses to proceed if that device tree is missing.

## Launcher replacement

E.V. Home declares HOME and DEFAULT categories. The product fragment removes `Trebuchet` from `PRODUCT_PACKAGES` and adds `EVModeManager`. This is the intended default launcher replacement. The actual final package list and HOME resolver must be checked in the built image; do not assume the fragment was included just because the script ran.

## Google Apps

Google apps remain a separate optional recovery package. See `GAPPS.md`. Install the ROM and the matching ARM32 Android 12.1 MindTheGapps package consecutively in recovery before the first boot. They are not redistributed or embedded in the ROM.

## Release gate

A flashable ZIP must not be published until the source sync, vendor extraction, clean build, signing, recovery installation and J2 hardware checks all succeed. No release build is currently available.
