# Integrating E.V. Mode Manager into the J2 ROM source

This repository stores the Soong module at `apps/EVModeManager`. Copy the contents of this directory into the Android source tree at:

```
vendor/ev/apps/EVModeManager/
```

Copy `product/ev_j2lte.mk` to `vendor/ev/ev_j2lte.mk`, then include it from the J2 product makefile after the base LineageOS product is defined:

```make
$(call inherit-product, vendor/ev/ev_j2lte.mk)
```

The product fragment adds the Soong namespace and `EVModeManager` to `PRODUCT_PACKAGES`. Soong builds the Java sources as a platform-signed privileged product app.

## What the integration provides

- Main activity with local Normal / Server mode switch.
- Foreground service with persistent notification while Server Mode is active.
- Quick Settings tile for user-initiated switching.
- Boot receiver restores Server Mode only if the user had explicitly enabled it before reboot.

## Important scope

The current implementation changes E.V. service state; it does not yet replace the launcher, modify SystemUI layout, change telephony, or implement a separate boot environment. The Quick Settings tile requires platform signing and inclusion in the system image. A normal debug APK cannot exercise that privileged tile permission.

The current service intentionally exposes no network listener. Secure LAN pairing, action approvals, OTA verification and a full home-surface switch remain separate milestones.

## Build validation required

Build the base ROM with the module included. Verify that the app installs under the product privileged-app partition, that the tile appears in Quick Settings, that the service notification is shown/removed correctly, and that reboot restoration works. Then test SIM, calls, Wi-Fi, Bluetooth, camera, audio, sleep and charging on the actual SM-J200G.
