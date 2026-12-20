# GhostLock Pipa

[English](README.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · **Español** · [Português (Brasil)](README.pt-BR.md) · [Русский](README.ru.md) · [Українська](README.uk.md) · [🤡 Рофлянский](README.rofl.md)

> Hecho por diversión y vibe-codeado con **DeepSeek V4.1 Flash**. No te lo tomes demasiado en serio 🙂

![vibe coded](https://img.shields.io/badge/vibe--coded-DeepSeek%20V4.1%20Flash-blueviolet)

![License](https://img.shields.io/badge/license-GPL--2.0-blue) ![Android](https://img.shields.io/badge/Android-14-3DDC84?logo=android&logoColor=white) ![Kernel](https://img.shields.io/badge/kernel-4.19.157--perf-informational) ![Device](https://img.shields.io/badge/device-Xiaomi%20Pad%206%20(pipa)-ff6900)

**GhostLock Pipa** obtiene root temporal en la **Xiaomi Pad 6 (`pipa`)** con
HyperOS `OS2.0.6.0.UMZRUXM` (Android 14, kernel
`4.19.157-perf-g11e56ad66dc9`) mediante **CVE-2026-43499** (GhostLock), sin
desbloquear el bootloader. Incluye:

* **una app de un toque** — instala el APK, inicia Shizuku, concede acceso a
  GhostLock Pipa y pulsa **«Запустить»** (Ejecutar);
* **una cadena de exploit** — `gl12` se ejecuta en el dominio shell de Shizuku
  (uid 2000), obtiene root en la memoria del kernel y carga un módulo de kernel
  SukiSU-Nova compilado para el kernel 4.19;
* **un `su` funcional** — el script de configuración extrae `ksud` de SukiSU
  Nova, añade el uid del shell a la allowlist de SukiSU e inicia el gestor;
* **auto-inicio tras reiniciar** — `BootReceiver` inicia el runner en primer
  plano tras `BOOT_COMPLETED` y espera a Shizuku hasta 60 minutos;
* **barreras de seguridad** — el exploit nunca se vuelve a ejecutar tras
  `leak-start` en el mismo arranque, el runner espera a que baje la carga y no
  reintenta automáticamente si falla la carga del módulo;
* **nada permanente** — sin desbloqueo del bootloader, sin flashear particiones,
  sin cambios en dm-verity. Root y el módulo cargado desaparecen al reiniciar;
  las apps del usuario y sus datos no se modifican.

> **Solo para tu propio dispositivo e investigación de seguridad.**
> El exploit trabaja con memoria del kernel: **pueden producirse un kernel
> panic y un reinicio**. Los offsets son solo para la compilación exacta
> `OS2.0.6.0.UMZRUXM` (RU). No lo ejecutes en otras compilaciones o modelos — la
> imagen global `UMZMIXM` difiere en `__schedule` y `do_ip_setsockopt`.

## Funciones

* Root temporal mediante CVE-2026-43499 — un use-after-free de futex-PI en
  `kernel/locking/rtmutex.c`:
  * el muestreo perf filtra el slide de KASLR y `current`;
  * un `struct rt_mutex_waiter` colgante da una escritura de 8 bytes en el
    kernel mediante `rb_erase_cached()`;
  * la escritura borra `selinux_state.enforcing` y sustituye `current->cred`
    por `&init_cred`.
* Módulo de kernel SukiSU-Nova `kernelsu-pipa.ko` compilado para `4.19.157-perf`
  sin kbuild, a partir de los kheaders del dispositivo y del código de SukiSU-Nova
  v3.0.0 con una pequeña capa de compatibilidad 4.19.
* App Android mínima (`cn.yojigen.ghostlock.pipa`, minSdk 30, targetSdk 34):
  * `RunnerService` en primer plano con registro y estado en vivo;
  * `UserService` en el dominio shell de Shizuku (uid 2000) — el dominio de la
    app bloquea `perf_event_open`, así que el exploit se ejecuta desde el shell;
  * coloca `gl12`, `kernelsu-pipa.ko`, `ksu-setup-app.sh` y, si SukiSU Nova no
    está instalado, el `SukiSU.apk` incluido en
    `/data/local/tmp/ghostlock`;
  * espera a `loadavg <= 3.0` antes de lanzar (en `pipa` la media de 1 minuto en
    reposo se mantiene alrededor de 2,2–3,0 por los hilos en estado D);
  * comprueba el resultado con `su -c id`.
* Auto-inicio: `BootReceiver` inicia `RunnerService` con `BOOT_COMPLETED`, que
  espera a Shizuku y su permiso hasta 60 minutos. Si Shizuku pide permiso, abre
  GhostLock Pipa y confírmalo.
* Sin `rootd` en el flujo del APK: `ksu-setup-app.sh` usa el `ksud` normal e
  inicia SukiSU Nova solo cuando el usuario 0 está desbloqueado. El script solo
  para adb `ksu-setup-pipa.sh` además crea un canal de comandos root
  independiente para depuración.

## Requisitos

* **Xiaomi Pad 6 (`pipa`)** con **HyperOS `OS2.0.6.0.UMZRUXM`** (RU), Android 14,
  kernel `4.19.157-perf-g11e56ad66dc9`;
* [Shizuku](https://shizuku.rikka.app/download/) `13.6.0`, iniciado mediante
  depuración inalámbrica;
* SukiSU Nova `v3.0.0` (`com.sukisu.nova`) — si no está instalado, el APK trae
  `SukiSU.apk` y lo instala en el primer arranque;
* adb (o un gestor de archivos en la tablet) para instalar el APK, y depuración
  inalámbrica para iniciar Shizuku.

Los offsets de `pipa/target_pipa.h` están ligados a la imagen exacta de firmware
RU; no son portables a la compilación global ni a otros kernels.

## Instalación

Descarga el APK desde las
[releases](https://github.com/emflekw/ghostlock-pipa/releases) o instala la copia
del repositorio:

```bash
adb install -r pipa/apk/ghostlock-pipa-1.0.apk
```

## Paquetes listos

Los archivos precompilados están en las
[releases](https://github.com/emflekw/ghostlock-pipa/releases):

* `ghostlock-pipa-1.0.apk` — app Android (nombre de versión `pipa-1.0`, código de
  versión 1) con `gl12`, `kernelsu-pipa.ko`, `ksu-setup-app.sh` y `SukiSU.apk`
  integrados;
* `SHA256SUMS` — sumas de comprobación de los archivos de la release.

El repositorio también contiene `pipa/apk/ghostlock-pipa-1.0.apk` y el módulo
precompilado `pipa/lkm/kernelsu-pipa.ko`.

| Archivo | SHA-256 |
| --- | --- |
| `ghostlock-pipa-1.0.apk` | `24d17913f599aabcc8db6f1b5ca5073877beabeb7deee78689b26f36d9922c0a` |
| `kernelsu-pipa.ko` | `ebca8d7be3a728e8da45260567e5ea18521be053aeccf0ec893d213c89888731` |

El APK está firmado con un keystore de depuración, no con una clave de
Play/subida.

## Uso

1. Instala e inicia Shizuku (la depuración inalámbrica debe estar emparejada y
   activa), luego concede a **GhostLock Pipa** acceso a Shizuku.
2. Abre **GhostLock Pipa**, permite las notificaciones si se solicita y pulsa
   **«Запустить»**. El runner espera a Shizuku, coloca los archivos en
   `/data/local/tmp/ghostlock`, espera a que la carga baje a `<= 3.0` y ejecuta:

   ```
   gl12 sukisu kernelsu-pipa.ko ksu-setup-app.sh [SukiSU.apk]
   ```
3. Si tiene éxito, SukiSU Nova muestra **Работает** y `su` funciona:

   ```bash
   adb shell su -c id
   # uid=0(root) context=u:r:ksu:s0
   ```

4. Reinicia para eliminar root y el módulo. Nada persiste en el kernel entre
   reinicios.

### Auto-inicio tras reiniciar

Tras un reinicio `BootReceiver` recibe `BOOT_COMPLETED` e inicia
`RunnerService`, que espera a Shizuku y su permiso hasta 60 minutos. En este
firmware Shizuku no se reinicia solo tras un reinicio, así que abre
**Shizuku → Запустить** una vez tras cada arranque; después GhostLock Pipa
conecta el servicio shell, espera a que baje la carga y lanza `gl12` sin otro
toque. Si Shizuku pide permiso, abre GhostLock Pipa y confírmalo.

### Barreras de seguridad

* **Sin segunda ejecución tras `leak-start` en un arranque.** Antes de lanzar, el
  runner comprueba `/proc/sys/kernel/random/boot_id`, el sello
  `/data/local/tmp/ghostlock/last-boot`, `/data/local/tmp/gl12.log` y el
  directorio de bloqueo `/data/local/tmp/ghostlock/.running`. Si el registro
  contiene `leak-start` para el arranque actual, se rechaza cualquier lanzamiento
  hasta reiniciar. Si un intento anterior murió antes de `leak-start`, todavía se
  permite otro intento.
* **Sin reintentos automáticos en caso de fallo.** Si el módulo no se cargó, la
  app pide un reinicio y no lo intenta otra vez por sí sola.
* **Umbral de carga `loadavg <= 3.0`.** `pipa` nunca está realmente inactivo:
  longpress, `hdcp_2x` y `dp_hcp2p2` mantienen la media de 1 minuto alrededor de
  2,2–3,0. El runner espera hasta 20 minutos a que baje la carga y aborta si no.
* **Solo dominio shell de Shizuku (uid 2000).** El dominio de la app bloquea
  `perf_event_open`, que `gl12` necesita, así que el exploit se ejecuta mediante
  un `UserService` de Shizuku en el shell.
* **Sin `rootd` en el flujo del APK.** `ksu-setup-app.sh` usa `ksud` de SukiSU
  Nova y añade uid 2000 a la allowlist.
* **Temporal por diseño.** Tras reiniciar, el módulo y root desaparecen. Los
  archivos de SukiSU (`/data/adb/ksud`, `/data/adb/ksu/bin`),
  `/data/local/tmp/ghostlock` y `/data/local/tmp/gl12.log` pueden quedar en disco,
  pero sin el módulo cargado no dan root.

## Cómo funciona

```
BootReceiver / botón «Запустить»
        │
        ▼
RunnerService (primer plano, espera a Shizuku hasta 60 min)
        │  Shizuku UserService en el shell (uid 2000)
        ▼
gl12 sukisu <ko> <setup.sh> [SukiSU.apk]   (una vez tras leak-start por arranque)
        │
        ├─ muestreo perf: slide de KASLR + current
        ├─ UAF de futex PI: escritura de 8 bytes en el kernel
        ├─ selinux_state.enforcing = 0
        ├─ current->cred = &init_cred
        ├─ init_module(kernelsu-pipa.ko)
        └─ ksu-setup-app.sh:
              extrae ksud de SukiSU Nova,
              añade el shell (uid 2000) a la allowlist,
              inicia el gestor cuando el usuario 0 está desbloqueado
```

* **Exploit** — `pipa/gl12_pipa.c` es un port de GhostLock a `pipa`, derivado de
  `tools/alioth/exploit/gl12.c`. Usa `do_ip_setsockopt` para sobrescribir el
  waiter colgante en la pila del kernel, dispara `rb_erase_cached()` en la
  cadena PI de rtmutex y consigue la escritura de 8 bytes. Todos los offsets de
  la imagen están en `pipa/target_pipa.h`, con el hash del firmware y notas de
  desensamblado.
* **Módulo de kernel** — `pipa/lkm/` compila `kernelsu-pipa.ko` desde SukiSU-Nova
  v3.0.0 sin kbuild: los kheaders del dispositivo aportan las cabeceras generadas
  y shims/parches de compatibilidad 4.19 cubren el resto. `mod_glue.c` aporta los
  metadatos del módulo y la vermagic.
* **App Android** — `RunnerService` hace todo el trabajo largo, coloca los
  assets, lanza `gl12` mediante un `UserService` shell y comprueba el resultado
  con `moduleLoaded()` y `su -c id`. `BootReceiver` solo dispara el runner en
  `BOOT_COMPLETED`.

### Estructura del repositorio

```
pipa/
  gl12, gl12_pipa.c            binario y código del exploit
  target_pipa.h                offsets y procedencia para OS2.0.6.0.UMZRUXM
  samptest, samptest.c         herramienta de prueba del muestreo perf
  stackprobe, stackprobe_pipa.c sonda de solo lectura de la geometría de pila
  ksu-setup-app.sh             configuración usada por el APK (sin rootd)
  ksu-setup-pipa.sh            configuración para el escenario adb (rootd, depuración)
  lkm/                         script de compilación, compat 4.19, fuentes, .ko precompilado
  android/                     fuentes de la app Android y build-apk.sh
  apk/ghostlock-pipa-1.0.apk   APK precompilado
kernel.config                  configuración del kernel del dispositivo objetivo
NOTICE                         inventario de componentes y licencias upstream
LICENSE                        GNU GPL v2
```

## Compilación

### APK

La app se compila sin Gradle. Necesitas JDK 17, build-tools de Android SDK
(`aapt2`, `d8`, `zipalign`, `apksigner`), un `android.jar` (API 34) y los jars de
Shizuku API 13.1.5 (`api`, `provider`, `aidl`, `shared`) más
`org.jetbrains:annotations:1.3.0`.

```bash
bash pipa/android/build-apk.sh
```

Por defecto el script usa `.tmp/android-build` para el JDK, SDK, build-tools,
plataforma y dependencias, `.tmp/android-build/debug.keystore` para firmar y
`.tmp/apk/SukiSU_Nova_v3.0.0_35000-arm64-v8a-release.apk` para el APK del gestor
incluido. Sustituye las rutas con `ANDROID_BUILD_DIR`, `ANDROID_DEPS`,
`JAVA_HOME`, `ANDROID_BUILD_TOOLS`, `ANDROID_JAR`, `KERNELSU_KO` y `SUKISU_APK`.
Sin `SUKISU_APK` el APK se compila sin gestor incluido y espera que SukiSU Nova
ya esté instalado.

### Módulo de kernel

`pipa/lkm/build.sh` reconstruye `kernelsu-pipa.ko` desde las fuentes de
SukiSU-Nova v3.0.0, los kheaders del dispositivo y un árbol parcial de
`aosp-mirror/kernel_common` (rama `deprecated/android-4.19-stable`). Estas
entradas no se incluyen en el repositorio; el módulo precompilado sí.

```bash
NDK=/path/to/android-ndk \
SUKISU_SRC=/path/to/SukiSU-Nova \
KH=/path/to/kheaders \
TREE=/path/to/kernel_common \
bash pipa/lkm/build.sh
```

El compilador se invoca con `-ffile-prefix-map=$ROOT=.` para que las rutas
locales no acaben en `__FILE__` ni en la información de depuración. Tras el
enlazado, `check-exports.sh` compara cada símbolo indefinido del módulo con los
exports de un volcado `/proc/kallsyms` del dispositivo colocado en
`.tmp/pipa_kallsyms.txt`:

```bash
bash pipa/lkm/check-exports.sh pipa/lkm/kernelsu-pipa.ko .tmp/pipa_kallsyms.txt
```

### Binarios auxiliares

`pipa/gl12`, `pipa/samptest` y `pipa/stackprobe` son binarios aarch64 enlazados
estáticamente; sus fuentes están al lado. Los binarios precompilados ya están en
el repositorio.

## Portar a otro firmware (asistido por IA)

Los offsets distribuidos están ligados a `OS2.0.6.0.UMZRUXM` (RU). Para adaptar
GhostLock Pipa a otra compilación de firmware en la misma **Xiaomi Pad 6
(`pipa`)**, hay que volver a derivar el perfil de offsets y la geometría de pila
a partir de la imagen de kernel de esa compilación y verificarlos en el
dispositivo. Es trabajo de ingeniería inversa: un asistente de IA puede
acelerarlo, pero no sustituye la verificación, y un offset incorrecto puede
provocar un kernel panic o reiniciar la tablet.

### Qué necesitas

* tu propia Xiaomi Pad 6 (`pipa`) con depuración USB activada, visible en
  `adb devices`;
* Shizuku `13.6.0` en ejecución (para las sondas de solo lectura);
* el OTA / la imagen de boot **exactos** del firmware instalado en la tablet
  (misma región y compilación incremental), y una forma de extraer su kernel
  `Image` (por ejemplo `payload-dumper-go` para `payload.bin`);
* el proyecto y un asistente de IA con acceso a los archivos: un agente de
  programación con terminal en el ordenador, o un chat donde subas el archivo del
  repositorio y la imagen del kernel.

### Pasos

1. **Identificar el firmware.** Anota lo que ejecuta realmente el dispositivo:

   ```bash
   adb shell 'uname -a; getprop ro.build.display.id; getprop ro.build.version.incremental; getprop ro.product.device'
   ```

   El banner del kernel y el número de compilación deben coincidir con la imagen
   que vas a analizar; no uses una imagen de otra compilación o región.

2. **Extraer la imagen del kernel.** Descarga el OTA que coincida con esos
   valores, saca el kernel de la partición `boot` de `payload.bin` y
   descomprímelo a un `Image` arm64 en bruto si hace falta. Verifica su SHA-256 y
   el banner `Linux version ...` que contiene.

3. **Preparar las entradas.** Mantén la imagen del kernel fuera de git (por
   ejemplo en `.tmp/port/`); opcionalmente añade un volcado `/proc/kallsyms` del
   dispositivo. Si la IA no tiene acceso a terminal, sube el archivo del proyecto
   junto con la imagen.

4. **Pedir el port a la IA.** Pega el prompt de abajo tal cual. Pide una nueva
   cabecera de objetivo, una tabla de evidencias con direcciones/desensamblado y
   elementos explícitamente no verificados en lugar de números adivinados.

5. **Validar primero en solo lectura.** Revisa el diff y compila los binarios
   auxiliares; ejecuta `samptest` y `stackprobe` desde el shell de Shizuku
   (uid 2000) y compara el slide de KASLR, la fuga de `current` y la geometría de
   pila con las constantes derivadas. Solo si las sondas de solo lectura coinciden
   deben intentarse las fases de escritura, una vez por arranque, en tu propio
   dispositivo.

### Prompt para el asistente de IA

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

## Limitaciones

* Solo funciona en la Xiaomi Pad 6 (`pipa`) con HyperOS `OS2.0.6.0.UMZRUXM`
  (RU) y kernel `4.19.157-perf-g11e56ad66dc9`. La compilación global `UMZMIXM` y
  otros kernels no son compatibles.
* Root es temporal: un reinicio elimina el módulo y el acceso root. No hay root
  persistente.
* El exploit toca memoria del kernel; es posible un kernel panic o un reinicio
  inesperado.
* Shizuku no se inicia automáticamente tras un reinicio en este firmware, así que
  tras cada reinicio hay que iniciar Shizuku una vez a mano antes de que el
  auto-inicio pueda continuar.
* En este firmware la carga media en reposo se queda alrededor de 2,2–3,0, cerca
  del umbral `3.0`; si la carga no baja en 20 minutos, la ejecución se aborta.
* El APK está firmado con una clave de depuración; un APK compilado con otro
  keystore no se instalará como actualización in situ.
* `su` lo proporciona SukiSU Nova desde el módulo cargado. Sin el módulo, los
  archivos que queden en `/data/adb` no dan root.

## Probado en

* Xiaomi Pad 6 (`pipa`), HyperOS `OS2.0.6.0.UMZRUXM` (RU), Android 14, kernel
  `4.19.157-perf-g11e56ad66dc9`;
* Shizuku `13.6.0` mediante depuración inalámbrica;
* SukiSU Nova `v3.0.0` (`versionCode 35000`).

Resultado: `kernelsu 421888 1 - Live` en `/proc/modules`, `su -c id` devuelve
`uid=0(root) context=u:r:ksu:s0`, y SukiSU Nova muestra **Работает**. Se
verificaron el lanzamiento manual y el auto-inicio tras reiniciar.

## Desinstalación

```bash
# reinicia primero: root y el módulo cargado desaparecen
adb uninstall cn.yojigen.ghostlock.pipa
```

Los archivos colocados en `/data/local/tmp/ghostlock` y
`/data/local/tmp/gl12.log` pueden borrarse desde el shell tras reiniciar. SukiSU
Nova se desinstala como una app normal; los archivos bajo `/data/adb` son
inertes sin el módulo cargado.

## Procedencia y proyectos upstream

GhostLock Pipa combina y adapta proyectos upstream independientes. El linaje de derivación del port del exploit es:

`IonStack/CVE-2026-43499` → `ccp-p/ghostlock-cve-2026-43499-4.19-k40` → `Repobor/ghostlock-cve-2026-43499-4.19-thyme` → `mouyase/ghostlock-cve-2026-43499-4.19-alioth` → `pipa/gl12_pipa.c`

| Proyecto upstream | Referencia | Papel en este repositorio | Licencia |
| --- | --- | --- | --- |
| IonStack/CVE-2026-43499 | [repository](https://github.com/IonStack/CVE-2026-43499) | PoC original para Linux 6.x; origen de la técnica de explotación | Apache-2.0 |
| ccp-p/ghostlock-cve-2026-43499-4.19-k40 | [repository](https://github.com/ccp-p/ghostlock-cve-2026-43499-4.19-k40) | primer port del exploit a Linux 4.19 | Apache-2.0 |
| Repobor/ghostlock-cve-2026-43499-4.19-thyme | [repository](https://github.com/Repobor/ghostlock-cve-2026-43499-4.19-thyme) | ruta del canal lateral perf y adaptación de SukiSU para 4.19 | GPL-2.0 |
| mouyase/ghostlock-cve-2026-43499-4.19-alioth | [repository](https://github.com/mouyase/ghostlock-cve-2026-43499-4.19-alioth) | upstream directo del port del exploit a `pipa` (`tools/alioth/exploit/gl12.c`) | GPL-2.0 |
| SukiSU-Nova/SukiSU-Nova (`v3.0.0`) | [repository](https://github.com/SukiSU-Nova/SukiSU-Nova) | fuentes del módulo de kernel, `ksud` y APK del gestor | GPL-3.0-or-later |
| tiann/KernelSU | [repository](https://github.com/tiann/KernelSU) | upstream de la parte de kernel de SukiSU | GPL-2.0 (kernel portion) |
| aosp-mirror/kernel_common (`deprecated/android-4.19-stable`) | [repository](https://github.com/aosp-mirror/kernel_common) | cabeceras SELinux usadas al reconstruir el módulo | GPL-2.0 |
| RikkaApps/Shizuku-API (`13.1.5`) | [repository](https://github.com/RikkaApps/Shizuku-API) | API de Shizuku y `ShizukuProvider` usados por la app Android | Apache-2.0 |

El kernel objetivo Linux 4.19.157 y sus kheaders del dispositivo son GPL-2.0; por tanto el módulo combinado se distribuye bajo GPL-2.0, mientras que las partes de SukiSU-Nova conservan GPL-3.0-or-later. El inventario completo de componentes y las notas de licencia están en [NOTICE](NOTICE).

## Licencia

GPL-2.0 — ver [LICENSE](LICENSE). El inventario de componentes, los proyectos
upstream y sus licencias están en [NOTICE](NOTICE).

Este proyecto no está afiliado ni respaldado por Xiaomi, Qualcomm, Google ni los
proyectos upstream, ni cuenta con su soporte.
