# E.V. Mode Manager — alpha foundation

This is the standalone Android Gradle project for developing the E.V. Mode Manager app.

## Current behavior
- Presents a Normal Mode / E.V. Server Mode switch.
- Persists the selected mode locally.
- Starts a foreground service in Server Mode and stops it when returning to Normal Mode.
- Includes a Quick Settings tile and restores the opted-in mode after reboot.
- Includes an optional HOME activity: Normal Mode lists installed apps; Server Mode displays the E.V. local service dashboard.
- Does not expose a network listener, remote shell, accessibility automation, or device-control API.

## ROM integration
The Soong module and matching source copies are under `../vendor/ev/apps/EVModeManager`. See `../vendor/ev/INTEGRATION.md` for source-tree placement and product makefile instructions. The Quick Settings tile requires platform signing in the ROM. The E.V. HOME activity is registered as the HOME handler; the product fragment removes Trebuchet so it can be the sole HOME candidate in the integrated ROM. This still requires full-ROM and on-device verification.

## Important limitation
This is an alpha system-integration foundation, not the completed operating-system integration. It does not replace SystemUI or the Android framework. The standalone debug APK has built in GitHub Actions; the full ROM has not been built or device-tested.

## Build
Open this directory as an Android Gradle project with Android Gradle Plugin 8.7.3 and JDK 17 or 21. Compile SDK 35 is configured. The GitHub Actions workflow installs Android platform-tools, Android 35 platform APIs and Build Tools 35.0.0 before building. It also runs the static E.V. J2 product/manifest integration checks.


## ROM integration preflight
The CI workflow also runs `../scripts/verify-ev-integration.py` from the repository root before building this APK. This checks the HOME activity registration and the product fragment's launcher replacement entries. Passing this check is static validation only; it does not replace a full ROM build or device test.


## Server Mode status

The current alpha Server Mode switch only stores the selected mode and displays a persistent foreground notification. It does **not** start a network server, expose remote control, or pair other devices. Those features remain unimplemented and must not be assumed available.
