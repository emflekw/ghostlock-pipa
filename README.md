# GhostLock Pipa

**English** · [Русский](README.ru.md)

> Made for fun and vibe-coded with **DeepSeek V4.1 Flash**.

![vibe coded](https://img.shields.io/badge/vibe--coded-DeepSeek%20V4.1%20Flash-blueviolet)
![License](https://img.shields.io/badge/license-GPL--2.0-blue)
![Android](https://img.shields.io/badge/Android-14-3DDC84?logo=android&logoColor=white)
![Kernel](https://img.shields.io/badge/kernel-4.19.157--perf-informational)
![Device](https://img.shields.io/badge/device-Xiaomi%20Pad%206%20(pipa)-ff6900)

**GhostLock Pipa** gets temporary root on the **Xiaomi Pad 6 (`pipa`)** running
HyperOS `OS2.0.6.0.UMZRUXM` (Android 14, kernel
`4.19.157-perf-g11e56ad66dc9`) via **CVE-2026-43499** (GhostLock), without
unlocking the bootloader. It has:

* **a one-tap app** — install the APK, start Shizuku, grant GhostLock Pipa
  access and press **«Запустить»** (Run);
* **one exploit chain** — `gl12` runs inside Shizuku's shell domain (uid 2000),
  gets root in kernel memory and loads a SukiSU-Nova kernel module built for
  the 4.19 kernel;
* **a working `su`** — the setup script extracts `ksud` from SukiSU Nova, adds
  the shell uid to the SukiSU allowlist and starts the manager;
* **auto-start after reboot** — `BootReceiver` starts the foreground runner
  after `BOOT_COMPLETED` and waits for Shizuku for up to 60 minutes;
* **safety gates** — the exploit is never re-run after `leak-start` in the same
  boot, the runner waits for low load and never retries automatically after a
  failed module load;
* **nothing permanent** — no bootloader unlock, no partition flashing, no
  dm-verity changes. Root and the loaded module disappear on reboot; user apps
  and their data are not modified.

> **For your own device and security research only.**
> The exploit works with kernel memory: **kernel panic and reboot are possible**.
> Offsets are for the exact build `OS2.0.6.0.UMZRUXM` (RU) only. Do not run it
> on other builds or models — the global `UMZMIXM` image differs in
> `__schedule` and `do_ip_setsockopt`.

## Features

* Temporary root through CVE-2026-43499 — a futex-PI use-after-free in
  `kernel/locking/rtmutex.c`:
  * perf sampling leaks KASLR slide and `current`;
  * a dangling `struct rt_mutex_waiter` gives an 8-byte kernel write through
    `rb_erase_cached()`;
  * the write clears `selinux_state.enforcing` and replaces `current->cred`
    with `&init_cred`.
* SukiSU-Nova kernel module `kernelsu-pipa.ko` built for `4.19.157-perf`
  without kbuild, from the device's own kheaders and the SukiSU-Nova v3.0.0
  sources with a small 4.19 compatibility layer.
* Minimal Android app (`cn.yojigen.ghostlock.pipa`, minSdk 30, targetSdk 34):
  * foreground `RunnerService` with a live log and status;
  * `UserService` in the Shizuku shell domain (uid 2000) — the app domain
    blocks `perf_event_open`, so the exploit runs from shell;
  * stages `gl12`, `kernelsu-pipa.ko`, `ksu-setup-app.sh` and, if SukiSU Nova
    is not installed, the bundled `SukiSU.apk` in
    `/data/local/tmp/ghostlock`;
  * waits for `loadavg <= 3.0` before launching (on `pipa` the idle 1-minute
    average stays around 2.2–3.0 because of D-state threads);
  * checks the result with `su -c id`.
* Auto-start: `BootReceiver` on `BOOT_COMPLETED` starts `RunnerService`, which
  waits up to 60 minutes for Shizuku and its permission. If Shizuku asks for
  permission, open GhostLock Pipa and confirm it.
* No `rootd` in the APK flow: `ksu-setup-app.sh` uses the regular `ksud` and
  starts SukiSU Nova only when user 0 is unlocked. The adb-only script
  `ksu-setup-pipa.sh` additionally creates a detached root command channel for
  debugging.

## Requirements

* **Xiaomi Pad 6 (`pipa`)** with **HyperOS `OS2.0.6.0.UMZRUXM`** (RU), Android
  14, kernel `4.19.157-perf-g11e56ad66dc9`;
* [Shizuku](https://shizuku.rikka.app/download/) `13.6.0`, started over
  wireless debugging;
* SukiSU Nova `v3.0.0` (`com.sukisu.nova`) — if it is not installed, the APK
  bundles `SukiSU.apk` and installs it during the first run;
* adb (or a file manager on the tablet) to install the APK, and wireless
  debugging to start Shizuku.

The offsets in `pipa/target_pipa.h` are tied to the exact RU firmware image;
they are not portable to the global build or other kernels.

## Installation

Download the APK from [releases](https://github.com/emflekw/ghostlock-pipa/releases)
or install the copy in the repository:

```bash
adb install -r pipa/apk/ghostlock-pipa-1.0.apk
```

## Ready-made packages

Prebuilt files are available in
[releases](https://github.com/emflekw/ghostlock-pipa/releases):

* `ghostlock-pipa-1.0.apk` — Android app (version name `pipa-1.0`, version
  code 1) with `gl12`, `kernelsu-pipa.ko`, `ksu-setup-app.sh` and
  `SukiSU.apk` embedded;
* `SHA256SUMS` — checksums for the release files.

The repository also contains `pipa/apk/ghostlock-pipa-1.0.apk` and the
prebuilt `pipa/lkm/kernelsu-pipa.ko`.

| File | SHA-256 |
| --- | --- |
| `ghostlock-pipa-1.0.apk` | `24d17913f599aabcc8db6f1b5ca5073877beabeb7deee78689b26f36d9922c0a` |
| `kernelsu-pipa.ko` | `ebca8d7be3a728e8da45260567e5ea18521be053aeccf0ec893d213c89888731` |

The APK is signed with a debug keystore, not with a Play/upload key.

## Usage

1. Install and start Shizuku (wireless debugging must be paired and running),
   then grant **GhostLock Pipa** Shizuku access.
2. Open **GhostLock Pipa**, allow notifications if prompted, and press
   **«Запустить»**. The runner waits for Shizuku, stages the files in
   `/data/local/tmp/ghostlock`, waits for load to drop to `<= 3.0` and runs:

   ```
   gl12 sukisu kernelsu-pipa.ko ksu-setup-app.sh [SukiSU.apk]
   ```
3. On success SukiSU Nova shows **Работает** and `su` works:

   ```bash
   adb shell su -c id
   # uid=0(root) context=u:r:ksu:s0
   ```

4. Reboot to remove root and the module. Nothing persists in the kernel across
   a reboot.

### Auto-start after reboot

After a reboot `BootReceiver` receives `BOOT_COMPLETED` and starts
`RunnerService`, which waits up to 60 minutes for Shizuku and its permission.
On this firmware Shizuku does not restart by itself after a reboot, so open
**Shizuku → Запустить** once after each boot; after that GhostLock Pipa
connects the shell service, waits for low load and launches `gl12` without
another tap. If Shizuku asks for permission, open GhostLock Pipa and confirm.

### Safety gates

* **No second run after `leak-start` in one boot.** Before launching, the
  runner checks `/proc/sys/kernel/random/boot_id`, the
  `/data/local/tmp/ghostlock/last-boot` stamp, `/data/local/tmp/gl12.log` and
  the `/data/local/tmp/ghostlock/.running` lock directory. If the log contains
  `leak-start` for the current boot, any further launch is refused until
  reboot. If a previous attempt died before `leak-start`, another attempt is
  still allowed.
* **No automatic retries on failure.** If the module did not load, the app
  asks for a reboot and does not try again by itself.
* **Load threshold `loadavg <= 3.0`.** `pipa` is never truly idle: longpress,
  `hdcp_2x` and `dp_hcp2p2` keep the 1-minute average around 2.2–3.0. The
  runner waits up to 20 minutes for the load to drop and aborts otherwise.
* **Shizuku shell domain only (uid 2000).** The app domain blocks
  `perf_event_open`, which `gl12` needs, so the exploit runs through a Shizuku
  `UserService` in shell.
* **No `rootd` in the APK flow.** `ksu-setup-app.sh` uses `ksud` from SukiSU
  Nova and adds uid 2000 to the allowlist.
* **Temporary by design.** After reboot the module and root are gone. SukiSU
  files (`/data/adb/ksud`, `/data/adb/ksu/bin`), `/data/local/tmp/ghostlock`
  and `/data/local/tmp/gl12.log` may remain on disk, but without the loaded
  module they grant no root.

## How it works

```
BootReceiver / «Запустить» button
        │
        ▼
RunnerService (foreground, waits for Shizuku up to 60 min)
        │  Shizuku UserService in shell (uid 2000)
        ▼
gl12 sukisu <ko> <setup.sh> [SukiSU.apk]   (once after leak-start per boot)
        │
        ├─ perf sampling: KASLR slide + current
        ├─ futex PI UAF: 8-byte kernel write
        ├─ selinux_state.enforcing = 0
        ├─ current->cred = &init_cred
        ├─ init_module(kernelsu-pipa.ko)
        └─ ksu-setup-app.sh:
              extracts ksud from SukiSU Nova,
              adds shell (uid 2000) to the allowlist,
              starts the manager when user 0 is unlocked
```

* **Exploit** — `pipa/gl12_pipa.c` is a port of GhostLock to `pipa`, derived
  from `tools/alioth/exploit/gl12.c`. It uses `do_ip_setsockopt` to overwrite
  the dangling waiter on the kernel stack, triggers `rb_erase_cached()` in the
  rtmutex PI chain and obtains the 8-byte write. All image offsets are in
  `pipa/target_pipa.h`, with the firmware hash and disassembly notes.
* **Kernel module** — `pipa/lkm/` builds `kernelsu-pipa.ko` from SukiSU-Nova
  v3.0.0 without kbuild: the device kheaders provide the generated headers and
  4.19 compatibility shims/patches cover the rest. `mod_glue.c` supplies the
  module metadata and vermagic.
* **Android app** — `RunnerService` owns all long-running work, stages the
  assets, runs `gl12` through a shell `UserService` and checks the result with
  `moduleLoaded()` and `su -c id`. `BootReceiver` only triggers the runner on
  `BOOT_COMPLETED`.

### Repository layout

```
pipa/
  gl12, gl12_pipa.c            exploit binary and source
  target_pipa.h                offsets and provenance for OS2.0.6.0.UMZRUXM
  samptest, samptest.c         perf sampling test helper
  stackprobe, stackprobe_pipa.c read-only kernel stack geometry probe
  ksu-setup-app.sh             setup used by the APK (no rootd)
  ksu-setup-pipa.sh            setup for the adb scenario (rootd, debugging)
  lkm/                         module build script, 4.19 compat, sources, prebuilt .ko
  android/                     Android app sources and build-apk.sh
  apk/ghostlock-pipa-1.0.apk   prebuilt APK
kernel.config                  kernel config of the target device
NOTICE                         component inventory and upstream licenses
LICENSE                        GNU GPL v2
```

## Build

### APK

The app is built without Gradle. You need JDK 17, Android SDK
build-tools (`aapt2`, `d8`, `zipalign`, `apksigner`), an `android.jar`
(API 34) and the Shizuku API 13.1.5 jars (`api`, `provider`, `aidl`, `shared`)
plus `org.jetbrains:annotations:1.3.0`.

```bash
bash pipa/android/build-apk.sh
```

By default the script uses `.tmp/android-build` for the JDK, SDK, build-tools,
platform and dependencies, `.tmp/android-build/debug.keystore` for signing, and
`.tmp/apk/SukiSU_Nova_v3.0.0_35000-arm64-v8a-release.apk` for the bundled
manager APK. Override paths with `ANDROID_BUILD_DIR`, `ANDROID_DEPS`,
`JAVA_HOME`, `ANDROID_BUILD_TOOLS`, `ANDROID_JAR`, `KERNELSU_KO` and
`SUKISU_APK`. Without `SUKISU_APK` the APK is built without the bundled
manager and expects SukiSU Nova to be installed already.

### Kernel module

`pipa/lkm/build.sh` rebuilds `kernelsu-pipa.ko` from SukiSU-Nova v3.0.0
sources, the device kheaders and a partial `aosp-mirror/kernel_common` tree
(branch `deprecated/android-4.19-stable`). These inputs are not shipped in
the repository; the prebuilt module is.

```bash
NDK=/path/to/android-ndk \
SUKISU_SRC=/path/to/SukiSU-Nova \
KH=/path/to/kheaders \
TREE=/path/to/kernel_common \
bash pipa/lkm/build.sh
```

The compiler is invoked with `-ffile-prefix-map=$ROOT=.` so local build paths
do not end up in `__FILE__` or debug info. After linking, `check-exports.sh`
compares every undefined symbol in the module with the exports from a device
`/proc/kallsyms` dump placed at `.tmp/pipa_kallsyms.txt`:

```bash
bash pipa/lkm/check-exports.sh pipa/lkm/kernelsu-pipa.ko .tmp/pipa_kallsyms.txt
```

### Helper binaries

`pipa/gl12`, `pipa/samptest` and `pipa/stackprobe` are statically linked
aarch64 binaries; their sources are next to them. The prebuilt binaries are
already in the repository.

## Limitations

* Works only on Xiaomi Pad 6 (`pipa`) with HyperOS `OS2.0.6.0.UMZRUXM` (RU)
  and kernel `4.19.157-perf-g11e56ad66dc9`. The global `UMZMIXM` build and
  other kernels are not supported.
* Root is temporary: a reboot removes the module and root access. There is no
  persistent root.
* The exploit touches kernel memory; a kernel panic or unexpected reboot is
  possible.
* Shizuku does not auto-start after a reboot on this firmware, so after each
  reboot Shizuku must be started once manually before auto-start can continue.
* On this firmware the idle load average stays around 2.2–3.0, close to the
  `3.0` threshold; if the load does not drop within 20 minutes the run is
  aborted.
* The APK is signed with a debug key; an APK built with another keystore will
  not install as an in-place update.
* `su` is provided by SukiSU Nova from the loaded module. Without the module
  the leftover files under `/data/adb` do not grant root.

## Tested on

* Xiaomi Pad 6 (`pipa`), HyperOS `OS2.0.6.0.UMZRUXM` (RU), Android 14, kernel
  `4.19.157-perf-g11e56ad66dc9`;
* Shizuku `13.6.0` over wireless debugging;
* SukiSU Nova `v3.0.0` (`versionCode 35000`).

Result: `kernelsu 421888 1 - Live` in `/proc/modules`, `su -c id` returns
`uid=0(root) context=u:r:ksu:s0`, and SukiSU Nova shows **Работает**. Manual
launch and auto-start after reboot were verified.

## Uninstallation

```bash
# reboot first: root and the loaded module disappear
adb uninstall cn.yojigen.ghostlock.pipa
```

Staged files under `/data/local/tmp/ghostlock` and `/data/local/tmp/gl12.log`
can be removed from the shell after reboot. SukiSU Nova can be uninstalled
like a regular app; files under `/data/adb` are inert without the loaded
module.

## License and provenance

GPL-2.0 — see [LICENSE](LICENSE). Component inventory, upstream projects and
their licenses are listed in [NOTICE](NOTICE).

This project is not affiliated with, endorsed by or supported by Xiaomi,
Qualcomm, Google or the upstream projects.
