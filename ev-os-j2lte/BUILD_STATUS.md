# E.V. OS J2 build status

Updated: 2026-12-31

## Completed in this branch

- Created the J2 device integration workspace.
- Identified the Android 12.1 LineageOS device tree, common tree and matching kernel source family.
- Pinned the current candidate source commits in `local_manifests/j2lte.xml`:
  - Device tree: `d845885209c767792d1a349d13c4ac41a8ca368b`
  - Universal3475 common tree: `c420214f5c40e113ffe03a529fcab48cef621208`
  - Kernel: `4184147b107e69494ae0fdef061d7ea5cadff2a7`
- Added an initial Android application module at `ev-mode-manager/` with a local mode selector and a foreground service.
- Added a GitHub Actions workflow at `.github/workflows/ev-os-mode-manager.yml` to build a debug APK when Actions is enabled for this repository.

## Not completed / release blockers

- No Android APK build result has been returned by CI yet. The repository currently reports no workflow run for the latest commits, so the workflow has not been verified.
- No full LineageOS build has been run.
- Exact proprietary vendor blobs have not been extracted and verified from the matching Android 12.1 ROM.
- The repack's camera, thermal, Wi-Fi QR and KernelSU patches have not been fully diffed against the source commits.
- The Mode Manager is an alpha prototype. It is not yet a privileged Settings/SystemUI integration and cannot switch the Android system shell by itself.
- No authenticated LAN pairing/control service or signed OTA installer has been implemented.
- No TWRP installable E.V. OS ZIP exists.

## Google apps

Google apps are not included in this source tree. LineageOS documentation says proprietary Google apps must be installed separately via recovery and identifies MindTheGapps ARM/ARM64 packages for LineageOS 19.1 (Android 12L). The correct architecture for this J2 target is ARM 32-bit; the exact package and available system space still need validation against the ROM image before installation. Source: https://lineageos.github.io/lineage_wiki/gapps/

## Safety

Do not flash this alpha app or any experimental ROM over the user's current installation. A release requires a complete verified backup, clean build, device-specific hardware tests, recovery validation and signed artifacts.
