# GhostLock Pipa

[English](README.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [Deutsch](README.de.md) · **Français** · [Español](README.es.md) · [Português (Brasil)](README.pt-BR.md) · [Русский](README.ru.md) · [Українська](README.uk.md) · [🤡 Рофлянский](README.rofl.md)

> Fait pour le fun et vibe-codé avec **DeepSeek V4.1 Flash**. À ne pas prendre trop au sérieux 🙂

![vibe coded](https://img.shields.io/badge/vibe--coded-DeepSeek%20V4.1%20Flash-blueviolet)

![License](https://img.shields.io/badge/license-GPL--2.0-blue) ![Android](https://img.shields.io/badge/Android-14-3DDC84?logo=android&logoColor=white) ![Kernel](https://img.shields.io/badge/kernel-4.19.157--perf-informational) ![Device](https://img.shields.io/badge/device-Xiaomi%20Pad%206%20(pipa)-ff6900)

**GhostLock Pipa** obtient un root temporaire sur la **Xiaomi Pad 6 (`pipa`)**
sous HyperOS `OS2.0.6.0.UMZRUXM` (Android 14, noyau
`4.19.157-perf-g11e56ad66dc9`) via **CVE-2026-43499** (GhostLock), sans
déverrouiller le bootloader. Il comprend :

* **une appli en un geste** — installez l'APK, lancez Shizuku, accordez l'accès à
  GhostLock Pipa et appuyez sur **«Запустить»** (Lancer) ;
* **une chaîne d'exploitation** — `gl12` s'exécute dans le domaine shell de
  Shizuku (uid 2000), obtient root dans la mémoire du noyau et charge un module
  noyau SukiSU-Nova compilé pour le noyau 4.19 ;
* **un `su` fonctionnel** — le script d'installation extrait `ksud` de SukiSU
  Nova, ajoute l'uid shell à l'allowlist SukiSU et démarre le gestionnaire ;
* **démarrage automatique après redémarrage** — `BootReceiver` lance le runner
  au premier plan après `BOOT_COMPLETED` et attend Shizuku jusqu'à 60 minutes ;
* **des garde-fous** — l'exploit n'est jamais relancé après `leak-start` dans le
  même boot, le runner attend une charge faible et ne réessaie jamais
  automatiquement après un échec de chargement du module ;
* **rien de permanent** — pas de déverrouillage du bootloader, pas de flash de
  partition, pas de modification de dm-verity. Root et le module chargé
  disparaissent au redémarrage ; les applis utilisateur et leurs données ne sont
  pas modifiées.

> **Uniquement pour votre propre appareil et la recherche en sécurité.**
> L'exploit travaille avec la mémoire du noyau : **un kernel panic et un
> redémarrage sont possibles**. Les offsets ne valent que pour la build exacte
> `OS2.0.6.0.UMZRUXM` (RU). Ne l'exécutez pas sur d'autres builds ou modèles —
> l'image globale `UMZMIXM` diffère sur `__schedule` et `do_ip_setsockopt`.

## Fonctionnalités

* Root temporaire via CVE-2026-43499 — un use-after-free futex-PI dans
  `kernel/locking/rtmutex.c` :
  * l'échantillonnage perf fuit le slide KASLR et `current` ;
  * un `struct rt_mutex_waiter` pendant donne une écriture noyau de 8 octets via
    `rb_erase_cached()` ;
  * l'écriture efface `selinux_state.enforcing` et remplace `current->cred` par
    `&init_cred`.
* Module noyau SukiSU-Nova `kernelsu-pipa.ko` compilé pour `4.19.157-perf` sans
  kbuild, à partir des kheaders de l'appareil et des sources SukiSU-Nova v3.0.0
  avec une petite couche de compatibilité 4.19.
* Application Android minimale (`cn.yojigen.ghostlock.pipa`, minSdk 30,
  targetSdk 34) :
  * `RunnerService` au premier plan avec journal et statut en direct ;
  * `UserService` dans le domaine shell de Shizuku (uid 2000) — le domaine de
    l'appli bloque `perf_event_open`, donc l'exploit tourne depuis le shell ;
  * dépose `gl12`, `kernelsu-pipa.ko`, `ksu-setup-app.sh` et, si SukiSU Nova
    n'est pas installé, le `SukiSU.apk` embarqué dans
    `/data/local/tmp/ghostlock` ;
  * attend `loadavg <= 3.0` avant de lancer (sur `pipa`, la moyenne sur
    1 minute au repos reste autour de 2,2–3,0 à cause des threads en état D) ;
  * vérifie le résultat avec `su -c id`.
* Démarrage auto : `BootReceiver` lance `RunnerService` sur `BOOT_COMPLETED`,
  qui attend Shizuku et sa permission jusqu'à 60 minutes. Si Shizuku demande la
  permission, ouvrez GhostLock Pipa et confirmez.
* Pas de `rootd` dans le flux APK : `ksu-setup-app.sh` utilise le `ksud`
  ordinaire et ne démarre SukiSU Nova que lorsque l'utilisateur 0 est déverrouillé.
  Le script réservé à adb `ksu-setup-pipa.sh` crée en plus un canal de commandes
  root détaché pour le débogage.

## Prérequis

* **Xiaomi Pad 6 (`pipa`)** avec **HyperOS `OS2.0.6.0.UMZRUXM`** (RU), Android
  14, noyau `4.19.157-perf-g11e56ad66dc9` ;
* [Shizuku](https://shizuku.rikka.app/download/) `13.6.0`, lancé via le
  débogage sans fil ;
* SukiSU Nova `v3.0.0` (`com.sukisu.nova`) — s'il n'est pas installé, l'APK
  embarque `SukiSU.apk` et l'installe au premier lancement ;
* adb (ou un gestionnaire de fichiers sur la tablette) pour installer l'APK, et
  le débogage sans fil pour lancer Shizuku.

Les offsets de `pipa/target_pipa.h` sont liés à l'image firmware RU exacte ; ils
ne sont pas portables vers la build globale ni vers d'autres noyaux.

## Installation

Téléchargez l'APK depuis les
[releases](https://github.com/emflekw/ghostlock-pipa/releases) ou installez la
copie du dépôt :

```bash
adb install -r pipa/apk/ghostlock-pipa-1.0.apk
```

## Paquets prêts à l'emploi

Les fichiers précompilés sont disponibles dans les
[releases](https://github.com/emflekw/ghostlock-pipa/releases) :

* `ghostlock-pipa-1.0.apk` — application Android (nom de version `pipa-1.0`,
  code de version 1) avec `gl12`, `kernelsu-pipa.ko`, `ksu-setup-app.sh` et
  `SukiSU.apk` intégrés ;
* `SHA256SUMS` — sommes de contrôle des fichiers de la release.

Le dépôt contient aussi `pipa/apk/ghostlock-pipa-1.0.apk` et le module
précompilé `pipa/lkm/kernelsu-pipa.ko`.

| Fichier | SHA-256 |
| --- | --- |
| `ghostlock-pipa-1.0.apk` | `24d17913f599aabcc8db6f1b5ca5073877beabeb7deee78689b26f36d9922c0a` |
| `kernelsu-pipa.ko` | `ebca8d7be3a728e8da45260567e5ea18521be053aeccf0ec893d213c89888731` |

L'APK est signé avec un keystore de debug, pas avec une clé Play/upload.

## Utilisation

1. Installez et lancez Shizuku (le débogage sans fil doit être appairé et
   actif), puis accordez à **GhostLock Pipa** l'accès Shizuku.
2. Ouvrez **GhostLock Pipa**, autorisez les notifications si demandé et appuyez
   sur **«Запустить»**. Le runner attend Shizuku, dépose les fichiers dans
   `/data/local/tmp/ghostlock`, attend que la charge descende à `<= 3.0` et
   exécute :

   ```
   gl12 sukisu kernelsu-pipa.ko ksu-setup-app.sh [SukiSU.apk]
   ```
3. En cas de succès, SukiSU Nova affiche **Работает** et `su` fonctionne :

   ```bash
   adb shell su -c id
   # uid=0(root) context=u:r:ksu:s0
   ```

4. Redémarrez pour retirer root et le module. Rien ne persiste dans le noyau
   d'un redémarrage à l'autre.

### Démarrage auto après redémarrage

Après un redémarrage, `BootReceiver` reçoit `BOOT_COMPLETED` et lance
`RunnerService`, qui attend Shizuku et sa permission jusqu'à 60 minutes. Sur ce
firmware, Shizuku ne redémarre pas tout seul après un reboot : ouvrez
**Shizuku → Запустить** une fois après chaque boot ; ensuite GhostLock Pipa
connecte le service shell, attend une charge faible et lance `gl12` sans autre
geste. Si Shizuku demande la permission, ouvrez GhostLock Pipa et confirmez.

### Garde-fous

* **Pas de second lancement après `leak-start` dans un boot.** Avant de lancer,
  le runner vérifie `/proc/sys/kernel/random/boot_id`, le tampon
  `/data/local/tmp/ghostlock/last-boot`, `/data/local/tmp/gl12.log` et le
  répertoire de verrou `/data/local/tmp/ghostlock/.running`. Si le journal
  contient `leak-start` pour le boot courant, tout nouveau lancement est refusé
  jusqu'au redémarrage. Si une tentative précédente est morte avant
  `leak-start`, une autre tentative reste autorisée.
* **Aucun nouvel essai automatique en cas d'échec.** Si le module n'est pas
  chargé, l'appli demande un redémarrage et ne réessaie pas d'elle-même.
* **Seuil de charge `loadavg <= 3.0`.** `pipa` n'est jamais vraiment au repos :
  longpress, `hdcp_2x` et `dp_hcp2p2` maintiennent la moyenne sur 1 minute
  autour de 2,2–3,0. Le runner attend jusqu'à 20 minutes que la charge baisse et
  abandonne sinon.
* **Domaine shell Shizuku uniquement (uid 2000).** Le domaine de l'appli bloque
  `perf_event_open`, dont `gl12` a besoin, donc l'exploit passe par un
  `UserService` Shizuku dans le shell.
* **Pas de `rootd` dans le flux APK.** `ksu-setup-app.sh` utilise `ksud` de
  SukiSU Nova et ajoute l'uid 2000 à l'allowlist.
* **Temporaire par conception.** Après redémarrage, le module et root ont
  disparu. Les fichiers SukiSU (`/data/adb/ksud`, `/data/adb/ksu/bin`),
  `/data/local/tmp/ghostlock` et `/data/local/tmp/gl12.log` peuvent rester sur le
  disque, mais sans le module chargé ils n'accordent aucun root.

## Comment ça marche

```
BootReceiver / bouton «Запустить»
        │
        ▼
RunnerService (premier plan, attend Shizuku jusqu'à 60 min)
        │  Shizuku UserService dans le shell (uid 2000)
        ▼
gl12 sukisu <ko> <setup.sh> [SukiSU.apk]   (une fois après leak-start par boot)
        │
        ├─ échantillonnage perf : slide KASLR + current
        ├─ UAF futex PI : écriture noyau de 8 octets
        ├─ selinux_state.enforcing = 0
        ├─ current->cred = &init_cred
        ├─ init_module(kernelsu-pipa.ko)
        └─ ksu-setup-app.sh:
              extrait ksud de SukiSU Nova,
              ajoute le shell (uid 2000) à l'allowlist,
              démarre le gestionnaire quand l'utilisateur 0 est déverrouillé
```

* **Exploit** — `pipa/gl12_pipa.c` est un port de GhostLock vers `pipa`, dérivé
  de `tools/alioth/exploit/gl12.c`. Il utilise `do_ip_setsockopt` pour écraser
  le waiter pendant sur la pile du noyau, déclenche `rb_erase_cached()` dans la
  chaîne PI rtmutex et obtient l'écriture de 8 octets. Tous les offsets d'image
  sont dans `pipa/target_pipa.h`, avec le hash du firmware et les notes de
  désassemblage.
* **Module noyau** — `pipa/lkm/` construit `kernelsu-pipa.ko` depuis les sources
  SukiSU-Nova v3.0.0 sans kbuild : les kheaders de l'appareil fournissent les
  en-têtes générés et des shims/patches de compatibilité 4.19 couvrent le reste.
  `mod_glue.c` fournit les métadonnées du module et la vermagic.
* **Application Android** — `RunnerService` gère tout le travail long, dépose
  les assets, lance `gl12` via un `UserService` shell et vérifie le résultat avec
  `moduleLoaded()` et `su -c id`. `BootReceiver` ne déclenche le runner que sur
  `BOOT_COMPLETED`.

### Organisation du dépôt

```
pipa/
  gl12, gl12_pipa.c            binaire et source de l'exploit
  target_pipa.h                offsets et provenance pour OS2.0.6.0.UMZRUXM
  samptest, samptest.c         outil de test de l'échantillonnage perf
  stackprobe, stackprobe_pipa.c sonde en lecture seule de la géométrie de pile
  ksu-setup-app.sh             installation utilisée par l'APK (sans rootd)
  ksu-setup-pipa.sh            installation pour le scénario adb (rootd, debug)
  lkm/                         script de build, compat 4.19, sources, .ko précompilé
  android/                     sources de l'appli Android et build-apk.sh
  apk/ghostlock-pipa-1.0.apk   APK précompilée
kernel.config                  configuration noyau de l'appareil cible
NOTICE                         inventaire des composants et licences amont
LICENSE                        GNU GPL v2
```

## Compilation

### APK

L'appli se compile sans Gradle. Il faut JDK 17, les build-tools Android
(`aapt2`, `d8`, `zipalign`, `apksigner`), un `android.jar` (API 34) et les jars
Shizuku API 13.1.5 (`api`, `provider`, `aidl`, `shared`) plus
`org.jetbrains:annotations:1.3.0`.

```bash
bash pipa/android/build-apk.sh
```

Par défaut, le script utilise `.tmp/android-build` pour le JDK, le SDK, les
build-tools, la plateforme et les dépendances,
`.tmp/android-build/debug.keystore` pour la signature, et
`.tmp/apk/SukiSU_Nova_v3.0.0_35000-arm64-v8a-release.apk` pour l'APK du
gestionnaire embarqué. Les chemins se remplacent avec `ANDROID_BUILD_DIR`,
`ANDROID_DEPS`, `JAVA_HOME`, `ANDROID_BUILD_TOOLS`, `ANDROID_JAR`,
`KERNELSU_KO` et `SUKISU_APK`. Sans `SUKISU_APK`, l'APK est compilée sans
gestionnaire embarqué et suppose que SukiSU Nova est déjà installé.

### Module noyau

`pipa/lkm/build.sh` reconstruit `kernelsu-pipa.ko` à partir des sources
SukiSU-Nova v3.0.0, des kheaders de l'appareil et d'un arbre partiel
`aosp-mirror/kernel_common` (branche `deprecated/android-4.19-stable`). Ces
entrées ne sont pas livrées dans le dépôt ; le module précompilé l'est.

```bash
NDK=/path/to/android-ndk \
SUKISU_SRC=/path/to/SukiSU-Nova \
KH=/path/to/kheaders \
TREE=/path/to/kernel_common \
bash pipa/lkm/build.sh
```

Le compilateur est appelé avec `-ffile-prefix-map=$ROOT=.` pour que les chemins
locaux n'apparaissent ni dans `__FILE__` ni dans les infos de debug. Après
l'édition de liens, `check-exports.sh` compare chaque symbole indéfini du module
avec les exports d'un dump `/proc/kallsyms` de l'appareil placé dans
`.tmp/pipa_kallsyms.txt` :

```bash
bash pipa/lkm/check-exports.sh pipa/lkm/kernelsu-pipa.ko .tmp/pipa_kallsyms.txt
```

### Binaires auxiliaires

`pipa/gl12`, `pipa/samptest` et `pipa/stackprobe` sont des binaires aarch64
liés statiquement ; leurs sources sont à côté. Les binaires précompilés sont
déjà dans le dépôt.

## Portage vers un autre firmware (assisté par IA)

Les offsets livrés sont liés à `OS2.0.6.0.UMZRUXM` (RU). Pour adapter GhostLock
Pipa à une autre build firmware sur la même **Xiaomi Pad 6 (`pipa`)**, il faut
redériver le profil d'offsets et la géométrie de pile à partir de l'image noyau
de cette build, puis les vérifier sur l'appareil. C'est du reverse engineering :
un assistant IA peut accélérer le travail, mais il ne remplace pas la
vérification, et un mauvais offset peut provoquer un kernel panic ou un
redémarrage de la tablette.

### Ce qu'il faut

* votre propre Xiaomi Pad 6 (`pipa`) avec le débogage USB activé, visible dans
  `adb devices` ;
* Shizuku `13.6.0` en cours d'exécution (pour les sondes en lecture seule) ;
* l'OTA / l'image boot **exacte** du firmware installé sur la tablette (même
  région et même build incrémentale), plus un moyen d'en extraire le noyau
  `Image` (par exemple `payload-dumper-go` pour `payload.bin`) ;
* le projet et un assistant IA ayant accès aux fichiers : un agent de codage
  avec un terminal sur l'ordinateur, ou un chat où vous téléversez l'archive du
  dépôt et l'image noyau.

### Étapes

1. **Identifier le firmware.** Relevez ce que l'appareil exécute réellement :

   ```bash
   adb shell 'uname -a; getprop ro.build.display.id; getprop ro.build.version.incremental; getprop ro.product.device'
   ```

   La bannière du noyau et le numéro de build doivent correspondre à l'image à
   analyser ; n'utilisez pas une image d'une autre build ou région.

2. **Extraire l'image noyau.** Téléchargez l'OTA correspondant à ces valeurs,
   récupérez le noyau de la partition `boot` depuis `payload.bin` et décompressez-
   le en `Image` arm64 brute si nécessaire. Vérifiez son SHA-256 et la bannière
   `Linux version ...` à l'intérieur.

3. **Préparer les entrées.** Gardez l'image noyau hors de git (par exemple dans
   `.tmp/port/`) ; ajoutez éventuellement un dump `/proc/kallsyms` de l'appareil.
   Si l'IA n'a pas de terminal, téléversez l'archive du projet avec l'image.

4. **Demander le port à l'IA.** Collez le prompt ci-dessous tel quel. Il exige un
   nouvel en-tête de cible, un tableau de preuves avec adresses/désassemblage et
   des points explicitement non vérifiés au lieu de chiffres devinés.

5. **Valider d'abord en lecture seule.** Relisez le diff et compilez les binaires
   auxiliaires ; exécutez `samptest` et `stackprobe` depuis le shell Shizuku
   (uid 2000) et comparez le slide KASLR, la fuite de `current` et la géométrie
   de pile avec les constantes dérivées. Ce n'est que si les sondes en lecture
   seule concordent que les étapes d'écriture doivent être tentées, une fois par
   boot, sur votre propre appareil.

### Prompt pour l'assistant IA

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

## Limitations

* Fonctionne uniquement sur la Xiaomi Pad 6 (`pipa`) avec HyperOS
  `OS2.0.6.0.UMZRUXM` (RU) et le noyau `4.19.157-perf-g11e56ad66dc9`. La build
  globale `UMZMIXM` et les autres noyaux ne sont pas pris en charge.
* Root est temporaire : un redémarrage retire le module et l'accès root. Il n'y
  a pas de root persistant.
* L'exploit touche la mémoire du noyau ; un kernel panic ou un redémarrage
  inattendu est possible.
* Shizuku ne démarre pas automatiquement après un redémarrage sur ce firmware ;
  après chaque reboot, Shizuku doit être lancé une fois à la main avant que le
  démarrage auto puisse continuer.
* Sur ce firmware, la charge moyenne au repos reste autour de 2,2–3,0, proche du
  seuil `3.0` ; si la charge ne baisse pas en 20 minutes, l'exécution est
  abandonnée.
* L'APK est signée avec une clé de debug ; une APK compilée avec un autre
  keystore ne s'installera pas comme mise à jour sur place.
* `su` est fourni par SukiSU Nova depuis le module chargé. Sans le module, les
  fichiers restants sous `/data/adb` n'accordent aucun root.

## Testé sur

* Xiaomi Pad 6 (`pipa`), HyperOS `OS2.0.6.0.UMZRUXM` (RU), Android 14, noyau
  `4.19.157-perf-g11e56ad66dc9` ;
* Shizuku `13.6.0` via le débogage sans fil ;
* SukiSU Nova `v3.0.0` (`versionCode 35000`).

Résultat : `kernelsu 421888 1 - Live` dans `/proc/modules`, `su -c id` renvoie
`uid=0(root) context=u:r:ksu:s0`, et SukiSU Nova affiche **Работает**. Le
lancement manuel et le démarrage auto après redémarrage ont été vérifiés.

## Désinstallation

```bash
# redémarrez d'abord : root et le module chargé disparaissent
adb uninstall cn.yojigen.ghostlock.pipa
```

Les fichiers déposés dans `/data/local/tmp/ghostlock` et
`/data/local/tmp/gl12.log` peuvent être supprimés depuis le shell après
redémarrage. SukiSU Nova se désinstalle comme une appli normale ; les fichiers
sous `/data/adb` sont inertes sans le module chargé.

## Provenance et projets amont

GhostLock Pipa combine et adapte des projets amont indépendants. La lignée de dérivation du port de l'exploit est :

`IonStack/CVE-2026-43499` → `ccp-p/ghostlock-cve-2026-43499-4.19-k40` → `Repobor/ghostlock-cve-2026-43499-4.19-thyme` → `mouyase/ghostlock-cve-2026-43499-4.19-alioth` → `pipa/gl12_pipa.c`

| Projet amont | Référence | Rôle dans ce dépôt | Licence |
| --- | --- | --- | --- |
| IonStack/CVE-2026-43499 | [repository](https://github.com/IonStack/CVE-2026-43499) | PoC original pour Linux 6.x ; origine de la technique d'exploitation | Apache-2.0 |
| ccp-p/ghostlock-cve-2026-43499-4.19-k40 | [repository](https://github.com/ccp-p/ghostlock-cve-2026-43499-4.19-k40) | premier port de l'exploit vers Linux 4.19 | Apache-2.0 |
| Repobor/ghostlock-cve-2026-43499-4.19-thyme | [repository](https://github.com/Repobor/ghostlock-cve-2026-43499-4.19-thyme) | voie du canal latéral perf et adaptation SukiSU pour 4.19 | GPL-2.0 |
| mouyase/ghostlock-cve-2026-43499-4.19-alioth | [repository](https://github.com/mouyase/ghostlock-cve-2026-43499-4.19-alioth) | amont direct du port de l'exploit `pipa` (`tools/alioth/exploit/gl12.c`) | GPL-2.0 |
| SukiSU-Nova/SukiSU-Nova (`v3.0.0`) | [repository](https://github.com/SukiSU-Nova/SukiSU-Nova) | sources du module noyau, `ksud` et APK du gestionnaire | GPL-3.0-or-later |
| tiann/KernelSU | [repository](https://github.com/tiann/KernelSU) | amont de la partie noyau de SukiSU | GPL-2.0 (kernel portion) |
| aosp-mirror/kernel_common (`deprecated/android-4.19-stable`) | [repository](https://github.com/aosp-mirror/kernel_common) | en-têtes SELinux utilisés pour recompiler le module | GPL-2.0 |
| RikkaApps/Shizuku-API (`13.1.5`) | [repository](https://github.com/RikkaApps/Shizuku-API) | API Shizuku et `ShizukuProvider` utilisés par l'appli Android | Apache-2.0 |

Le noyau cible Linux 4.19.157 et ses kheaders d'appareil sont sous GPL-2.0 ; le module noyau combiné est donc distribué sous GPL-2.0, tandis que les parties SukiSU-Nova conservent GPL-3.0-or-later. L'inventaire complet des composants et les notes de licence figurent dans [NOTICE](NOTICE).

## Licence

GPL-2.0 — voir [LICENSE](LICENSE). L'inventaire des composants, les projets
amont et leurs licences figurent dans [NOTICE](NOTICE).

Ce projet n'est ni affilié à, ni approuvé par, ni pris en charge par Xiaomi,
Qualcomm, Google ou les projets amont.
