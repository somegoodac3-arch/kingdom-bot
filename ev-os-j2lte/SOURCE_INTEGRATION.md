# J2 source integration notes

## Confirmed source mapping

The local manifest now pins immutable candidate commits rather than floating branches. These pins were confirmed readable through the GitHub repository API. They are source candidates, not proof that the full ROM can be reproduced or that the kernel has been boot-tested.

| Component | Repository | Revision | Target path | Evidence |
|---|---|---|---|---|
| J2 device tree | https://github.com/samsungexynos3475/android_device_samsung_j2lte | lineage-19.1 | device/samsung/j2lte | Device tree declares `lineage.dependencies` for universal3475-common; BoardConfig selects `lineage-j2lte_defconfig`. |
| Universal common tree | https://github.com/samsungexynos3475/android_device_samsung_universal3475-common | lineage-19.1 | device/samsung/universal3475-common | Device tree dependency; common tree declares kernel and Samsung hardware dependencies. |
| J2 kernel tree | https://github.com/samsungexynos3475/android_kernel_samsung_universal3475 | lineage-19.1_ext4-backport | kernel/samsung/universal3475 | This branch contains `arch/arm/configs/lineage-j2lte_defconfig`; common BoardConfig expects this kernel path. |

The kernel defconfig identifies Linux 3.10.108, ARM/Exynos3475 and includes KernelSU configuration. The selected kernel branch is a strong source candidate for this Android 12.1 tree, but it has not been built or boot-tested as part of E.V. OS.

## Dependency closure

The common tree's `lineage.dependencies` also requests these Samsung hardware repositories:
- `android_hardware_samsung` → `hardware/samsung`
- `android_hardware_samsung_slsi-linaro_exynos` → `hardware/samsung_slsi-linaro/exynos`
- `android_hardware_samsung_slsi-linaro_exynos5` → `hardware/samsung_slsi-linaro/exynos5`
- `android_hardware_samsung_slsi-linaro_openmax` → `hardware/samsung_slsi-linaro/openmax`
- `android_hardware_samsung_slsi-linaro_graphics` → `hardware/samsung_slsi-linaro/graphics`
- `android_hardware_samsung_slsi-linaro_config` → `hardware/samsung_slsi-linaro/config`
- kernel dependency duplicates the explicit kernel project above.

Allow the device/common dependency manifests to resolve their remaining repositories; do not substitute older Lineage 14/17 trees just because they share the device codename.

## Proprietary vendor blobs — unresolved

The public Exynos3475 vendor repository currently exposes an older Lineage 17.1 default branch, not a verified Android 12.1 vendor branch. Do **not** use that as if it were proven compatible.

The correct vendor files must be obtained from the exact working Android 12.1 ROM build or a verified matching dump, using the device tree's proprietary file list and extraction script. The user's Dropbox archive has the same filename and reported size as the public ROM release, but its bytes have not been inspected here. No proprietary blobs are copied into this repository.

## Repack-specific patches

The ROM repack notes identify:
- front camera sensor ID SR200 correction (DTS patch);
- common thermal/power tuning;
- camera HAL / Wi-Fi QR fixes;
- KernelSU manager integration.

These changes must be diffed against the selected source branch before reapplying. Avoid applying patches twice or assuming the source branch already includes every repack change.

## E.V. Mode Manager alpha

A standalone Android application module now lives at `ev-mode-manager/`. It has a Normal/Server mode selector, persists the local selection, and starts/stops a foreground service. It deliberately has no remote-control listener yet. This is only an app-layer prototype; the requested OS-level mode integration still requires privileged Settings/SystemUI/framework work.

A GitHub Actions workflow was added at `.github/workflows/ev-os-mode-manager.yml` to produce a debug APK. No workflow run has been reported for the latest commits, so there is not yet a verified APK artifact.

## Build gates

1. Resolve all dependency manifests and pin each source to immutable commit SHAs.
2. Obtain and verify exact Android 12.1 vendor blobs.
3. Compare the kernel tree and DTS against the repack's applied patch set.
4. Establish a Linux build host with the required disk/RAM; no build runner is connected to this chat.
5. Complete a clean LineageOS 19.1 build before layering E.V. OS changes.
6. Test recovery, boot, RIL/SIM, Wi-Fi, Bluetooth, camera, audio, sensors, charging, sleep and thermals on SM-J200G.
7. Only then build and sign a recovery ZIP.

**Current state:** source branches and device/kernel mapping are identified; no build, flashable image, or on-device test has been performed.
