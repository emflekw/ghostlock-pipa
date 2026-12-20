# GhostLock Pipa

[English](README.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · **Deutsch** · [Français](README.fr.md) · [Español](README.es.md) · [Português (Brasil)](README.pt-BR.md) · [Русский](README.ru.md) · [Українська](README.uk.md) · [🤡 Рофлянский](README.rofl.md)

> Aus Spaß gebaut und vibe-coded mit **DeepSeek V4.1 Flash**. Nicht zu ernst nehmen 🙂

![vibe coded](https://img.shields.io/badge/vibe--coded-DeepSeek%20V4.1%20Flash-blueviolet)

![License](https://img.shields.io/badge/license-GPL--2.0-blue) ![Android](https://img.shields.io/badge/Android-14-3DDC84?logo=android&logoColor=white) ![Kernel](https://img.shields.io/badge/kernel-4.19.157--perf-informational) ![Device](https://img.shields.io/badge/device-Xiaomi%20Pad%206%20(pipa)-ff6900)

**GhostLock Pipa** verschafft temporären Root auf dem **Xiaomi Pad 6 (`pipa`)**
mit HyperOS `OS2.0.6.0.UMZRUXM` (Android 14, Kernel
`4.19.157-perf-g11e56ad66dc9`) über **CVE-2026-43499** (GhostLock), ohne den
Bootloader zu entsperren. Enthalten ist:

* **eine App mit einem Tipp** — APK installieren, Shizuku starten, GhostLock
  Pipa Zugriff gewähren und **«Запустить»** (Starten) drücken;
* **eine Exploit-Kette** — `gl12` läuft in Shizukus Shell-Domain (uid 2000),
  erlangt Root im Kernelspeicher und lädt ein SukiSU-Nova-Kernelmodul, das für
  den 4.19-Kernel gebaut wurde;
* **ein funktionierendes `su`** — das Setup-Skript extrahiert `ksud` aus SukiSU
  Nova, trägt die Shell-uid in die SukiSU-Allowlist ein und startet den Manager;
* **Autostart nach dem Neustart** — `BootReceiver` startet den
  Foreground-Runner nach `BOOT_COMPLETED` und wartet bis zu 60 Minuten auf
  Shizuku;
* **Sicherheitsschranken** — der Exploit wird nach `leak-start` im selben Boot
  nie erneut ausgeführt, der Runner wartet auf niedrige Last und wiederholt nach
  einem fehlgeschlagenen Modulladen nichts automatisch;
* **nichts Dauerhaftes** — kein Bootloader-Unlock, kein Flashen von Partitionen,
  keine dm-verity-Änderungen. Root und das geladene Modul verschwinden beim
  Neustart; Nutzer-Apps und ihre Daten werden nicht verändert.

> **Nur für das eigene Gerät und Sicherheitsforschung.**
> Der Exploit arbeitet mit Kernelspeicher: **Kernel-Panic und Neustart sind
> möglich**. Die Offsets gelten nur für den exakten Build `OS2.0.6.0.UMZRUXM`
> (RU). Nicht auf anderen Builds oder Modellen ausführen — das globale
> `UMZMIXM`-Image unterscheidet sich bei `__schedule` und `do_ip_setsockopt`.

## Funktionen

* Temporäres Root über CVE-2026-43499 — ein Futex-PI-Use-after-free in
  `kernel/locking/rtmutex.c`:
  * Perf-Sampling leakt den KASLR-Slide und `current`;
  * ein hängender `struct rt_mutex_waiter` liefert einen 8-Byte-Schreibzugriff
    auf den Kernelspeicher über `rb_erase_cached()`;
  * der Schreibzugriff löscht `selinux_state.enforcing` und ersetzt
    `current->cred` durch `&init_cred`.
* SukiSU-Nova-Kernelmodul `kernelsu-pipa.ko`, für `4.19.157-perf` ohne kbuild
  gebaut — aus den kheaders des Geräts und den SukiSU-Nova-v3.0.0-Quellen mit
  einer kleinen 4.19-Kompatibilitätsschicht.
* Minimale Android-App (`cn.yojigen.ghostlock.pipa`, minSdk 30, targetSdk 34):
  * Foreground-`RunnerService` mit Live-Log und Status;
  * `UserService` in der Shizuku-Shell-Domain (uid 2000) — die App-Domain
    blockiert `perf_event_open`, daher läuft der Exploit aus der Shell;
  * legt `gl12`, `kernelsu-pipa.ko`, `ksu-setup-app.sh` und, falls SukiSU Nova
    nicht installiert ist, das mitgelieferte `SukiSU.apk` in
    `/data/local/tmp/ghostlock` ab;
  * wartet vor dem Start auf `loadavg <= 3.0` (auf `pipa` bleibt der
    1-Minuten-Mittelwert im Leerlauf wegen D-State-Threads bei etwa 2,2–3,0);
  * prüft das Ergebnis mit `su -c id`.
* Autostart: `BootReceiver` startet bei `BOOT_COMPLETED` den `RunnerService`,
  der bis zu 60 Minuten auf Shizuku und dessen Berechtigung wartet. Fragt
  Shizuku nach der Berechtigung, GhostLock Pipa öffnen und bestätigen.
* Kein `rootd` im APK-Ablauf: `ksu-setup-app.sh` nutzt das reguläre `ksud` und
  startet SukiSU Nova nur, wenn Nutzer 0 entsperrt ist. Das nur für adb gedachte
  Skript `ksu-setup-pipa.sh` legt zusätzlich einen abgekoppelten
  Root-Befehlskanal zum Debuggen an.

## Voraussetzungen

* **Xiaomi Pad 6 (`pipa`)** mit **HyperOS `OS2.0.6.0.UMZRUXM`** (RU), Android
  14, Kernel `4.19.157-perf-g11e56ad66dc9`;
* [Shizuku](https://shizuku.rikka.app/download/) `13.6.0`, über drahtloses
  Debugging gestartet;
* SukiSU Nova `v3.0.0` (`com.sukisu.nova`) — falls nicht installiert, bringt die
  APK `SukiSU.apk` mit und installiert es beim ersten Start;
* adb (oder ein Dateimanager auf dem Tablet) zum Installieren der APK und
  drahtloses Debugging zum Starten von Shizuku.

Die Offsets in `pipa/target_pipa.h` sind an das exakte RU-Firmware-Image
gebunden; sie lassen sich nicht auf den globalen Build oder andere Kernel
übertragen.

## Installation

APK aus den [Releases](https://github.com/emflekw/ghostlock-pipa/releases)
herunterladen oder die Kopie im Repository installieren:

```bash
adb install -r pipa/apk/ghostlock-pipa-1.0.apk
```

## Fertige Pakete

Vorgebaute Dateien liegen in den
[Releases](https://github.com/emflekw/ghostlock-pipa/releases):

* `ghostlock-pipa-1.0.apk` — Android-App (Versionsname `pipa-1.0`,
  Versionscode 1) mit eingebettetem `gl12`, `kernelsu-pipa.ko`,
  `ksu-setup-app.sh` und `SukiSU.apk`;
* `SHA256SUMS` — Prüfsummen der Release-Dateien.

Das Repository enthält außerdem `pipa/apk/ghostlock-pipa-1.0.apk` und das
vorgebaute `pipa/lkm/kernelsu-pipa.ko`.

| Datei | SHA-256 |
| --- | --- |
| `ghostlock-pipa-1.0.apk` | `24d17913f599aabcc8db6f1b5ca5073877beabeb7deee78689b26f36d9922c0a` |
| `kernelsu-pipa.ko` | `ebca8d7be3a728e8da45260567e5ea18521be053aeccf0ec893d213c89888731` |

Die APK ist mit einem Debug-Keystore signiert, nicht mit einem
Play-/Upload-Key.

## Verwendung

1. Shizuku installieren und starten (drahtloses Debugging muss gekoppelt und
   aktiv sein), dann **GhostLock Pipa** Shizuku-Zugriff gewähren.
2. **GhostLock Pipa** öffnen, bei Aufforderung Benachrichtigungen erlauben und
   **«Запустить»** drücken. Der Runner wartet auf Shizuku, legt die Dateien in
   `/data/local/tmp/ghostlock` ab, wartet, bis die Last auf `<= 3.0` fällt, und
   führt aus:

   ```
   gl12 sukisu kernelsu-pipa.ko ksu-setup-app.sh [SukiSU.apk]
   ```
3. Bei Erfolg zeigt SukiSU Nova **Работает** und `su` funktioniert:

   ```bash
   adb shell su -c id
   # uid=0(root) context=u:r:ksu:s0
   ```

4. Ein Neustart entfernt Root und das Modul. Im Kernel überlebt nichts einen
   Neustart.

### Autostart nach dem Neustart

Nach einem Neustart empfängt `BootReceiver` `BOOT_COMPLETED` und startet den
`RunnerService`, der bis zu 60 Minuten auf Shizuku und dessen Berechtigung
wartet. Auf dieser Firmware startet Shizuku nach einem Neustart nicht von
selbst, daher nach jedem Boot einmal **Shizuku → Запустить** öffnen; danach
verbindet GhostLock Pipa den Shell-Dienst, wartet auf niedrige Last und startet
`gl12` ohne weiteren Tipp. Fragt Shizuku nach der Berechtigung, GhostLock Pipa
öffnen und bestätigen.

### Sicherheitsschranken

* **Kein zweiter Lauf nach `leak-start` in einem Boot.** Vor dem Start prüft der
  Runner `/proc/sys/kernel/random/boot_id`, den Stempel
  `/data/local/tmp/ghostlock/last-boot`, `/data/local/tmp/gl12.log` und das
  Sperrverzeichnis `/data/local/tmp/ghostlock/.running`. Enthält das Log
  `leak-start` für den aktuellen Boot, wird jeder weitere Start bis zum Neustart
  abgelehnt. Ist ein früherer Versuch vor `leak-start` gestorben, ist ein
  weiterer Versuch erlaubt.
* **Keine automatischen Wiederholungen bei Fehlern.** Wurde das Modul nicht
  geladen, bittet die App um einen Neustart und versucht es nicht selbst erneut.
* **Lastschwelle `loadavg <= 3.0`.** `pipa` ist nie wirklich idle: longpress,
  `hdcp_2x` und `dp_hcp2p2` halten den 1-Minuten-Mittelwert bei etwa 2,2–3,0.
  Der Runner wartet bis zu 20 Minuten auf sinkende Last und bricht sonst ab.
* **Nur Shizuku-Shell-Domain (uid 2000).** Die App-Domain blockiert
  `perf_event_open`, das `gl12` braucht, daher läuft der Exploit über einen
  Shizuku-`UserService` in der Shell.
* **Kein `rootd` im APK-Ablauf.** `ksu-setup-app.sh` nutzt `ksud` aus SukiSU
  Nova und trägt uid 2000 in die Allowlist ein.
* **Konstruktionsbedingt temporär.** Nach dem Neustart sind Modul und Root weg.
  SukiSU-Dateien (`/data/adb/ksud`, `/data/adb/ksu/bin`),
  `/data/local/tmp/ghostlock` und `/data/local/tmp/gl12.log` können auf dem
  Datenträger bleiben, gewähren ohne geladenes Modul aber kein Root.

## Funktionsweise

```
BootReceiver / «Запустить»-Taste
        │
        ▼
RunnerService (Foreground, wartet bis zu 60 min auf Shizuku)
        │  Shizuku UserService in der Shell (uid 2000)
        ▼
gl12 sukisu <ko> <setup.sh> [SukiSU.apk]   (einmal nach leak-start pro Boot)
        │
        ├─ Perf-Sampling: KASLR-Slide + current
        ├─ Futex-PI-UAF: 8-Byte-Schreibzugriff auf den Kernel
        ├─ selinux_state.enforcing = 0
        ├─ current->cred = &init_cred
        ├─ init_module(kernelsu-pipa.ko)
        └─ ksu-setup-app.sh:
              extrahiert ksud aus SukiSU Nova,
              trägt Shell (uid 2000) in die Allowlist ein,
              startet den Manager, wenn Nutzer 0 entsperrt ist
```

* **Exploit** — `pipa/gl12_pipa.c` ist ein Port von GhostLock auf `pipa`,
  abgeleitet von `tools/alioth/exploit/gl12.c`. Er nutzt `do_ip_setsockopt`, um
  den hängenden Waiter auf dem Kernel-Stack zu überschreiben, löst
  `rb_erase_cached()` in der rtmutex-PI-Kette aus und erhält so den
  8-Byte-Schreibzugriff. Alle Image-Offsets stehen in `pipa/target_pipa.h`,
  zusammen mit Firmware-Hash und Disassembly-Notizen.
* **Kernelmodul** — `pipa/lkm/` baut `kernelsu-pipa.ko` aus SukiSU-Nova v3.0.0
  ohne kbuild: die kheaders des Geräts liefern die generierten Header, und
  4.19-Kompatibilitäts-Shims/-Patches decken den Rest ab. `mod_glue.c` liefert
  die Modul-Metadaten und die vermagic.
* **Android-App** — `RunnerService` erledigt die gesamte langlaufende Arbeit,
  legt die Assets ab, startet `gl12` über einen Shell-`UserService` und prüft das
  Ergebnis mit `moduleLoaded()` und `su -c id`. `BootReceiver` stößt den Runner
  nur bei `BOOT_COMPLETED` an.

### Repository-Struktur

```
pipa/
  gl12, gl12_pipa.c            Exploit-Binary und -Quelle
  target_pipa.h                Offsets und Herkunft für OS2.0.6.0.UMZRUXM
  samptest, samptest.c         Hilfsprogramm für das Perf-Sampling
  stackprobe, stackprobe_pipa.c  schreibgeschützte Sonde für die Stack-Geometrie
  ksu-setup-app.sh             Setup für die APK (ohne rootd)
  ksu-setup-pipa.sh            Setup für das adb-Szenario (rootd, Debugging)
  lkm/                         Build-Skript, 4.19-Kompatibilität, Quellen, vorgebautes .ko
  android/                     Quellen der Android-App und build-apk.sh
  apk/ghostlock-pipa-1.0.apk   vorgebaute APK
kernel.config                  Kernel-Konfiguration des Zielgeräts
NOTICE                         Komponentenliste und Upstream-Lizenzen
LICENSE                        GNU GPL v2
```

## Build

### APK

Die App wird ohne Gradle gebaut. Nötig sind JDK 17, Android-SDK-Build-Tools
(`aapt2`, `d8`, `zipalign`, `apksigner`), ein `android.jar` (API 34) und die
Shizuku-API-13.1.5-Jars (`api`, `provider`, `aidl`, `shared`) sowie
`org.jetbrains:annotations:1.3.0`.

```bash
bash pipa/android/build-apk.sh
```

Standardmäßig nutzt das Skript `.tmp/android-build` für JDK, SDK, Build-Tools,
Plattform und Abhängigkeiten, `.tmp/android-build/debug.keystore` zum Signieren
und `.tmp/apk/SukiSU_Nova_v3.0.0_35000-arm64-v8a-release.apk` für die
mitgelieferte Manager-APK. Pfade lassen sich über `ANDROID_BUILD_DIR`,
`ANDROID_DEPS`, `JAVA_HOME`, `ANDROID_BUILD_TOOLS`, `ANDROID_JAR`,
`KERNELSU_KO` und `SUKISU_APK` überschreiben. Ohne `SUKISU_APK` wird die APK
ohne mitgelieferten Manager gebaut und erwartet, dass SukiSU Nova bereits
installiert ist.

### Kernelmodul

`pipa/lkm/build.sh` baut `kernelsu-pipa.ko` aus den SukiSU-Nova-v3.0.0-Quellen,
den kheaders des Geräts und einem partiellen `aosp-mirror/kernel_common`-Baum
(Branch `deprecated/android-4.19-stable`) neu. Diese Eingaben liegen nicht im
Repository; das vorgebaute Modul schon.

```bash
NDK=/path/to/android-ndk \
SUKISU_SRC=/path/to/SukiSU-Nova \
KH=/path/to/kheaders \
TREE=/path/to/kernel_common \
bash pipa/lkm/build.sh
```

Der Compiler wird mit `-ffile-prefix-map=$ROOT=.` aufgerufen, damit lokale
Build-Pfade nicht in `__FILE__` oder Debug-Infos landen. Nach dem Linken
vergleicht `check-exports.sh` jedes undefinierte Symbol im Modul mit den
Exporten aus einem `/proc/kallsyms`-Dump des Geräts unter
`.tmp/pipa_kallsyms.txt`:

```bash
bash pipa/lkm/check-exports.sh pipa/lkm/kernelsu-pipa.ko .tmp/pipa_kallsyms.txt
```

### Hilfsbinaries

`pipa/gl12`, `pipa/samptest` und `pipa/stackprobe` sind statisch gelinkte
aarch64-Binaries; ihre Quellen liegen daneben. Die vorgebauten Binaries sind
bereits im Repository.

## Portierung auf andere Firmware (KI-gestützt)

Die ausgelieferten Offsets sind an `OS2.0.6.0.UMZRUXM` (RU) gebunden. Um
GhostLock Pipa an einen anderen Firmware-Build desselben **Xiaomi Pad 6
(`pipa`)** anzupassen, müssen Offset-Profil und Stack-Geometrie aus dem
Kernel-Image genau dieses Builds neu hergeleitet und dann auf dem Gerät
verifiziert werden. Das ist Reverse-Engineering: Ein KI-Assistent kann es
beschleunigen, aber keine Verifikation ersetzen, und ein falscher Offset kann
das Tablet in eine Kernel-Panic treiben oder neu starten.

### Was du brauchst

* dein eigenes Xiaomi Pad 6 (`pipa`) mit aktiviertem USB-Debugging, per
  `adb devices` sichtbar;
* Shizuku `13.6.0` (für die schreibgeschützten Sonden);
* das **exakte** OTA-/Boot-Image der auf dem Tablet installierten Firmware
  (gleiche Region und gleicher inkrementeller Build) sowie einen Weg, dessen
  Kernel-`Image` zu extrahieren (etwa `payload-dumper-go` für `payload.bin`);
* das Projekt und einen KI-Assistenten mit Zugriff auf die Dateien: einen
  Coding-Agenten mit Terminal auf dem Rechner oder einen Chat, in den du das
  Repository-Archiv und das Kernel-Image hochlädst.

### Schritte

1. **Firmware identifizieren.** Erfassen, was das Gerät tatsächlich ausführt:

   ```bash
   adb shell 'uname -a; getprop ro.build.display.id; getprop ro.build.version.incremental; getprop ro.product.device'
   ```

   Kernel-Banner und Build-Nummer müssen zum zu analysierenden Image passen;
   kein Image aus einem anderen Build oder einer anderen Region verwenden.

2. **Kernel-Image extrahieren.** Das zu diesen Werten passende OTA
   herunterladen, den Kernel der `boot`-Partition aus `payload.bin` holen und
   bei Bedarf zu einem rohen arm64-`Image` entpacken. SHA-256 und das
   `Linux version ...`-Banner darin prüfen.

3. **Eingaben bereitstellen.** Das Kernel-Image außerhalb von git halten (etwa
   in `.tmp/port/`); optional einen `/proc/kallsyms`-Dump des Geräts ergänzen.
   Hat die KI keinen Terminalzugriff, Projektarchiv zusammen mit dem Image
   hochladen.

4. **Die KI um den Port bitten.** Den folgenden Prompt unverändert einfügen. Er
   verlangt einen neuen Target-Header, eine Belegtabelle mit
   Adressen/Disassembly und ausdrücklich unverifizierte Punkte statt geratener
   Zahlen.

5. **Zuerst schreibgeschützt validieren.** Den Diff prüfen und die
   Hilfsbinaries bauen; `samptest` und `stackprobe` aus der Shizuku-Shell
   (uid 2000) ausführen und KASLR-Slide, `current`-Leak und Stack-Geometrie mit
   den hergeleiteten Konstanten vergleichen. Erst wenn die schreibgeschützten
   Sonden übereinstimmen, sollten die Schreibphasen versucht werden — einmal pro
   Boot, am eigenen Gerät.

### Prompt für den KI-Assistenten

```text
You are a kernel security research assistant helping port the GhostLock Pipa
profile (pipa/target_pipa.h) to a different firmware build of the same
Xiaomi Pad 6 (pipa, SM8250-AC). Work only with the operator's own device and
the exact firmware image matching it. Use the tools available to you (shell,
adb, llvm-objdump, vmlinux-to-elf, Python, repository sources). If an input is
missing, state exactly what is needed; never invent addresses or offsets.

Inputs:
- the repository: pipa/target_pipa.h, pipa/gl12_pipa.c, pipa/samptest.c,
  pipa/stackprobe_pipa.c, pipa/lkm/, the Android app and build scripts;
- the kernel Image from the boot partition of the exact OTA installed on the
  device (decompress to raw arm64 Image if wrapped);
- the device connected over adb, and optionally its /proc/kallsyms dump.

Tasks:
1. Provenance. Read from the device: uname -a, /proc/version,
   ro.build.display.id, ro.build.version.incremental, ro.product.device.
   Compute SHA-256 of the kernel Image and check that its Linux version banner
   matches the device (release, build version and build timestamp). Do not
   reuse the RU OS2.0.6.0.UMZRUXM numbers unless the image matches that build.
2. Symbols. Convert the Image to ELF (vmlinux-to-elf), determine the _text
   base, and compute image-relative offsets (symbol address minus _text) for
   every symbol used by pipa/target_pipa.h: init_task, init_cred,
   sysctl_perf_event_paranoid, selinux_state, randomize_va_space,
   init_thread_union, __arm64_sys_sched_setscheduler, kallsyms_lookup_name and
   __schedule. Show symbol, address, offset and how each was obtained.
3. Layout and stack geometry. From disassembly of this exact Image verify the
   task_struct offsets used by the write chain (cred, prio, pi_lock,
   pi_waiters, pi_blocked_on), the rt_mutex_waiter fields, and the stack depths
   along the futex/rt_mutex and do_ip_setsockopt paths. Recompute WAITER_DEPTH,
   STAMP_DEPTH and STAMP_OFF(f), citing the instructions that prove each value.
4. Implementation. If the build differs, add a new profile
   pipa/target_<build>.h (keep target_pipa.h as the original RU profile), add
   a compile-time selector in gl12_pipa.c and the build scripts, and adjust the
   Android app or documentation only where the build requires it. Keep
   -ffile-prefix-map and the existing module build flow intact.
5. Validation plan. Describe how to validate read-only on the device first:
   build the helper binaries, run samptest and stackprobe in the Shizuku
   shell (uid 2000), and check the KASLR slide, current leak and stack
   geometry against the derived constants before any write stage. Assume a
   wrong offset can cause a kernel panic or reboot; the exploit must never be
   run twice in one boot.
6. Report. Return an evidence table (symbol, address, offset, source),
   disassembly excerpts, the changed files/diff, exact validation commands and
   results, and an explicit list of unverified assumptions. Do not claim the
   port works until the on-device read-only checks pass.
```

## Einschränkungen

* Funktioniert nur auf dem Xiaomi Pad 6 (`pipa`) mit HyperOS
  `OS2.0.6.0.UMZRUXM` (RU) und Kernel `4.19.157-perf-g11e56ad66dc9`. Der
  globale `UMZMIXM`-Build und andere Kernel werden nicht unterstützt.
* Root ist temporär: Ein Neustart entfernt Modul und Root-Zugriff. Es gibt kein
  dauerhaftes Root.
* Der Exploit berührt Kernelspeicher; eine Kernel-Panic oder ein unerwarteter
  Neustart ist möglich.
* Shizuku startet auf dieser Firmware nach einem Neustart nicht automatisch,
  daher muss Shizuku nach jedem Neustart einmal manuell gestartet werden, bevor
  der Autostart fortfahren kann.
* Auf dieser Firmware bleibt die Last im Leerlauf bei etwa 2,2–3,0, nahe der
  Schwelle `3.0`; fällt die Last nicht innerhalb von 20 Minuten, wird der Lauf
  abgebrochen.
* Die APK ist mit einem Debug-Key signiert; eine mit einem anderen Keystore
  gebaute APK lässt sich nicht als In-place-Update installieren.
* `su` kommt von SukiSU Nova aus dem geladenen Modul. Ohne das Modul gewähren
  die übrig gebliebenen Dateien unter `/data/adb` kein Root.

## Getestet auf

* Xiaomi Pad 6 (`pipa`), HyperOS `OS2.0.6.0.UMZRUXM` (RU), Android 14, Kernel
  `4.19.157-perf-g11e56ad66dc9`;
* Shizuku `13.6.0` über drahtloses Debugging;
* SukiSU Nova `v3.0.0` (`versionCode 35000`).

Ergebnis: `kernelsu 421888 1 - Live` in `/proc/modules`, `su -c id` liefert
`uid=0(root) context=u:r:ksu:s0`, und SukiSU Nova zeigt **Работает**. Manueller
Start und Autostart nach dem Neustart wurden verifiziert.

## Deinstallation

```bash
# zuerst neu starten: Root und das geladene Modul verschwinden
adb uninstall cn.yojigen.ghostlock.pipa
```

Abgelegte Dateien unter `/data/local/tmp/ghostlock` und
`/data/local/tmp/gl12.log` können nach dem Neustart aus der Shell entfernt
werden. SukiSU Nova lässt sich wie eine normale App deinstallieren; Dateien
unter `/data/adb` sind ohne geladenes Modul wirkungslos.

## Herkunft und Upstream-Projekte

GhostLock Pipa kombiniert und passt unabhängige Upstream-Projekte an. Die Ableitungslinie des Exploit-Ports ist:

`IonStack/CVE-2026-43499` → `ccp-p/ghostlock-cve-2026-43499-4.19-k40` → `Repobor/ghostlock-cve-2026-43499-4.19-thyme` → `mouyase/ghostlock-cve-2026-43499-4.19-alioth` → `pipa/gl12_pipa.c`

| Upstream-Projekt | Referenz | Rolle in diesem Repository | Lizenz |
| --- | --- | --- | --- |
| IonStack/CVE-2026-43499 | [repository](https://github.com/IonStack/CVE-2026-43499) | Original-PoC für Linux 6.x; Ursprung der Exploit-Technik | Apache-2.0 |
| ccp-p/ghostlock-cve-2026-43499-4.19-k40 | [repository](https://github.com/ccp-p/ghostlock-cve-2026-43499-4.19-k40) | erster Port des Exploits auf Linux 4.19 | Apache-2.0 |
| Repobor/ghostlock-cve-2026-43499-4.19-thyme | [repository](https://github.com/Repobor/ghostlock-cve-2026-43499-4.19-thyme) | Perf-Seitenkanal-Route und SukiSU-Anpassung für 4.19 | GPL-2.0 |
| mouyase/ghostlock-cve-2026-43499-4.19-alioth | [repository](https://github.com/mouyase/ghostlock-cve-2026-43499-4.19-alioth) | direkter Upstream des `pipa`-Exploit-Ports (`tools/alioth/exploit/gl12.c`) | GPL-2.0 |
| SukiSU-Nova/SukiSU-Nova (`v3.0.0`) | [repository](https://github.com/SukiSU-Nova/SukiSU-Nova) | Kernelmodul-Quellen, `ksud` und Manager-APK | GPL-3.0-or-later |
| tiann/KernelSU | [repository](https://github.com/tiann/KernelSU) | Upstream des SukiSU-Kernelteils | GPL-2.0 (kernel portion) |
| aosp-mirror/kernel_common (`deprecated/android-4.19-stable`) | [repository](https://github.com/aosp-mirror/kernel_common) | SELinux-Header für den Neuaufbau des Moduls | GPL-2.0 |
| RikkaApps/Shizuku-API (`13.1.5`) | [repository](https://github.com/RikkaApps/Shizuku-API) | Shizuku-API und `ShizukuProvider` für die Android-App | Apache-2.0 |

Der Ziel-Kernel Linux 4.19.157 und seine Geräte-kheaders stehen unter GPL-2.0; das kombinierte Kernelmodul wird daher unter GPL-2.0 vertrieben, während die SukiSU-Nova-Teile GPL-3.0-or-later behalten. Die vollständige Komponentenliste und Lizenzhinweise stehen in [NOTICE](NOTICE).

## Lizenz

GPL-2.0 — siehe [LICENSE](LICENSE). Komponentenliste, Upstream-Projekte und
deren Lizenzen stehen in [NOTICE](NOTICE).

Dieses Projekt ist weder mit Xiaomi, Qualcomm, Google noch mit den
Upstream-Projekten verbunden, von ihnen unterstützt oder gebilligt.
