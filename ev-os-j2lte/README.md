# E.V. OS — J2 (SM-J200G / j2lte)

This branch is the integration workspace for the E.V. OS project. It is **not a flashable ROM yet**.

## Target

- Device: Samsung Galaxy J2, SM-J200G, codename `j2lte`
- Base: community LineageOS 19.1, Android 12.1 Go
- Architecture: ARM 32-bit (`arm`, not `arm64`)
- Modes: Normal Android and E.V. Server Mode, switchable at runtime without reinstalling Android.

## Product goals

### Normal Mode
Keep the familiar Android experience: launcher, notifications, calls/SMS where supported, settings, accessibility, installed apps and normal power management.

### E.V. Server Mode
Provide a local dashboard and background services for:
- device status and health reporting;
- local-network discovery and authenticated device pairing;
- local control APIs with explicit per-action approval;
- OTA package discovery, signature verification and staged installation;
- offline-first operation, with optional online AI integrations disabled by default.

The server must not expose unauthenticated control endpoints. Pairing must require a user-approved one-time code, and destructive actions must require confirmation.

## Implementation approach

1. Keep the existing LineageOS device configuration and hardware support as the base.
2. Add E.V. system integration as a separate product overlay / privileged service, rather than replacing Android's framework or telephony stack.
3. Implement mode switching as a SystemUI/Settings-integrated state transition. It changes the default home surface and E.V. service policy; it must not pretend to be a second operating system.
4. Keep Google apps as a separately flashable add-on. Google proprietary APKs are not bundled into this repository. For this Android 12.1 ARM target, the base ROM maintainer documents MindTheGapps 12.1 ARM as the matching add-on. Verify package provenance and checksum before flashing.
5. Produce signed recovery-flashable artifacts only after a reproducible build and device testing.

## Known base ROM

Upstream base project: https://github.com/AizenIndex/LineageOS-19.1-j2lte-bugfix-repack

Expected base release: `v1.0-bugfix`

Expected ROM archive name: `lineage-19.1-20261012-UNOFFICIAL-j2lte.zip`

The archive in the user's Dropbox has the same name and reported size as the upstream release, but its bytes have not yet been independently inspected in this workspace.

## Build blockers / facts still to verify

- Exact kernel source revision and build configuration used by the ROM.
- Matching proprietary vendor blobs and extraction provenance.
- Device tree and common-tree commit SHAs for the exact release.
- Reproducible build host with sufficient disk space and RAM.
- Recovery compatibility, partition sizes, SELinux policy, and OTA signing keys.
- Whether telephony, camera, Wi-Fi, Bluetooth, charging and sleep remain stable after system integration.

Do not flash an experimental image over the user's working installation. Keep a complete TWRP backup, including EFS, before any test.

## Release acceptance checklist

- [ ] Clean build completes from pinned source revisions.
- [ ] ROM boots on SM-J200G and passes basic hardware tests.
- [ ] Normal Mode works after repeated reboot and mode changes.
- [ ] E.V. Server Mode starts/stops cleanly and survives reboot when enabled.
- [ ] Local APIs are authenticated and restricted to the LAN.
- [ ] OTA verifies signatures before installation and supports rollback.
- [ ] GApps add-on is tested separately; Play Store and Play Services work.
- [ ] Recovery ZIP checksum and install/rollback instructions are published.

## Status

Initial project workspace created. No ROM has been compiled, no GApps have been installed, and no flashable ZIP or APK is claimed by this commit.
