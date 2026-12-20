# GhostLock Pipa (рофлянский свиток)

[English](README.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Español](README.es.md) · [Português (Brasil)](README.pt-BR.md) · [Русский](README.ru.md) · [Українська](README.uk.md) · **🤡 Рофлянский**

> Сие творение навайбкожено с **DeepSeek V4.1 Flash** ради потехи и веселия. Не внемли ему с серьёзностью чрезмерною 🙂

![vibe coded](https://img.shields.io/badge/vibe--coded-DeepSeek%20V4.1%20Flash-blueviolet)

![License](https://img.shields.io/badge/license-GPL--2.0-blue) ![Android](https://img.shields.io/badge/Android-14-3DDC84?logo=android&logoColor=white) ![Kernel](https://img.shields.io/badge/kernel-4.19.157--perf-informational) ![Device](https://img.shields.io/badge/device-Xiaomi%20Pad%206%20(pipa)-ff6900)

**GhostLock Pipa** добывает root временный на **Xiaomi Pad 6 (`pipa`)** под
HyperOS `OS2.0.6.0.UMZRUXM` (Android 14, ядро
`4.19.157-perf-g11e56ad66dc9`) чрез **CVE-2026-43499** (GhostLock), не
взламывая загрузчик. В сём свитке узришь:

* **приложение в одно касание** — поставь APK, запусти Shizuku, пожалуй
  GhostLock Pipa доступ и жми **«Запустить»**;
* **цепь эксплойта единую** — `gl12` бежит в shell-домене Shizuku (uid 2000),
  вершит root в памяти ядра и грузит модуль ядра SukiSU-Nova, под ядро 4.19
  собранный;
* **`su` работящий** — setup-скрипт извлекает `ksud` из SukiSU Nova, вписывает
  shell uid в список дозволенных SukiSU и поднимает менеджер;
* **самозапуск после перезагрузки** — `BootReceiver` по `BOOT_COMPLETED`
  поднимает foreground-сервис и ждёт Shizuku до 60 минут;
* **ограды безопасности** — эксплойт после `leak-start` в той же загрузке
  вовек не перезапускается, сервис ждёт спада нагрузки и сам не повторяет
  попытку, коли модуль не загрузился;
* **ничего вечного** — ни разблокировки загрузчика, ни прошивки разделов, ни
  отключения dm-verity. Root и загруженный модуль при перезагрузке сгинут;
  приложения пользовательские и данные их не тронуты.

> **Токмо для своего устройства и исследований безопасности.**
> Эксплойт с памятью ядра возится: **kernel panic и перезагрузка возможны**.
> Смещения даны токмо под точную сборку `OS2.0.6.0.UMZRUXM` (RU). Не запускай
> на иных сборках и моделях — глобальный образ `UMZMIXM` отличается в
> `__schedule` и `do_ip_setsockopt`.

## Заморочки

* Root временный чрез CVE-2026-43499 — use-after-free в futex-PI в
  `kernel/locking/rtmutex.c`:
  * perf-сэмплирование выдаёт KASLR slide и `current`;
  * «висячий» `struct rt_mutex_waiter` даёт запись в память ядра на 8 байт
    чрез `rb_erase_cached()`;
  * запись сия сбрасывает `selinux_state.enforcing` и меняет `current->cred`
    на `&init_cred`.
* Модуль ядра SukiSU-Nova `kernelsu-pipa.ko` собран под `4.19.157-perf` без
  kbuild, из kheaders устройства и исходников SukiSU-Nova v3.0.0 с малым слоем
  совместимости для 4.19.
* Android-приложение малое (`cn.yojigen.ghostlock.pipa`, minSdk 30,
  targetSdk 34):
  * foreground-`RunnerService` с живым логом и статусом;
  * `UserService` в shell-домене Shizuku (uid 2000) — app-домен блокирует
    `perf_event_open`, посему эксплойт бежит из shell;
  * кладёт `gl12`, `kernelsu-pipa.ko`, `ksu-setup-app.sh` и, коли SukiSU Nova
    не установлен, встроенный `SukiSU.apk` в `/data/local/tmp/ghostlock`;
  * ждёт `loadavg <= 3.0` пред запуском (на `pipa` средняя за минуту в простое
    держится около 2.2–3.0 из-за D-потоков);
  * результат проверяет чрез `su -c id`.
* Самозапуск: `BootReceiver` по `BOOT_COMPLETED` запускает `RunnerService`,
  что до 60 минут ждёт Shizuku и дозволения его. Коли Shizuku просит дозволения
  — открой GhostLock Pipa и подтверди.
* Никакого `rootd` в APK-потоке: `ksu-setup-app.sh` использует обычный `ksud`
  и поднимает SukiSU Nova токмо когда пользователь 0 разблокирован. Скрипт
  `ksu-setup-pipa.sh`, токмо для adb, сверх того создаёт отдельный root-канал
  команд для отладки.

## Чего надобно

* **Xiaomi Pad 6 (`pipa`)** с **HyperOS `OS2.0.6.0.UMZRUXM`** (RU), Android 14,
  ядро `4.19.157-perf-g11e56ad66dc9`;
* [Shizuku](https://shizuku.rikka.app/download/) `13.6.0`, запущенный чрез
  беспроводную отладку;
* SukiSU Nova `v3.0.0` (`com.sukisu.nova`) — коли не установлен, APK несёт
  `SukiSU.apk` и ставит его при первом запуске;
* adb (али файловый менеджер на планшете) для установки APK, и беспроводная
  отладка для запуска Shizuku.

Смещения в `pipa/target_pipa.h` привязаны к точному образу прошивки RU; на
глобальную сборку и иные ядра не переносятся.

## Установка

Скачай APK из [releases](https://github.com/emflekw/ghostlock-pipa/releases) али
поставь копию из репозитория:

```bash
adb install -r pipa/apk/ghostlock-pipa-1.0.apk
```

## Готовые харчи

Собранные заранее файлы лежат в
[releases](https://github.com/emflekw/ghostlock-pipa/releases):

* `ghostlock-pipa-1.0.apk` — Android-приложение (имя версии `pipa-1.0`, код
  версии 1) со встроенными `gl12`, `kernelsu-pipa.ko`, `ksu-setup-app.sh` и
  `SukiSU.apk`;
* `SHA256SUMS` — контрольные суммы файлов релиза.

В репозитории же лежат `pipa/apk/ghostlock-pipa-1.0.apk` и собранный
`pipa/lkm/kernelsu-pipa.ko`.

| Файл | SHA-256 |
| --- | --- |
| `ghostlock-pipa-1.0.apk` | `24d17913f599aabcc8db6f1b5ca5073877beabeb7deee78689b26f36d9922c0a` |
| `kernelsu-pipa.ko` | `ebca8d7be3a728e8da45260567e5ea18521be053aeccf0ec893d213c89888731` |

APK подписан debug-keystore, а не ключом Play/upload.

## Как пользоваться

1. Поставь и запусти Shizuku (беспроводная отладка должна быть спарена и
   бодрствовать), затем пожалуй **GhostLock Pipa** доступ к Shizuku.
2. Открой **GhostLock Pipa**, дозволь уведомления, коли спросит, и жми
   **«Запустить»**. Runner ждёт Shizuku, кладёт файлы в
   `/data/local/tmp/ghostlock`, ждёт спада нагрузки до `<= 3.0` и запускает:

   ```
   gl12 sukisu kernelsu-pipa.ko ksu-setup-app.sh [SukiSU.apk]
   ```
3. Коли удача — SukiSU Nova явит **Работает**, и `su` работает:

   ```bash
   adb shell su -c id
   # uid=0(root) context=u:r:ksu:s0
   ```

4. Перезагрузись, дабы сгинули root и модуль. В ядре ничто перезагрузку не
   переживёт.

### Самозапуск после перезагрузки

После перезагрузки `BootReceiver` получает `BOOT_COMPLETED` и запускает
`RunnerService`, что до 60 минут ждёт Shizuku и дозволения его. На сей прошивке
Shizuku сам после перезагрузки не встаёт, посему после каждой загрузки единожды
открой **Shizuku → Запустить**; затем GhostLock Pipa подключит shell-сервис,
дождётся низкой нагрузки и запустит `gl12` без лишнего касания. Коли Shizuku
просит дозволения — открой GhostLock Pipa и подтверди.

### Ограды безопасности

* **Никакого второго запуска после `leak-start` в одной загрузке.** Пред
  запуском runner проверяет `/proc/sys/kernel/random/boot_id`, метку
  `/data/local/tmp/ghostlock/last-boot`, `/data/local/tmp/gl12.log` и каталог
  блокировки `/data/local/tmp/ghostlock/.running`. Коли в логе есть
  `leak-start` для текущей загрузки, любой дальнейший запуск отвергается до
  перезагрузки. Коли прошлая попытка померла до `leak-start`, ещё одна попытка
  дозволена.
* **Никаких самовольных повторов при сбое.** Коли модуль не загрузился,
  приложение просит перезагрузку и само более не пытается.
* **Порог нагрузки `loadavg <= 3.0`.** `pipa` вовек не истинный покойник:
  longpress, `hdcp_2x` и `dp_hcp2p2` держат среднюю за минуту около 2.2–3.0.
  Runner ждёт спада нагрузки до 20 минут, а иначе прерывается.
* **Токмо shell-домен Shizuku (uid 2000).** App-домен блокирует
  `perf_event_open`, что нужен `gl12`, посему эксплойт бежит чрез Shizuku
  `UserService` в shell.
* **Никакого `rootd` в APK-потоке.** `ksu-setup-app.sh` использует `ksud` из
  SukiSU Nova и вписывает uid 2000 в список дозволенных.
* **Временно по замыслу.** После перезагрузки модуль и root сгинут. Файлы
  SukiSU (`/data/adb/ksud`, `/data/adb/ksu/bin`), `/data/local/tmp/ghostlock` и
  `/data/local/tmp/gl12.log` могут остаться на диске, но без загруженного
  модуля root не дают.

## Как сие работает

```
BootReceiver / кнопка «Запустить»
        │
        ▼
RunnerService (foreground, ждёт Shizuku до 60 мин)
        │  Shizuku UserService в shell (uid 2000)
        ▼
gl12 sukisu <ko> <setup.sh> [SukiSU.apk]   (единожды после leak-start за boot)
        │
        ├─ perf-сэмплирование: KASLR slide + current
        ├─ futex PI UAF: запись в ядро на 8 байт
        ├─ selinux_state.enforcing = 0
        ├─ current->cred = &init_cred
        ├─ init_module(kernelsu-pipa.ko)
        └─ ksu-setup-app.sh:
              извлекает ksud из SukiSU Nova,
              вписывает shell (uid 2000) в список дозволенных,
              поднимает менеджер, коли пользователь 0 разблокирован
```

* **Эксплойт** — `pipa/gl12_pipa.c` есть порт GhostLock на `pipa`, от
  `tools/alioth/exploit/gl12.c` ведомый. Он чрез `do_ip_setsockopt` переписывает
  висячий waiter на стеке ядра, дёргает `rb_erase_cached()` в rtmutex PI-цепи и
  получает запись на 8 байт. Все смещения образа — в `pipa/target_pipa.h`, с
  хешем прошивки и заметками дизассемблирования.
* **Модуль ядра** — `pipa/lkm/` собирает `kernelsu-pipa.ko` из SukiSU-Nova
  v3.0.0 без kbuild: kheaders устройства дают сгенерированные заголовки, а
  shim'ы и патчи совместимости 4.19 покрывают остальное. `mod_glue.c` даёт
  метаданные модуля и vermagic.
* **Android-приложение** — `RunnerService` вершит всю долгую работу, кладёт
  ресурсы, запускает `gl12` чрез shell `UserService` и проверяет итог чрез
  `moduleLoaded()` и `su -c id`. `BootReceiver` токмо запускает runner по
  `BOOT_COMPLETED`.

### Устроение репозитория

```
pipa/
  gl12, gl12_pipa.c            бинарник и исходник эксплойта
  target_pipa.h                смещения и происхождение для OS2.0.6.0.UMZRUXM
  samptest, samptest.c         подсобный тест perf-сэмплирования
  stackprobe, stackprobe_pipa.c read-only проба геометрии стека ядра
  ksu-setup-app.sh             setup для APK (без rootd)
  ksu-setup-pipa.sh            setup для adb-сценария (rootd, отладка)
  lkm/                         скрипт сборки, совместимость 4.19, исходники, готовый .ko
  android/                     исходники Android-приложения и build-apk.sh
  apk/ghostlock-pipa-1.0.apk   готовый APK
kernel.config                  конфигурация ядра целевого устройства
NOTICE                         перечень компонентов и лицензии upstream
LICENSE                        GNU GPL v2
```

## Сборка

### APK

Приложение собирается без Gradle. Надобны JDK 17, Android SDK build-tools
(`aapt2`, `d8`, `zipalign`, `apksigner`), `android.jar` (API 34) и JAR-файлы
Shizuku API 13.1.5 (`api`, `provider`, `aidl`, `shared`), а также
`org.jetbrains:annotations:1.3.0`.

```bash
bash pipa/android/build-apk.sh
```

По умолчанию скрипт использует `.tmp/android-build` для JDK, SDK, build-tools,
платформы и зависимостей, `.tmp/android-build/debug.keystore` для подписи и
`.tmp/apk/SukiSU_Nova_v3.0.0_35000-arm64-v8a-release.apk` для встроенного
менеджера. Пути меняются чрез `ANDROID_BUILD_DIR`, `ANDROID_DEPS`, `JAVA_HOME`,
`ANDROID_BUILD_TOOLS`, `ANDROID_JAR`, `KERNELSU_KO` и `SUKISU_APK`. Без
`SUKISU_APK` APK собирается без встроенного менеджера и ждёт, что SukiSU Nova
уже установлен.

### Модуль ядра

`pipa/lkm/build.sh` пересобирает `kernelsu-pipa.ko` из исходников SukiSU-Nova
v3.0.0, kheaders устройства и частичного дерева `aosp-mirror/kernel_common`
(ветка `deprecated/android-4.19-stable`). Сии входы в репозитории не
поставляются; готовый модуль — да.

```bash
NDK=/path/to/android-ndk \
SUKISU_SRC=/path/to/SukiSU-Nova \
KH=/path/to/kheaders \
TREE=/path/to/kernel_common \
bash pipa/lkm/build.sh
```

Компилятор зовётся с `-ffile-prefix-map=$ROOT=.`, дабы локальные пути не
попали в `__FILE__` али debug-инфу. После линковки `check-exports.sh` сверяет
каждый неопределённый символ модуля с экспортами из дампа `/proc/kallsyms`
устройства, положенного в `.tmp/pipa_kallsyms.txt`:

```bash
bash pipa/lkm/check-exports.sh pipa/lkm/kernelsu-pipa.ko .tmp/pipa_kallsyms.txt
```

### Подсобные бинарники

`pipa/gl12`, `pipa/samptest` и `pipa/stackprobe` — статически слинкованные
aarch64-бинарники; исходники их рядом. Готовые бинарники уже в репозитории.

## Перенос на иную прошивку (с помощью ИИ)

Поставленные смещения привязаны к `OS2.0.6.0.UMZRUXM` (RU). Дабы приспособить
GhostLock Pipa к иной сборке прошивки на том же **Xiaomi Pad 6 (`pipa`)**,
надобно заново вывести профиль смещений и геометрию стека из образа ядра сей
сборки, а затем проверить на устройстве. То работа обратного инжиниринга:
ИИ-ассистент может её ускорить, но не заменит проверку, а неверное смещение
может учинить kernel panic али перезагрузку планшета.

### Что надобно

* свой Xiaomi Pad 6 (`pipa`) с включённой USB-отладкой, видимый в
  `adb devices`;
* запущенный Shizuku `13.6.0` (для read-only проб);
* **точный** OTA / boot-образ прошивки, что стоит на планшете (тот же регион и
  инкрементальная сборка), и способ добыть его ядро `Image` (например,
  `payload-dumper-go` для `payload.bin`);
* проект и ИИ-ассистента с доступом к файлам: coding-агента с терминалом на
  компьютере али чат, куда загрузишь архив репозитория и образ ядра.

### Шаги

1. **Опознать прошивку.** Запиши, что устройство воистину исполняет:

   ```bash
   adb shell 'uname -a; getprop ro.build.display.id; getprop ro.build.version.incremental; getprop ro.product.device'
   ```

   Баннер ядра и номер сборки должны совпасть с образом, что будешь
   разбирать; не бери образ из иной сборки али региона.

2. **Извлечь образ ядра.** Скачай OTA, что тем значениям отвечает, достань
   ядро из раздела `boot` из `payload.bin` и, коли надо, распакуй в сырой
   arm64 `Image`. Проверь его SHA-256 и баннер `Linux version ...` внутри.

3. **Приготовить входы.** Держи образ ядра вне git (например, в `.tmp/port/`);
   по желанию добавь дамп `/proc/kallsyms` с устройства. Коли у ИИ нет
   терминала — загрузи архив проекта вместе с образом.

4. **Попросить ИИ о переносе.** Вставь промпт ниже дословно. Он требует новый
   target-заголовок, таблицу доказательств с адресами/дизассемблированием и
   явно непроверенные пункты вместо угаданных чисел.

5. **Сперва проверить read-only.** Прогляди diff и собери подсобные бинарники;
   запусти `samptest` и `stackprobe` из shell Shizuku (uid 2000) и сравни
   KASLR slide, утечку `current` и геометрию стека с выведенными константами.
   Лишь коли read-only пробы сошлись, пробуй стадии записи — единожды за boot,
   на своём устройстве.

### Промпт для ИИ-ассистента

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

## Ограничения

* Работает токмо на Xiaomi Pad 6 (`pipa`) с HyperOS `OS2.0.6.0.UMZRUXM` (RU) и
  ядром `4.19.157-perf-g11e56ad66dc9`. Глобальная сборка `UMZMIXM` и иные ядра
  не поддерживаются.
* Root временный: перезагрузка уносит модуль и доступ root. Вечного root нет.
* Эксплойт трогает память ядра; возможны kernel panic али нечаянная
  перезагрузка.
* На сей прошивке Shizuku сам после перезагрузки не встаёт, посему после
  каждой перезагрузки Shizuku надобно запустить единожды вручную, прежде чем
  самозапуск продолжит.
* На сей прошивке средняя нагрузка в простое держится около 2.2–3.0, близ
  порога `3.0`; коли нагрузка не спадёт за 20 минут — запуск прерывается.
* APK подписан debug-ключом; APK, собранный с иным keystore, поверх не
  встанет.
* `su` даёт SukiSU Nova из загруженного модуля. Без модуля оставшиеся файлы под
  `/data/adb` root не дают.

## Проверено на

* Xiaomi Pad 6 (`pipa`), HyperOS `OS2.0.6.0.UMZRUXM` (RU), Android 14, ядро
  `4.19.157-perf-g11e56ad66dc9`;
* Shizuku `13.6.0` чрез беспроводную отладку;
* SukiSU Nova `v3.0.0` (`versionCode 35000`).

Итог: `kernelsu 421888 1 - Live` в `/proc/modules`, `su -c id` возвращает
`uid=0(root) context=u:r:ksu:s0`, а SukiSU Nova явит **Работает**. Проверены
запуск вручную и самозапуск после перезагрузки.

## Удаление

```bash
# сперва перезагрузись: root и загруженный модуль сгинут
adb uninstall cn.yojigen.ghostlock.pipa
```

Файлы в `/data/local/tmp/ghostlock` и `/data/local/tmp/gl12.log` можно прибрать
из shell после перезагрузки. SukiSU Nova удаляется как обычное приложение;
файлы под `/data/adb` без загруженного модуля безвредны.

## Откуда есть пошло (upstream-проекты)

GhostLock Pipa сочетает и приспосабливает независимые upstream-проекты. Родословная порта эксплойта такова:

`IonStack/CVE-2026-43499` → `ccp-p/ghostlock-cve-2026-43499-4.19-k40` → `Repobor/ghostlock-cve-2026-43499-4.19-thyme` → `mouyase/ghostlock-cve-2026-43499-4.19-alioth` → `pipa/gl12_pipa.c`

| Upstream-проект | Ссылка | Роль в сём репозитории | Лицензия |
| --- | --- | --- | --- |
| IonStack/CVE-2026-43499 | [repository](https://github.com/IonStack/CVE-2026-43499) | исходный PoC для Linux 6.x; корень техники эксплуатации | Apache-2.0 |
| ccp-p/ghostlock-cve-2026-43499-4.19-k40 | [repository](https://github.com/ccp-p/ghostlock-cve-2026-43499-4.19-k40) | первый перенос эксплойта на Linux 4.19 | Apache-2.0 |
| Repobor/ghostlock-cve-2026-43499-4.19-thyme | [repository](https://github.com/Repobor/ghostlock-cve-2026-43499-4.19-thyme) | стезя perf-побочного канала и приспособление SukiSU под 4.19 | GPL-2.0 |
| mouyase/ghostlock-cve-2026-43499-4.19-alioth | [repository](https://github.com/mouyase/ghostlock-cve-2026-43499-4.19-alioth) | непосредственный прародитель порта эксплойта для `pipa` (`tools/alioth/exploit/gl12.c`) | GPL-2.0 |
| SukiSU-Nova/SukiSU-Nova (`v3.0.0`) | [repository](https://github.com/SukiSU-Nova/SukiSU-Nova) | исходники модуля ядра, `ksud` и APK менеджера | GPL-3.0-or-later |
| tiann/KernelSU | [repository](https://github.com/tiann/KernelSU) | прародитель ядерной части SukiSU | GPL-2.0 (kernel portion) |
| aosp-mirror/kernel_common (`deprecated/android-4.19-stable`) | [repository](https://github.com/aosp-mirror/kernel_common) | заголовки SELinux для пересборки модуля | GPL-2.0 |
| RikkaApps/Shizuku-API (`13.1.5`) | [repository](https://github.com/RikkaApps/Shizuku-API) | Shizuku API и `ShizukuProvider` для Android-приложения | Apache-2.0 |

Целевое ядро Linux 4.19.157 и kheaders устройства суть GPL-2.0; посему совокупный модуль ядра раздаётся под GPL-2.0, а части SukiSU-Nova блюдут GPL-3.0-or-later. Полный перечень компонентов и примечания о лицензиях — в [NOTICE](NOTICE).

## Лицензия

GPL-2.0 — см. [LICENSE](LICENSE). Перечень компонентов, upstream-проекты и их
лицензии — в [NOTICE](NOTICE).

Сей проект не аффилирован с Xiaomi, Qualcomm, Google али upstream-проектами и
ими не поддерживается.
