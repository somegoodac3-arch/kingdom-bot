# E.V. OS J2 build status

Updated: 2027-01-01

## Completed in this branch

- Pinned candidate Android 12.1 J2 device, common-tree and kernel source revisions.
- Built the E.V. Mode Manager dashboard APK successfully in CI (run #16).
- Implemented E.V. Home as a searchable app-grid launcher plus Server Mode dashboard.
- Android 12 package visibility declarations and HOME/DEFAULT launcher registration are included.
- Added product integration intended to remove Trebuchet and add EVModeManager.
- Fixed the integration script's first-run ordering: it now installs the pinned local manifest before checking whether the J2 device tree has synced. It is a two-stage script: run once to install the manifest, sync sources, then rerun to apply E.V. files and product integration.
- Verified the updated integration script passes `bash -n`.
- Updated build notes and vendor provenance notes. The pinned device/common trees' proprietary blob lists and extraction scripts were inspected; their historical source comments require compatibility verification against the Android 12.1 base.
- E.V. Home launcher CI build #18 succeeded (run ID 53002797868); artifact was downloaded from GitHub Actions.

## Current CI

- Dashboard build #16 succeeded.
- E.V. Home launcher build #18 succeeded.
- Standalone APK builds are debug-signed and are not the full system ROM.
- E.V. Home has not yet been compiled inside a full LineageOS build or tested on the J2.

## Full ROM blockers

- No complete LineageOS source sync or full ROM build has been run.
- The user's Dropbox base ROM archive has not yet been inspected byte-for-byte; the download link could not be materialized into the build workspace.
- Exact proprietary vendor blobs have not been extracted and verified from the matching Android 12.1 base ROM. The device tree's J2 list and common-tree list contain legacy-source notes; neither alone proves compatibility.
- The community repack patches have not been fully diffed against the pinned source revisions.
- Trebuchet exclusion and E.V. HOME default selection must be verified in the final package list and on-device HOME resolver.
- A suitable Linux build host with hundreds of GB free disk and substantial RAM is required; a standard GitHub-hosted runner is not sufficient for a full Android build.
- Recovery compatibility, partition sizes, SELinux policy, and hardware behavior remain untested.
- No TWRP flashable E.V. OS ZIP exists.

## Google Apps

Google Apps remain a separate optional recovery ZIP because they are proprietary. The matching candidate is MindTheGapps Android 12.1 ARM (32-bit), not ARM64. See GAPPS.md for the source and install order. It has not been flashed or tested on the J2.

## Safety

Do not flash this alpha source or any experimental package over the current installation. A release requires a complete verified backup, clean build, device-specific hardware tests, recovery validation and signed artifacts.
