# E.V. OS J2 build status

Updated: 2026-12-31

## Completed in this branch

- Created the J2 device integration workspace and pinned candidate Android 12.1 device/common/kernel source revisions.
- Added the E.V. Mode Manager app and a successful debug APK CI build.
- Added E.V. Home as a searchable app-grid launcher and Server Mode dashboard.
- Added Android package visibility declaration so E.V. Home can enumerate launcher apps on Android 12.
- Added product integration to exclude Trebuchet and include EVModeManager. This makes E.V. Home the intended sole HOME candidate when the product fragment is included after the base product makefiles.

## CI status

- E.V. dashboard app build #16 completed successfully. APK artifact ID: 18341252361.
- The dashboard APK is a debug-signed standalone app. It is not a ROM package or a platform-signed system build.
- The new launcher source is committed but has not yet been compiled in a ROM build.

## Full ROM blockers

- No complete LineageOS source sync or full ROM build has been run.
- Exact proprietary vendor blobs have not been extracted and verified from the matching Android 12.1 base ROM.
- The candidate kernel/device trees and community repack patches have not been fully diffed against the exact release.
- Product fragment inclusion order must be confirmed against the upstream j2lte product makefiles; Trebuchet exclusion must be verified in the final package list.
- A reproducible Linux build host with hundreds of GB of free disk and substantial RAM is required; a standard GitHub-hosted runner is not sufficient for a full Android build.
- Recovery compatibility, partition sizes, SELinux policy, and hardware behavior remain untested.
- No TWRP flashable E.V. OS ZIP exists.

## Google Apps

Google Apps remain a separate optional recovery ZIP because they are proprietary and must not be redistributed inside the ROM. The matching candidate is MindTheGapps Android 12.1 ARM (32-bit), not ARM64. See GAPPS.md for the source and install order. The package has not been tested on the J2.

## Safety

Do not flash this alpha source or any experimental package over the current installation. A release requires a complete verified backup, clean build, device-specific hardware tests, recovery validation and signed artifacts.
