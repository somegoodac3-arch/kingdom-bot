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
The Soong module and matching source copies are under `../vendor/ev/apps/EVModeManager`. See `../vendor/ev/INTEGRATION.md` for source-tree placement and product makefile instructions. The Quick Settings tile requires platform signing in the ROM. The E.V. HOME activity is a candidate, not forcibly selected as the default launcher.

## Important limitation
This is an alpha system-integration foundation, not the completed operating-system integration. It does not replace SystemUI or the Android framework. No signed ROM or APK build has been verified yet.

## Build
Open this directory as an Android Gradle project with Android Gradle Plugin 8.7.3 and JDK 17 or 21. Compile SDK 35 is configured. The GitHub Actions workflow installs Android platform-tools, Android 35 platform APIs and Build Tools 35.0.0 before building.
