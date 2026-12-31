# E.V. OS J2 build status

Updated: 2026-12-31

## Completed in this branch

- Created the J2 device integration workspace.
- Identified the Android 12.1 LineageOS device tree, common tree and matching kernel source family.
- Pinned candidate source commits in `local_manifests/j2lte.xml`:
  - Device tree: `d845885209c767792d1a349d13c4ac41a8ca368b`
  - Universal3475 common tree: `c420214f5c40e113ffe03a529fcab48cef621208`
  - Kernel: `4184147b107e69494ae0fdef061d7ea5cadff2a7`
- Added a standalone Android Gradle app module at `ev-mode-manager/`.
- Added a Soong privileged app module at `vendor/ev/apps/EVModeManager`.
- Added a product integration fragment at `product/ev_j2lte.mk`.
- Added a Normal / Server mode selector, foreground service, Quick Settings tile, opt-in boot restoration, and optional dual-mode HOME activity.
- The E.V. HOME candidate lists installed apps in Normal Mode and displays the E.V. service dashboard in Server Mode.
- Added a GitHub Actions workflow at `.github/workflows/ev-os-mode-manager.yml` to attempt a debug APK build.

## CI status

GitHub Actions debug APK build succeeded (run #15, commit `74521257cfc1c56b4f37cb82f247c31928549744`). The APK artifact was downloaded and verified as an Android package. SHA-256: `569b3cfeeeaec36a8c4d80b159365290f25dbd568c2bc3b3c23014d8728a3446`. This is a debug-signed app APK, not a platform-signed system image.

## Not completed / release blockers

- A debug APK is now built and available; it is not platform-signed, so the privileged Quick Settings tile requires the ROM-integrated build.
- No full LineageOS build has been run.
- Exact proprietary vendor blobs have not been extracted and verified from the matching Android 12.1 ROM.
- Repack camera, thermal, Wi-Fi QR and KernelSU patches have not been fully diffed against the source commits.
- The HOME activity is only registered as a candidate; default launcher selection and SystemUI integration remain to be tested.
- No authenticated LAN pairing/control service or signed OTA installer has been implemented.
- No TWRP installable E.V. OS ZIP exists.

## Google apps

Google apps are not included in this source tree. The base ROM documentation identifies MindTheGapps 12.1 ARM as the matching add-on family for this Android 12.1 ARM32 target. Verify exact package provenance, checksum and available system space before flashing.

## Safety

Do not flash this alpha app or any experimental ROM over the current installation. A release requires a complete verified backup, clean build, device-specific hardware tests, recovery validation and signed artifacts.
