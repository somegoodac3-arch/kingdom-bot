# E.V. OS J2 build status

Updated: 2026-12-31

## Completed in this branch

- Pinned candidate Android 12.1 J2 device, common-tree and kernel source revisions.
- Built the E.V. Mode Manager dashboard APK successfully in CI (run #16).
- Implemented E.V. Home as a searchable app-grid launcher plus Server Mode dashboard.
- Added Android 12 package visibility declarations for installed launcher apps.
- Added product integration to remove Trebuchet and add EVModeManager.
- Added an integration script that copies E.V. system sources, installs the local manifest, and appends the E.V. product fragment include to the pinned j2lte device.mk.
- Added ROM build handoff notes and a separate ARM32 MindTheGapps 12.1 installation guide.

## Current CI

- Dashboard build #16 succeeded. The refreshed launcher builds #17 and #18 are running.
- Standalone APK builds are debug-signed and are not the full system ROM.
- The new E.V. Home source has not yet been compiled inside a full LineageOS build.

## Full ROM blockers

- No complete LineageOS source sync or full ROM build has been run.
- Exact proprietary vendor blobs have not been extracted and verified from the matching Android 12.1 base ROM.
- The community repack patches have not been fully diffed against the pinned source revisions.
- Trebuchet exclusion and E.V. HOME default selection must be verified in the final package list and on-device HOME resolver.
- A suitable Linux build host with hundreds of GB free disk and substantial RAM is required; a standard GitHub-hosted runner is not sufficient for a full Android build.
- Recovery compatibility, partition sizes, SELinux policy, and hardware behavior remain untested.
- No TWRP flashable E.V. OS ZIP exists.

## Google Apps

Google Apps remain a separate optional recovery ZIP because they are proprietary. The matching candidate is MindTheGapps Android 12.1 ARM (32-bit), not ARM64. See GAPPS.md for the source and install order. It has not been flashed or tested on the J2.

## Safety

Do not flash this alpha source or any experimental package over the current installation. A release requires a complete verified backup, clean build, device-specific hardware tests, recovery validation and signed artifacts.
