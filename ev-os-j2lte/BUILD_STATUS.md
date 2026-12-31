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

GitHub Actions has started the Android app build workflow. The latest observed run was still in progress; no successful APK artifact has been confirmed yet.

## Not completed / release blockers

- No successful APK build result has been returned by CI; no verified APK artifact is available.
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
