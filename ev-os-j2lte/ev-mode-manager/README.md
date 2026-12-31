# E.V. Mode Manager — alpha foundation

This is the standalone Android Gradle project for developing the E.V. Mode Manager app.

## Current behavior
- Presents a Normal Mode / E.V. Server Mode switch.
- Persists the selected mode locally.
- Starts a foreground service in Server Mode and stops it when returning to Normal Mode.
- Includes a Quick Settings tile and restores the opted-in mode after reboot.
- Does not expose a network listener, remote shell, accessibility automation, or device-control API.

## ROM integration
The Soong module and matching source copies are under `../vendor/ev/apps/EVModeManager`. See `../vendor/ev/INTEGRATION.md` for source-tree placement and product makefile instructions. The Quick Settings tile requires platform signing in the ROM.

## Important limitation
This is an alpha system-service foundation, not the completed operating-system integration. It does not yet switch the default launcher or replace SystemUI. No signed ROM or APK build has been verified yet.

## Build
Open this directory as an Android Gradle project with Android Gradle Plugin 8.7.3 and JDK 17 or 21. Compile SDK 35 is configured.
