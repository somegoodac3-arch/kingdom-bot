# Google Apps for E.V. OS J2 (Android 12.1 / ARM32)

Google's proprietary applications cannot be redistributed inside this ROM source or silently merged into the LineageOS system image. E.V. OS therefore keeps Google Apps as a separate recovery-flashable add-on that is installed immediately after the ROM, before the first Android boot.

## Matching package family

- Android: 12.1 (LineageOS 19.1)
- CPU architecture: ARM (32-bit), not ARM64
- Package: MindTheGapps 12.1 ARM
- Example archive: `MindTheGapps-12.1.0-arm-20231028.zip`
- Mirror page: https://www.celsoazevedo.com/files/android/gapps/
- Download mirror: https://sourceforge.net/projects/wsa-mtg/files/arm/20231028/MindTheGapps-12.1.0-arm-20231028.zip/download

The mirror lists a 12.1 ARM build. This is a candidate package, not yet validated on the J2's available system partition. Verify the download and available space before flashing.

## Install order

1. Boot to TWRP and make a complete backup, including EFS.
2. Wipe the partitions required by the device-specific ROM installation guide.
3. Flash the E.V. OS ROM ZIP.
4. Without rebooting, flash the matching MindTheGapps ARM 12.1 ZIP.
5. Reboot only after both installers complete.

If Android is booted before Google Apps are installed, LineageOS guidance says a factory reset is required before installing GApps. GApps are optional; the ROM must also boot without them.

## Important

- Do not use ARM64 packages on this ARM32 device.
- Do not bundle random Gmail, Google Dialer, Play Store or Play Services APKs into /system. GApps packages install interdependent privileged components and permissions.
- Gmail, Play Store and Play Services availability depends on the selected package and remaining system space. Google Dialer and GCam are not guaranteed to be included or compatible.
- This package has not been flashed or tested on the SM-J200G. No compatibility claim is made until tested.
