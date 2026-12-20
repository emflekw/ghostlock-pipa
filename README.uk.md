# GhostLock Pipa

[English](README.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Español](README.es.md) · [Português (Brasil)](README.pt-BR.md) · [Русский](README.ru.md) · **Українська** · [🤡 Рофлянский](README.rofl.md)

> Створено заради розваги й навайбкоджено разом із **DeepSeek V4.1 Flash**. Не варто сприймати це надто серйозно 🙂

![vibe coded](https://img.shields.io/badge/vibe--coded-DeepSeek%20V4.1%20Flash-blueviolet)

![License](https://img.shields.io/badge/license-GPL--2.0-blue) ![Android](https://img.shields.io/badge/Android-14-3DDC84?logo=android&logoColor=white) ![Kernel](https://img.shields.io/badge/kernel-4.19.157--perf-informational) ![Device](https://img.shields.io/badge/device-Xiaomi%20Pad%206%20(pipa)-ff6900)

**GhostLock Pipa** дає тимчасовий root на **Xiaomi Pad 6 (`pipa`)** під
HyperOS `OS2.0.6.0.UMZRUXM` (Android 14, ядро
`4.19.157-perf-g11e56ad66dc9`) через **CVE-2026-43499** (GhostLock), без
розблокування завантажувача. У проєкті є:

* **застосунок в одне натискання** — встановіть APK, запустіть Shizuku, надайте
  GhostLock Pipa доступ і натисніть **«Запустить»**;
* **ланцюжок експлойта** — `gl12` працює в shell-домені Shizuku (uid 2000),
  отримує root у пам'яті ядра й завантажує модуль ядра SukiSU-Nova, зібраний
  під 4.19;
* **робочий `su`** — setup-скрипт витягує `ksud` із SukiSU Nova, додає shell
  uid до allowlist SukiSU й запускає менеджер;
* **автозапуск після перезавантаження** — `BootReceiver` за `BOOT_COMPLETED`
  піднімає foreground-сервіс, який чекає на Shizuku до 60 хвилин;
* **запобіжники безпеки** — експлойт не перезапускається після `leak-start` у
  тому ж завантаженні, сервіс чекає на спад навантаження й не повторює запуск
  автоматично після помилки завантаження модуля;
* **нічого постійного** — без розблокування завантажувача, прошивання розділів
  і вимкнення dm-verity. Root і завантажений модуль зникають після
  перезавантаження; користувацькі застосунки та їхні дані не змінюються.

> **Лише для власного пристрою й досліджень безпеки.**
> Експлойт працює з пам'яттю ядра: **можливі kernel panic і перезавантаження**.
> Зміщення розраховані лише для збірки `OS2.0.6.0.UMZRUXM` (RU). Не запускайте
> на інших збірках чи моделях — глобальний образ `UMZMIXM` відрізняється в
> `__schedule` і `do_ip_setsockopt`.

## Можливості

* Тимчасовий root через CVE-2026-43499 — use-after-free у futex-PI у
  `kernel/locking/rtmutex.c`:
  * perf-семплювання розкриває KASLR slide і `current`;
  * «висячий» `struct rt_mutex_waiter` дає 8-байтовий запис у пам'ять ядра через
    `rb_erase_cached()`;
  * запис скидає `selinux_state.enforcing` і замінює `current->cred` на
    `&init_cred`.
* Модуль ядра SukiSU-Nova `kernelsu-pipa.ko` зібрано під `4.19.157-perf` без
  kbuild, із kheaders пристрою та вихідників SukiSU-Nova v3.0.0 із невеликим
  шаром сумісності для 4.19.
* Мінімальний Android-застосунок (`cn.yojigen.ghostlock.pipa`, minSdk 30,
  targetSdk 34):
  * foreground-сервіс `RunnerService` із живим логом і статусом;
  * `UserService` у shell-домені Shizuku (uid 2000) — app-домен блокує
    `perf_event_open`, тому експлойт запускається з shell;
  * викладає `gl12`, `kernelsu-pipa.ko`, `ksu-setup-app.sh` і, якщо SukiSU Nova
    не встановлено, вбудований `SukiSU.apk` у `/data/local/tmp/ghostlock`;
  * чекає на `loadavg <= 3.0` перед запуском (на `pipa` середня за хвилину в
    простої тримається близько 2.2–3.0 через D-потоки);
  * перевіряє результат через `su -c id`.
* Автозапуск: `BootReceiver` за `BOOT_COMPLETED` запускає `RunnerService`, який
  чекає на Shizuku та його дозвіл до 60 хвилин. Якщо Shizuku питає дозвіл,
  відкрийте GhostLock Pipa й підтвердьте.
* Без `rootd` в APK-потоці: `ksu-setup-app.sh` використовує звичайний `ksud` і
  запускає SukiSU Nova лише коли користувач 0 розблокований. Скрипт лише для
  adb `ksu-setup-pipa.sh` додатково створює від'єднаний root-канал команд для
  налагодження.

## Вимоги

* **Xiaomi Pad 6 (`pipa`)** з **HyperOS `OS2.0.6.0.UMZRUXM`** (RU), Android 14,
  ядро `4.19.157-perf-g11e56ad66dc9`;
* [Shizuku](https://shizuku.rikka.app/download/) `13.6.0`, запущений через
  бездротове налагодження;
* SukiSU Nova `v3.0.0` (`com.sukisu.nova`) — якщо не встановлено, APK містить
  `SukiSU.apk` і встановлює його під час першого запуску;
* adb (або файловий менеджер на планшеті) для встановлення APK і бездротове
  налагодження для запуску Shizuku.

Зміщення в `pipa/target_pipa.h` прив'язані до точного образу прошивки RU; вони
не переносяться на глобальну збірку чи інші ядра.

## Встановлення

Завантажте APK із [releases](https://github.com/emflekw/ghostlock-pipa/releases)
або встановіть копію з репозиторію:

```bash
adb install -r pipa/apk/ghostlock-pipa-1.0.apk
```

## Готові пакети

Попередньо зібрані файли доступні в
[releases](https://github.com/emflekw/ghostlock-pipa/releases):

* `ghostlock-pipa-1.0.apk` — Android-застосунок (версія `pipa-1.0`, код версії 1)
  із вбудованими `gl12`, `kernelsu-pipa.ko`, `ksu-setup-app.sh` і `SukiSU.apk`;
* `SHA256SUMS` — контрольні суми файлів релізу.

Репозиторій також містить `pipa/apk/ghostlock-pipa-1.0.apk` і попередньо
зібраний `pipa/lkm/kernelsu-pipa.ko`.

| Файл | SHA-256 |
| --- | --- |
| `ghostlock-pipa-1.0.apk` | `24d17913f599aabcc8db6f1b5ca5073877beabeb7deee78689b26f36d9922c0a` |
| `kernelsu-pipa.ko` | `ebca8d7be3a728e8da45260567e5ea18521be053aeccf0ec893d213c89888731` |

APK підписано debug-keystore, а не ключем Play/upload.

## Використання

1. Встановіть і запустіть Shizuku (бездротове налагодження має бути
   спаровано й активне), потім надайте **GhostLock Pipa** доступ до Shizuku.
2. Відкрийте **GhostLock Pipa**, дозвольте сповіщення, якщо запропонує, і
   натисніть **«Запустить»**. Runner чекає на Shizuku, викладає файли в
   `/data/local/tmp/ghostlock`, чекає, поки навантаження впаде до `<= 3.0`, і
   виконує:

   ```
   gl12 sukisu kernelsu-pipa.ko ksu-setup-app.sh [SukiSU.apk]
   ```
3. У разі успіху SukiSU Nova показує **Работает**, а `su` працює:

   ```bash
   adb shell su -c id
   # uid=0(root) context=u:r:ksu:s0
   ```

4. Перезавантажте пристрій, щоб прибрати root і модуль. У ядрі нічого не
   переживає перезавантаження.

### Автозапуск після перезавантаження

Після перезавантаження `BootReceiver` отримує `BOOT_COMPLETED` і запускає
`RunnerService`, який чекає на Shizuku та його дозвіл до 60 хвилин. На цій
прошивці Shizuku не перезапускається сам після перезавантаження, тому після
кожного boot один раз відкрийте **Shizuku → Запустить**; після цього
GhostLock Pipa під'єднує shell-сервіс, чекає на низьке навантаження й запускає
`gl12` без додаткового натискання. Якщо Shizuku питає дозвіл, відкрийте
GhostLock Pipa й підтвердьте.

### Запобіжники безпеки

* **Жодного другого запуску після `leak-start` в одному boot.** Перед запуском
  runner перевіряє `/proc/sys/kernel/random/boot_id`, штамп
  `/data/local/tmp/ghostlock/last-boot`, `/data/local/tmp/gl12.log` і каталог
  блокування `/data/local/tmp/ghostlock/.running`. Якщо лог містить
  `leak-start` для поточного boot, будь-який подальший запуск відхиляється до
  перезавантаження. Якщо попередня спроба завершилася до `leak-start`, ще одна
  спроба дозволена.
* **Жодних автоматичних повторів при збої.** Якщо модуль не завантажився,
  застосунок просить перезавантаження й не намагається знову сам.
* **Поріг навантаження `loadavg <= 3.0`.** `pipa` ніколи не буває справді
  простоєм: longpress, `hdcp_2x` і `dp_hcp2p2` тримають середню за хвилину
  близько 2.2–3.0. Runner чекає до 20 хвилин на спад навантаження й інакше
  перериває роботу.
* **Лише shell-домен Shizuku (uid 2000).** App-домен блокує `perf_event_open`,
  потрібний `gl12`, тому експлойт працює через Shizuku `UserService` у shell.
* **Без `rootd` в APK-потоці.** `ksu-setup-app.sh` використовує `ksud` із
  SukiSU Nova й додає uid 2000 до allowlist.
* **Тимчасово за задумом.** Після перезавантаження модуль і root зникають. Файли
  SukiSU (`/data/adb/ksud`, `/data/adb/ksu/bin`), `/data/local/tmp/ghostlock` і
  `/data/local/tmp/gl12.log` можуть лишитися на диску, але без завантаженого
  модуля вони не дають root.

## Як це працює

```
BootReceiver / кнопка «Запустить»
        │
        ▼
RunnerService (foreground, чекає на Shizuku до 60 хв)
        │  Shizuku UserService у shell (uid 2000)
        ▼
gl12 sukisu <ko> <setup.sh> [SukiSU.apk]   (один раз після leak-start за boot)
        │
        ├─ perf-семплювання: KASLR slide + current
        ├─ futex PI UAF: 8-байтовий запис у ядро
        ├─ selinux_state.enforcing = 0
        ├─ current->cred = &init_cred
        ├─ init_module(kernelsu-pipa.ko)
        └─ ksu-setup-app.sh:
              витягує ksud із SukiSU Nova,
              додає shell (uid 2000) до allowlist,
              запускає менеджер, коли користувач 0 розблокований
```

* **Експлойт** — `pipa/gl12_pipa.c` є портом GhostLock на `pipa`, похідним від
  `tools/alioth/exploit/gl12.c`. Він використовує `do_ip_setsockopt`, щоб
  перезаписати висячий waiter на стеку ядра, викликає `rb_erase_cached()` у
  rtmutex PI-ланцюжку й отримує 8-байтовий запис. Усі зміщення образу — у
  `pipa/target_pipa.h`, разом із хешем прошивки та нотатками дизасемблювання.
* **Модуль ядра** — `pipa/lkm/` збирає `kernelsu-pipa.ko` із SukiSU-Nova v3.0.0
  без kbuild: kheaders пристрою дають згенеровані заголовки, а shim/патчі
  сумісності 4.19 покривають решту. `mod_glue.c` надає метадані модуля й
  vermagic.
* **Android-застосунок** — `RunnerService` виконує всю тривалу роботу, викладає
  ресурси, запускає `gl12` через shell `UserService` і перевіряє результат
  через `moduleLoaded()` і `su -c id`. `BootReceiver` лише запускає runner за
  `BOOT_COMPLETED`.

### Структура репозиторію

```
pipa/
  gl12, gl12_pipa.c            бінарник і вихідник експлойта
  target_pipa.h                зміщення та походження для OS2.0.6.0.UMZRUXM
  samptest, samptest.c         допоміжний тест perf-семплювання
  stackprobe, stackprobe_pipa.c read-only проба геометрії стека ядра
  ksu-setup-app.sh             setup для APK (без rootd)
  ksu-setup-pipa.sh            setup для adb-сценарію (rootd, налагодження)
  lkm/                         скрипт збірки, сумісність 4.19, вихідники, готовий .ko
  android/                     вихідники Android-застосунку й build-apk.sh
  apk/ghostlock-pipa-1.0.apk   готовий APK
kernel.config                  конфігурація ядра цільового пристрою
NOTICE                         перелік компонентів і ліцензії upstream
LICENSE                        GNU GPL v2
```

## Збірка

### APK

Застосунок збирається без Gradle. Потрібні JDK 17, Android SDK build-tools
(`aapt2`, `d8`, `zipalign`, `apksigner`), `android.jar` (API 34) і JAR-файли
Shizuku API 13.1.5 (`api`, `provider`, `aidl`, `shared`), а також
`org.jetbrains:annotations:1.3.0`.

```bash
bash pipa/android/build-apk.sh
```

За замовчуванням скрипт використовує `.tmp/android-build` для JDK, SDK,
build-tools, платформи й залежностей, `.tmp/android-build/debug.keystore` для
підпису та `.tmp/apk/SukiSU_Nova_v3.0.0_35000-arm64-v8a-release.apk` для
вбудованого менеджера. Шляхи змінюються через `ANDROID_BUILD_DIR`,
`ANDROID_DEPS`, `JAVA_HOME`, `ANDROID_BUILD_TOOLS`, `ANDROID_JAR`, `KERNELSU_KO`
і `SUKISU_APK`. Без `SUKISU_APK` APK збирається без вбудованого менеджера й
очікує, що SukiSU Nova вже встановлено.

### Модуль ядра

`pipa/lkm/build.sh` перезбирає `kernelsu-pipa.ko` із вихідників SukiSU-Nova
v3.0.0, kheaders пристрою та часткового дерева `aosp-mirror/kernel_common`
(гілка `deprecated/android-4.19-stable`). Ці вхідні дані не постачаються в
репозиторії; готовий модуль — так.

```bash
NDK=/path/to/android-ndk \
SUKISU_SRC=/path/to/SukiSU-Nova \
KH=/path/to/kheaders \
TREE=/path/to/kernel_common \
bash pipa/lkm/build.sh
```

Компілятор викликається з `-ffile-prefix-map=$ROOT=.`, щоб локальні шляхи не
потрапляли в `__FILE__` чи debug-інформацію. Після лінкування
`check-exports.sh` порівнює кожен невизначений символ модуля з експортами з
дампу `/proc/kallsyms` пристрою, покладеного в `.tmp/pipa_kallsyms.txt`:

```bash
bash pipa/lkm/check-exports.sh pipa/lkm/kernelsu-pipa.ko .tmp/pipa_kallsyms.txt
```

### Допоміжні бінарники

`pipa/gl12`, `pipa/samptest` і `pipa/stackprobe` — статично скомпоновані
aarch64-бінарники; їхні вихідники поруч. Готові бінарники вже в репозиторії.

## Порти на іншу прошивку (з допомогою AI)

Постачені зміщення прив'язані до `OS2.0.6.0.UMZRUXM` (RU). Щоб адаптувати
GhostLock Pipa до іншої збірки прошивки на тому ж **Xiaomi Pad 6 (`pipa`)**,
потрібно заново вивести профіль зміщень і геометрію стека з образу ядра цієї
збірки, а потім перевірити на пристрої. Це зворотна розробка: AI-асистент може
прискорити роботу, але не замінює перевірку, а хибне зміщення може спричинити
kernel panic або перезавантаження планшета.

### Що потрібно

* власна Xiaomi Pad 6 (`pipa`) з увімкненим USB-налагодженням, видима в
  `adb devices`;
* запущений Shizuku `13.6.0` (для read-only проб);
* **точний** OTA / boot-образ прошивки, встановленої на планшеті (той самий
  регіон і інкрементна збірка), і спосіб видобути його ядро `Image` (наприклад,
  `payload-dumper-go` для `payload.bin`);
* проєкт і AI-асистент із доступом до файлів: coding-агент із терміналом на
  комп'ютері або чат, куди ви завантажите архів репозиторію та образ ядра.

### Кроки

1. **Ідентифікувати прошивку.** Запишіть, що насправді працює на пристрої:

   ```bash
   adb shell 'uname -a; getprop ro.build.display.id; getprop ro.build.version.incremental; getprop ro.product.device'
   ```

   Банер ядра та номер збірки мають збігатися з образом, який ви збираєтеся
   аналізувати; не використовуйте образ з іншої збірки чи регіону.

2. **Видобути образ ядра.** Завантажте OTA, що відповідає цим значенням, дістаньте
   ядро з розділу `boot` із `payload.bin` і за потреби розпакуйте в сирий
   arm64 `Image`. Перевірте його SHA-256 і банер `Linux version ...` усередині.

3. **Підготувати вхідні дані.** Тримайте образ ядра поза git (наприклад, у
   `.tmp/port/`); за бажанням додайте дамп `/proc/kallsyms` з пристрою. Якщо AI
   не має доступу до терміналу, завантажте архів проєкту разом з образом.

4. **Попросити AI виконати порт.** Вставте наведений нижче промпт дослівно. Він
   вимагає новий target-заголовок, таблицю доказів з адресами/дизасемблюванням і
   явно неперевірені пункти замість вгаданих чисел.

5. **Спершу перевірити в read-only режимі.** Перегляньте diff і зберіть допоміжні
   бінарники; запустіть `samptest` і `stackprobe` із shell Shizuku (uid 2000) і
   порівняйте KASLR slide, витік `current` та геометрію стека з виведеними
   константами. Лише якщо read-only проби збігаються, слід пробувати стадії
   запису — один раз за boot, на власному пристрої.

### Промпт для AI-асистента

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

## Обмеження

* Працює лише на Xiaomi Pad 6 (`pipa`) з HyperOS `OS2.0.6.0.UMZRUXM` (RU) і
  ядром `4.19.157-perf-g11e56ad66dc9`. Глобальна збірка `UMZMIXM` та інші ядра
  не підтримуються.
* Root тимчасовий: перезавантаження прибирає модуль і root-доступ. Постійного
  root немає.
* Експлойт торкається пам'яті ядра; можливі kernel panic або неочікуване
  перезавантаження.
* На цій прошивці Shizuku не запускається автоматично після перезавантаження,
  тому після кожного reboot Shizuku потрібно один раз запустити вручну, перш
  ніж автозапуск зможе продовжити.
* На цій прошивці середнє навантаження в простої тримається близько 2.2–3.0,
  поблизу порогу `3.0`; якщо навантаження не спадає за 20 хвилин, запуск
  переривається.
* APK підписано debug-ключем; APK, зібраний з іншим keystore, не встановиться
  як оновлення поверх.
* `su` надає SukiSU Nova із завантаженого модуля. Без модуля залишені файли під
  `/data/adb` не дають root.

## Перевірено на

* Xiaomi Pad 6 (`pipa`), HyperOS `OS2.0.6.0.UMZRUXM` (RU), Android 14, ядро
  `4.19.157-perf-g11e56ad66dc9`;
* Shizuku `13.6.0` через бездротове налагодження;
* SukiSU Nova `v3.0.0` (`versionCode 35000`).

Результат: `kernelsu 421888 1 - Live` у `/proc/modules`, `su -c id` повертає
`uid=0(root) context=u:r:ksu:s0`, а SukiSU Nova показує **Работает**. Перевірено
ручний запуск і автозапуск після перезавантаження.

## Видалення

```bash
# спершу перезавантажте: root і завантажений модуль зникають
adb uninstall cn.yojigen.ghostlock.pipa
```

Файли в `/data/local/tmp/ghostlock` і `/data/local/tmp/gl12.log` можна прибрати
з shell після перезавантаження. SukiSU Nova видаляється як звичайний застосунок;
файли під `/data/adb` інертні без завантаженого модуля.

## Походження та upstream-проєкти

GhostLock Pipa поєднує й адаптує незалежні upstream-проєкти. Лінія походження порту експлойта така:

`IonStack/CVE-2026-43499` → `ccp-p/ghostlock-cve-2026-43499-4.19-k40` → `Repobor/ghostlock-cve-2026-43499-4.19-thyme` → `mouyase/ghostlock-cve-2026-43499-4.19-alioth` → `pipa/gl12_pipa.c`

| Upstream-проєкт | Посилання | Роль у цьому репозиторії | Ліцензія |
| --- | --- | --- | --- |
| IonStack/CVE-2026-43499 | [repository](https://github.com/IonStack/CVE-2026-43499) | оригінальний PoC для Linux 6.x; джерело техніки експлуатації | Apache-2.0 |
| ccp-p/ghostlock-cve-2026-43499-4.19-k40 | [repository](https://github.com/ccp-p/ghostlock-cve-2026-43499-4.19-k40) | перший порт експлойта на Linux 4.19 | Apache-2.0 |
| Repobor/ghostlock-cve-2026-43499-4.19-thyme | [repository](https://github.com/Repobor/ghostlock-cve-2026-43499-4.19-thyme) | маршрут perf-побічного каналу й адаптація SukiSU для 4.19 | GPL-2.0 |
| mouyase/ghostlock-cve-2026-43499-4.19-alioth | [repository](https://github.com/mouyase/ghostlock-cve-2026-43499-4.19-alioth) | безпосередній upstream порту експлойта для `pipa` (`tools/alioth/exploit/gl12.c`) | GPL-2.0 |
| SukiSU-Nova/SukiSU-Nova (`v3.0.0`) | [repository](https://github.com/SukiSU-Nova/SukiSU-Nova) | вихідники модуля ядра, `ksud` і APK менеджера | GPL-3.0-or-later |
| tiann/KernelSU | [repository](https://github.com/tiann/KernelSU) | upstream ядерної частини SukiSU | GPL-2.0 (kernel portion) |
| aosp-mirror/kernel_common (`deprecated/android-4.19-stable`) | [repository](https://github.com/aosp-mirror/kernel_common) | заголовки SELinux для перезбирання модуля | GPL-2.0 |
| RikkaApps/Shizuku-API (`13.1.5`) | [repository](https://github.com/RikkaApps/Shizuku-API) | Shizuku API і `ShizukuProvider` для Android-застосунку | Apache-2.0 |

Цільове ядро Linux 4.19.157 і kheaders пристрою мають ліцензію GPL-2.0; тому скомбінований модуль ядра поширюється під GPL-2.0, тоді як частини SukiSU-Nova зберігають GPL-3.0-or-later. Повний перелік компонентів і нотатки про ліцензії — у [NOTICE](NOTICE).

## Ліцензія

GPL-2.0 — див. [LICENSE](LICENSE). Перелік компонентів, upstream-проєкти та їхні
ліцензії наведено в [NOTICE](NOTICE).

Проєкт не афілійований із Xiaomi, Qualcomm, Google чи upstream-проєктами й не
підтримується ними.
