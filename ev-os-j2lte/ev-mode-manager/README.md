# E.V. Mode Manager — alpha foundation

This is the first Android application module for the E.V. OS integration track.

## Current behavior
- Presents a Normal Mode / E.V. Server Mode switch.
- Persists the selected mode locally.
- Starts a foreground service in Server Mode and stops it when returning to Normal Mode.
- Does not expose a network listener, remote shell, accessibility automation, or device-control API.

## Important limitation
This APK is a prototype control surface, not the completed operating-system integration. On a stock/unmodified Android installation it cannot change SystemUI, replace privileged settings, guarantee boot persistence, or act as a second OS. Those require a signed system build, privileged permissions, framework/Settings integration, and device testing.

## Build
Open this directory as an Android Gradle project with Android Gradle Plugin 8.7.3 and JDK 17 or 21. Compile SDK 35 is configured. The J2 Android 12.1 build will need a matching SDK/build environment.

## Next integration steps
1. Add instrumentation and lifecycle tests for mode transitions.
2. Add a boot receiver only after opt-in and crash-safe state recovery are implemented.
3. Integrate the mode state into Settings/SystemUI as a privileged system component.
4. Add local pairing using a one-time user-approved code and authenticated sessions.
5. Add OTA signature verification and rollback only after signing-key custody is designed.
