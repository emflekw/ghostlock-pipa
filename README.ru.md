# GhostLock Pipa

[English](README.md) · **Русский**

> Сделано по приколу и vibe-coded на **DeepSeek V4.1 Flash**.

![vibe coded](https://img.shields.io/badge/vibe--coded-DeepSeek%20V4.1%20Flash-blueviolet)
![License](https://img.shields.io/badge/license-GPL--2.0-blue)
![Android](https://img.shields.io/badge/Android-14-3DDC84?logo=android&logoColor=white)
![Kernel](https://img.shields.io/badge/kernel-4.19.157--perf-informational)
![Device](https://img.shields.io/badge/device-Xiaomi%20Pad%206%20(pipa)-ff6900)

**GhostLock Pipa** даёт временный root на **Xiaomi Pad 6 (`pipa`)** под
HyperOS `OS2.0.6.0.UMZRUXM` (Android 14, ядро
`4.19.157-perf-g11e56ad66dc9`) через **CVE-2026-43499** (GhostLock), без
разблокировки загрузчика. В проекте есть:

* **приложение в одно нажатие** — установите APK, запустите Shizuku, выдайте
  GhostLock Pipa доступ и нажмите **«Запустить»**;
* **цепочка эксплойта** — `gl12` работает в shell-домене Shizuku (uid 2000),
  получает root в памяти ядра и загружает модуль ядра SukiSU-Nova, собранный
  под 4.19;
* **рабочий `su`** — setup-скрипт извлекает `ksud` из SukiSU Nova, добавляет
  shell uid в allowlist SukiSU и запускает менеджер;
* **автозапуск после перезагрузки** — `BootReceiver` по `BOOT_COMPLETED`
  поднимает foreground-сервис, который ждёт Shizuku до 60 минут;
* **гейты безопасности** — эксплойт не перезапускается после `leak-start` в
  той же загрузке, сервис ждёт спада нагрузки и не повторяет запуск
  автоматически при ошибке загрузки модуля;
* **ничего постоянного** — без разблокировки загрузчика, прошивки разделов и
  отключения dm-verity. Root и загруженный модуль исчезают после перезагрузки;
  пользовательские приложения и их данные не изменяются.

> **Только для собственного устройства и исследования.**
> Эксплойт работает с памятью ядра: **возможны kernel panic и перезагрузка**.
> Смещения рассчитаны только на сборку `OS2.0.6.0.UMZRUXM` (RU). Не запускайте
> на других прошивках и моделях — global-образ `UMZMIXM` отличается в
> `__schedule` и `do_ip_setsockopt`.

## Возможности

* Временный root через CVE-2026-43499 — use-after-free в futex-PI в
  `kernel/locking/rtmutex.c`:
  * perf-сэмплирование раскрывает KASLR slide и `current`;
  * «висячий» `struct rt_mutex_waiter` даёт 8-байтовую запись в память ядра
    через `rb_erase_cached()`;
  * запись сбрасывает `selinux_state.enforcing` и заменяет `current->cred` на
    `&init_cred`.
* Модуль ядра SukiSU-Nova `kernelsu-pipa.ko` собран под `4.19.157-perf` без
  kbuild, из kheaders устройства и исходников SukiSU-Nova v3.0.0 с небольшим
  слоем совместимости для 4.19.
* Минимальное Android-приложение (`cn.yojigen.ghostlock.pipa`, minSdk 30,
  targetSdk 34):
  * foreground-сервис `RunnerService` с живым логом и статусом;
  * `UserService` в shell-домене Shizuku (uid 2000) — app-домен блокирует
    `perf_event_open`, поэтому эксплойт запускается из shell;
  * выкладывает `gl12`, `kernelsu-pipa.ko`, `ksu-setup-app.sh` и, если SukiSU
    Nova не установлен, встроенный `SukiSU.apk` в
    `/data/local/tmp/ghostlock`;
  * ждёт `loadavg <= 3.0` перед запуском (на `pipa` средняя нагрузка за минуту
    в простое держится около 2.2–3.0 из-за D-потоков);
  * проверяет результат через `su -c id`.
* Автозапуск: `BootReceiver` по `BOOT_COMPLETED` запускает `RunnerService`,
  который ждёт Shizuku и его разрешение до 60 минут. Если Shizuku запросит
  разрешение, откройте GhostLock Pipa и подтвердите его.
* Без `rootd` в APK-сценарии: `ksu-setup-app.sh` использует штатный `ksud` и
  запускает SukiSU Nova только когда пользователь 0 разблокирован. Скрипт для
  adb `ksu-setup-pipa.sh` дополнительно создаёт отсоединённый root-канал
  команд для отладки.

## Требования

* **Xiaomi Pad 6 (`pipa`)** с **HyperOS `OS2.0.6.0.UMZRUXM`** (RU), Android 14,
  ядро `4.19.157-perf-g11e56ad66dc9`;
* [Shizuku](https://shizuku.rikka.app/download/) `13.6.0`, запущенный через
  беспроводную отладку;
* SukiSU Nova `v3.0.0` (`com.sukisu.nova`) — если менеджер не установлен, APK
  несёт в себе `SukiSU.apk` и ставит его при первом запуске;
* adb (или файловый менеджер на планшете) для установки APK и беспроводная
  отладка для запуска Shizuku.

Смещения в `pipa/target_pipa.h` привязаны к конкретному RU-образу прошивки и не
переносятся на global-сборку или другие ядра.

## Установка

Скачайте APK из [releases](https://github.com/emflekw/ghostlock-pipa/releases)
или установите копию из репозитория:

```bash
adb install -r pipa/apk/ghostlock-pipa-1.0.apk
```

## Готовые сборки

Готовые файлы лежат в
[releases](https://github.com/emflekw/ghostlock-pipa/releases):

* `ghostlock-pipa-1.0.apk` — Android-приложение (version name `pipa-1.0`,
  version code 1) со встроенными `gl12`, `kernelsu-pipa.ko`,
  `ksu-setup-app.sh` и `SukiSU.apk`;
* `SHA256SUMS` — контрольные суммы файлов релиза.

В репозитории также лежат `pipa/apk/ghostlock-pipa-1.0.apk` и собранный
`pipa/lkm/kernelsu-pipa.ko`.

| Файл | SHA-256 |
| --- | --- |
| `ghostlock-pipa-1.0.apk` | `24d17913f599aabcc8db6f1b5ca5073877beabeb7deee78689b26f36d9922c0a` |
| `kernelsu-pipa.ko` | `ebca8d7be3a728e8da45260567e5ea18521be053aeccf0ec893d213c89888731` |

APK подписан debug-хранилищем, а не Play/upload-ключом.

## Использование

1. Установите и запустите Shizuku (беспроводная отладка должна быть сопряжена и
   активна), затем выдайте **GhostLock Pipa** доступ к Shizuku.
2. Откройте **GhostLock Pipa**, при запросе разрешите уведомления и нажмите
   **«Запустить»**. Сервис дождётся Shizuku, выложит файлы в
   `/data/local/tmp/ghostlock`, дождётся нагрузки `<= 3.0` и запустит:

   ```
   gl12 sukisu kernelsu-pipa.ko ksu-setup-app.sh [SukiSU.apk]
   ```
3. После успеха SukiSU Nova показывает **«Работает»**, а `su` доступен:

   ```bash
   adb shell su -c id
   # uid=0(root) gid=0(root) groups=0(root) context=u:r:ksu:s0
   ```

4. Перезагрузка убирает root и модуль. В ядре между перезагрузками ничего не
   сохраняется.

### Автозапуск после перезагрузки

После перезагрузки `BootReceiver` получает `BOOT_COMPLETED` и запускает
`RunnerService`, который до 60 минут ждёт Shizuku и его разрешение. На этой
прошивке Shizuku сам после перезагрузки не стартует, поэтому один раз после
каждой загрузки откройте **Shizuku → Запустить**; дальше GhostLock Pipa сам
подключит shell-сервис, дождётся низкой нагрузки и запустит `gl12` без
нажатия кнопки. Если Shizuku запросит разрешение — откройте GhostLock Pipa и
подтвердите.

### Гейты безопасности

* **Никакого второго запуска после `leak-start` в одной загрузке.** Перед
  запуском проверяются `/proc/sys/kernel/random/boot_id`, штамп
  `/data/local/tmp/ghostlock/last-boot`, `/data/local/tmp/gl12.log` и
  lock-каталог `/data/local/tmp/ghostlock/.running`. Если в логе есть
  `leak-start` для текущей загрузки, запуск отклоняется до перезагрузки. Если
  предыдущая попытка умерла до `leak-start`, повторная попытка разрешена.
* **Без автоповторов при ошибке.** Если модуль не загрузился, приложение
  попросит перезагрузку и само повторять не будет.
* **Порог нагрузки `loadavg <= 3.0`.** `pipa` никогда не бывает полностью
  свободен: longpress, `hdcp_2x` и `dp_hcp2p2` держат среднюю нагрузку за
  минуту около 2.2–3.0. Сервис ждёт до 20 минут и прерывается, если нагрузка
  не спала.
* **Только shell-домен Shizuku (uid 2000).** App-домен блокирует
  `perf_event_open`, который нужен `gl12`, поэтому эксплойт идёт через
  `UserService` Shizuku в shell.
* **Без `rootd` в APK-сценарии.** `ksu-setup-app.sh` использует `ksud` из
  SukiSU Nova и добавляет uid 2000 в allowlist.
* **Временное по замыслу.** После перезагрузки модуля и root нет. Файлы SukiSU
  (`/data/adb/ksud`, `/data/adb/ksu/bin`), `/data/local/tmp/ghostlock` и
  `/data/local/tmp/gl12.log` могут остаться на диске, но без загруженного
  модуля root не дают.

## Как это работает

```
BootReceiver / кнопка «Запустить»
        │
        ▼
RunnerService (foreground, ждёт Shizuku до 60 мин)
        │  Shizuku UserService в shell (uid 2000)
        ▼
gl12 sukisu <ko> <setup.sh> [SukiSU.apk]   (один раз после leak-start за загрузку)
        │
        ├─ perf-сэмплирование: KASLR slide + current
        ├─ futex PI UAF: 8-байтовая запись в ядро
        ├─ selinux_state.enforcing = 0
        ├─ current->cred = &init_cred
        ├─ init_module(kernelsu-pipa.ko)
        └─ ksu-setup-app.sh:
              извлекает ksud из SukiSU Nova,
              добавляет shell (uid 2000) в allowlist,
              запускает менеджер, когда пользователь 0 разблокирован
```

* **Эксплойт** — `pipa/gl12_pipa.c` это порт GhostLock на `pipa`, выведенный
  из `tools/alioth/exploit/gl12.c`. Через `do_ip_setsockopt` он перезаписывает
  «висячий» waiter в стеке ядра, вызывает `rb_erase_cached()` в
  rtmutex-PI-цепочке и получает 8-байтовую запись. Все смещения образа лежат в
  `pipa/target_pipa.h` вместе с хешем прошивки и заметками по дизассемблеру.
* **Модуль ядра** — `pipa/lkm/` собирает `kernelsu-pipa.ko` из исходников
  SukiSU-Nova v3.0.0 без kbuild: kheaders устройства дают сгенерированные
  заголовки, а шимы и патчи совместимости закрывают остальное. `mod_glue.c`
  задаёт метаданные модуля и vermagic.
* **Android-приложение** — `RunnerService` выполняет всю долгую работу,
  раскладывает ассеты, запускает `gl12` через shell-`UserService` и проверяет
  результат через `moduleLoaded()` и `su -c id`. `BootReceiver` только
  запускает сервис по `BOOT_COMPLETED`.

### Состав репозитория

```
pipa/
  gl12, gl12_pipa.c            бинарник эксплойта и исходник
  target_pipa.h                смещения и провенанс для OS2.0.6.0.UMZRUXM
  samptest, samptest.c         тест perf-сэмплирования
  stackprobe, stackprobe_pipa.c read-only проба геометрии стека ядра
  ksu-setup-app.sh             setup для APK (без rootd)
  ksu-setup-pipa.sh            setup для adb-сценария (rootd, отладка)
  lkm/                         сборка модуля, compat для 4.19, исходники, готовый .ko
  android/                     исходники Android-приложения и build-apk.sh
  apk/ghostlock-pipa-1.0.apk   готовый APK
kernel.config                  конфиг целевого ядра
NOTICE                         состав компонентов и лицензии upstream
LICENSE                        GNU GPL v2
```

## Сборка

### APK

Приложение собирается без Gradle. Нужны JDK 17, Android SDK build-tools
(`aapt2`, `d8`, `zipalign`, `apksigner`), `android.jar` (API 34) и jars
Shizuku API 13.1.5 (`api`, `provider`, `aidl`, `shared`) плюс
`org.jetbrains:annotations:1.3.0`.

```bash
bash pipa/android/build-apk.sh
```

По умолчанию скрипт берёт `.tmp/android-build` для JDK, SDK, build-tools,
платформы и зависимостей, `.tmp/android-build/debug.keystore` для подписи и
`.tmp/apk/SukiSU_Nova_v3.0.0_35000-arm64-v8a-release.apk` для встроенного
менеджера. Пути переопределяются переменными `ANDROID_BUILD_DIR`,
`ANDROID_DEPS`, `JAVA_HOME`, `ANDROID_BUILD_TOOLS`, `ANDROID_JAR`,
`KERNELSU_KO` и `SUKISU_APK`. Без `SUKISU_APK` APK соберётся без встроенного
менеджера и будет ожидать уже установленный SukiSU Nova.

### Модуль ядра

`pipa/lkm/build.sh` пересобирает `kernelsu-pipa.ko` из исходников
SukiSU-Nova v3.0.0, kheaders устройства и частичного дерева
`aosp-mirror/kernel_common` (ветка `deprecated/android-4.19-stable`). Эти
входные данные в репозиторий не входят; готовый модуль приложен.

```bash
NDK=/path/to/android-ndk \
SUKISU_SRC=/path/to/SukiSU-Nova \
KH=/path/to/kheaders \
TREE=/path/to/kernel_common \
bash pipa/lkm/build.sh
```

Компилятор вызывается с `-ffile-prefix-map=$ROOT=.`, чтобы локальные пути
сборки не попадали в `__FILE__` и debug-информацию. После линковки
`check-exports.sh` сверяет все undefined-символы модуля с экспортами из дампа
`/proc/kallsyms` устройства, положенного в `.tmp/pipa_kallsyms.txt`:

```bash
bash pipa/lkm/check-exports.sh pipa/lkm/kernelsu-pipa.ko .tmp/pipa_kallsyms.txt
```

### Вспомогательные бинарники

`pipa/gl12`, `pipa/samptest` и `pipa/stackprobe` — статически слинкованные
aarch64-бинарники; исходники лежат рядом. Готовые бинарники уже в репозитории.

## Ограничения

* Работает только на Xiaomi Pad 6 (`pipa`) с HyperOS `OS2.0.6.0.UMZRUXM`
  (RU) и ядром `4.19.157-perf-g11e56ad66dc9`. Global-сборка `UMZMIXM` и другие
  ядра не поддерживаются.
* Root временный: перезагрузка убирает модуль и root. Постоянного root нет.
* Эксплойт работает с памятью ядра; возможны kernel panic или неожиданная
  перезагрузка.
* На этой прошивке Shizuku не стартует сам после перезагрузки, поэтому перед
  каждым автозапуском Shizuku нужно один раз запустить вручную.
* В простое нагрузка на этой прошивке держится около 2.2–3.0 — близко к
  порогу `3.0`; если за 20 минут нагрузка не спала, запуск прерывается.
* APK подписан debug-ключом; APK, собранный с другим хранилищем, не встанет
  как обновление поверх.
* `su` даёт SukiSU Nova из загруженного модуля. Без модуля оставшиеся файлы в
  `/data/adb` root не дают.

## Проверено на

* Xiaomi Pad 6 (`pipa`), HyperOS `OS2.0.6.0.UMZRUXM` (RU), Android 14, ядро
  `4.19.157-perf-g11e56ad66dc9`;
* Shizuku `13.6.0` через беспроводную отладку;
* SukiSU Nova `v3.0.0` (`versionCode 35000`).

Результат: `kernelsu 421888 1 - Live` в `/proc/modules`, `su -c id` возвращает
`uid=0(root) context=u:r:ksu:s0`, SukiSU Nova показывает **«Работает»**.
Ручной запуск и автозапуск после перезагрузки проверены.

## Удаление

```bash
# сначала перезагрузите планшет: root и загруженный модуль исчезнут
adb uninstall cn.yojigen.ghostlock.pipa
```

Временные файлы в `/data/local/tmp/ghostlock` и `/data/local/tmp/gl12.log`
можно удалить из shell после перезагрузки. SukiSU Nova удаляется как обычное
приложение; файлы в `/data/adb` без загруженного модуля не действуют.

## Лицензия и провенанс

GPL-2.0 — см. [LICENSE](LICENSE). Состав компонентов, upstream-проекты и их
лицензии перечислены в [NOTICE](NOTICE).

Проект не аффилирован с Xiaomi, Qualcomm, Google или upstream-проектами и не
поддерживается ими.
