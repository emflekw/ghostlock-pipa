# GhostLock Pipa

[English](README.md) · [简体中文](README.zh-CN.md) · **繁體中文** · [日本語](README.ja.md) · [한국어](README.ko.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Español](README.es.md) · [Português (Brasil)](README.pt-BR.md) · [Русский](README.ru.md) · [Українська](README.uk.md) · [🤡 Рофлянский](README.rofl.md)

> 為了好玩而製作，由 **DeepSeek V4.1 Flash** 氛圍編程（vibe-coded）而成。別太當真 🙂

![vibe coded](https://img.shields.io/badge/vibe--coded-DeepSeek%20V4.1%20Flash-blueviolet)

![License](https://img.shields.io/badge/license-GPL--2.0-blue) ![Android](https://img.shields.io/badge/Android-14-3DDC84?logo=android&logoColor=white) ![Kernel](https://img.shields.io/badge/kernel-4.19.157--perf-informational) ![Device](https://img.shields.io/badge/device-Xiaomi%20Pad%206%20(pipa)-ff6900)

**GhostLock Pipa** 可在執行 HyperOS `OS2.0.6.0.UMZRUXM`（Android 14，核心
`4.19.157-perf-g11e56ad66dc9`）的 **Xiaomi Pad 6 (`pipa`)** 上，透過
**CVE-2026-43499**（GhostLock）取得臨時 root，無需解鎖 bootloader。它具備：

* **一鍵應用程式** —— 安裝 APK、啟動 Shizuku、授予 GhostLock Pipa
  存取權並按下 **«Запустить»**（執行）；
* **一條漏洞利用鏈** —— `gl12` 在 Shizuku 的 shell 網域（uid 2000）中執行，
  在核心記憶體中取得 root，並載入為 4.19 核心建置的 SukiSU-Nova 核心模組；
* **可用的 `su`** —— 設定指令碼從 SukiSU Nova 擷取 `ksud`，將 shell uid
  加入 SukiSU 允許清單並啟動管理員；
* **重新開機後自動啟動** —— `BootReceiver` 在 `BOOT_COMPLETED` 後啟動前景
  執行器，並等待 Shizuku 最多 60 分鐘；
* **安全閘門** —— 同一次開機中，`leak-start` 之後絕不重新執行漏洞利用；
  執行器會等待低負載，且在模組載入失敗後絕不自動重試；
* **沒有任何永久變更** —— 不解鎖 bootloader、不刷寫分割區、不變更
  dm-verity。Root 與已載入的模組會在重新開機後消失；使用者應用程式及其資料
  不會被修改。

> **僅供您自己的裝置與安全研究使用。**
> 此漏洞利用會操作核心記憶體：**可能發生 kernel panic 與重新開機**。
> 位移量僅適用於特定版本 `OS2.0.6.0.UMZRUXM`（RU）。請勿在其他版本或機型上
> 執行 —— 國際版 `UMZMIXM` 映像在 `__schedule` 與 `do_ip_setsockopt` 上有所
> 不同。

## 功能

* 透過 CVE-2026-43499 取得臨時 root —— `kernel/locking/rtmutex.c` 中的
  futex-PI use-after-free：
  * perf 取樣洩漏 KASLR slide 與 `current`；
  * 懸空的 `struct rt_mutex_waiter` 透過 `rb_erase_cached()` 提供 8 位元組的
    核心寫入；
  * 該寫入會清除 `selinux_state.enforcing`，並將 `current->cred` 替換為
    `&init_cred`。
* 為 `4.19.157-perf` 建置的 SukiSU-Nova 核心模組 `kernelsu-pipa.ko`，不使用
  kbuild，而是從裝置本身的 kheaders 與 SukiSU-Nova v3.0.0 原始碼搭配小型
  4.19 相容層建置。
* 精簡的 Android 應用程式（`cn.yojigen.ghostlock.pipa`，minSdk 30，
  targetSdk 34）：
  * 具備即時日誌與狀態的前景 `RunnerService`；
  * 位於 Shizuku shell 網域（uid 2000）的 `UserService` —— 應用程式網域會封鎖
    `perf_event_open`，因此漏洞利用從 shell 執行；
  * 將 `gl12`、`kernelsu-pipa.ko`、`ksu-setup-app.sh` 以及（若未安裝 SukiSU
    Nova）隨附的 `SukiSU.apk` 暫存至 `/data/local/tmp/ghostlock`；
  * 啟動前等待 `loadavg <= 3.0`（在 `pipa` 上，由於 D 狀態執行緒，閒置時的
    一分鐘平均負載約維持在 2.2–3.0）；
  * 以 `su -c id` 檢查結果。
* 自動啟動：`BootReceiver` 在 `BOOT_COMPLETED` 時啟動 `RunnerService`，後者
  最多等待 Shizuku 及其權限 60 分鐘。若 Shizuku 要求權限，請開啟 GhostLock
  Pipa 並確認。
* APK 流程中沒有 `rootd`：`ksu-setup-app.sh` 使用一般的 `ksud`，並僅在使用者
  0 解鎖時啟動 SukiSU Nova。僅供 adb 使用的指令碼 `ksu-setup-pipa.sh` 另外會
  建立分離的 root 命令通道以進行除錯。

## 系統需求

* 執行 **HyperOS `OS2.0.6.0.UMZRUXM`**（RU）、Android 14、核心
  `4.19.157-perf-g11e56ad66dc9` 的 **Xiaomi Pad 6 (`pipa`)**；
* [Shizuku](https://shizuku.rikka.app/download/) `13.6.0`，透過無線偵錯啟動；
* SukiSU Nova `v3.0.0`（`com.sukisu.nova`）—— 若尚未安裝，APK 會隨附
  `SukiSU.apk` 並在首次執行時安裝它；
* 用於安裝 APK 的 adb（或平板上的檔案管理員），以及用於啟動 Shizuku 的無線
  偵錯。

`pipa/target_pipa.h` 中的位移量繫結於特定的 RU 韌體映像；無法移植到國際版
或其他核心。

## 安裝

從 [releases](https://github.com/emflekw/ghostlock-pipa/releases) 下載 APK，
或安裝儲存庫中的副本：

```bash
adb install -r pipa/apk/ghostlock-pipa-1.0.apk
```

## 現成套件

預先建置的檔案可於
[releases](https://github.com/emflekw/ghostlock-pipa/releases) 取得：

* `ghostlock-pipa-1.0.apk` —— Android 應用程式（版本名稱 `pipa-1.0`，版本
  代碼 1），內嵌 `gl12`、`kernelsu-pipa.ko`、`ksu-setup-app.sh` 與
  `SukiSU.apk`；
* `SHA256SUMS` —— 發行檔案的校驗碼。

儲存庫中亦包含 `pipa/apk/ghostlock-pipa-1.0.apk` 與預先建置的
`pipa/lkm/kernelsu-pipa.ko`。

| 檔案 | SHA-256 |
| --- | --- |
| `ghostlock-pipa-1.0.apk` | `24d17913f599aabcc8db6f1b5ca5073877beabeb7deee78689b26f36d9922c0a` |
| `kernelsu-pipa.ko` | `ebca8d7be3a728e8da45260567e5ea18521be053aeccf0ec893d213c89888731` |

此 APK 以 debug keystore 簽署，而非 Play/上傳金鑰。

## 使用方式

1. 安裝並啟動 Shizuku（無線偵錯必須已配對並執行中），然後授予
   **GhostLock Pipa** Shizuku 存取權。
2. 開啟 **GhostLock Pipa**，若系統提示則允許通知，然後按下
   **«Запустить»**。執行器會等待 Shizuku、將檔案暫存至
   `/data/local/tmp/ghostlock`、等待負載降至 `<= 3.0` 並執行：

   ```
   gl12 sukisu kernelsu-pipa.ko ksu-setup-app.sh [SukiSU.apk]
   ```
3. 成功時 SukiSU Nova 會顯示 **Работает**，且 `su` 可正常運作：

   ```bash
   adb shell su -c id
   # uid=0(root) context=u:r:ksu:s0
   ```

4. 重新開機以移除 root 與模組。核心中不會有任何跨重新開機持久存在的內容。

### 重新開機後自動啟動

重新開機後，`BootReceiver` 會接收 `BOOT_COMPLETED` 並啟動
`RunnerService`，後者最多等待 Shizuku 及其權限 60 分鐘。在此韌體上，Shizuku
不會在重新開機後自行重新啟動，因此每次開機後請手動開啟
**Shizuku → Запустить** 一次；之後 GhostLock Pipa 便會連線 shell 服務、等待
低負載並啟動 `gl12`，無需再次點擊。若 Shizuku 要求權限，請開啟 GhostLock
Pipa 並確認。

### 安全閘門

* **同一次開機中，`leak-start` 之後不得再次執行。** 啟動前，執行器會檢查
  `/proc/sys/kernel/random/boot_id`、`/data/local/tmp/ghostlock/last-boot`
  時間戳記、`/data/local/tmp/gl12.log` 以及
  `/data/local/tmp/ghostlock/.running` 鎖定目錄。若日誌中針對目前開機包含
  `leak-start`，則在重新開機前拒絕任何後續啟動。若先前的嘗試在 `leak-start`
  之前終止，仍允許再次嘗試。
* **失敗時不自動重試。** 若模組未載入，應用程式會要求重新開機，且不會自行
  再次嘗試。
* **負載閾值 `loadavg <= 3.0`。** `pipa` 從未真正閒置：longpress、
  `hdcp_2x` 與 `dp_hcp2p2` 使一分鐘平均負載維持在約 2.2–3.0。執行器最多
  等待負載下降 20 分鐘，否則會中止。
* **僅限 Shizuku shell 網域（uid 2000）。** 應用程式網域會封鎖 `gl12` 所需的
  `perf_event_open`，因此漏洞利用會透過位於 shell 中的 Shizuku `UserService`
  執行。
* **APK 流程中沒有 `rootd`。** `ksu-setup-app.sh` 使用來自 SukiSU Nova 的
  `ksud`，並將 uid 2000 加入允許清單。
* **設計上即為臨時性。** 重新開機後模組與 root 即消失。SukiSU 檔案
  （`/data/adb/ksud`、`/data/adb/ksu/bin`）、`/data/local/tmp/ghostlock`
  與 `/data/local/tmp/gl12.log` 可能仍留在磁碟上，但在未載入模組的情況下
  不會授予 root。

## 運作原理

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

* **漏洞利用** —— `pipa/gl12_pipa.c` 是 GhostLock 移植到 `pipa` 的版本，源自
  `tools/alioth/exploit/gl12.c`。它使用 `do_ip_setsockopt` 覆寫核心堆疊上懸空
  的 waiter，在 rtmutex PI 鏈中觸發 `rb_erase_cached()` 並取得 8 位元組寫入。
  所有映像位移量皆位於 `pipa/target_pipa.h`，並附有韌體雜湊與反組譯註記。
* **核心模組** —— `pipa/lkm/` 在不使用 kbuild 的情況下，從 SukiSU-Nova
  v3.0.0 建置 `kernelsu-pipa.ko`：裝置的 kheaders 提供產生的標頭檔，其餘由
  4.19 相容 shim/修補程式補足。`mod_glue.c` 提供模組中繼資料與 vermagic。
* **Android 應用程式** —— `RunnerService` 負責所有長時間執行的工作、暫存
  資源、透過 shell 的 `UserService` 執行 `gl12`，並以 `moduleLoaded()` 與
  `su -c id` 檢查結果。`BootReceiver` 僅在 `BOOT_COMPLETED` 時觸發執行器。

### 儲存庫結構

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

## 建置

### APK

此應用程式不使用 Gradle 建置。您需要 JDK 17、Android SDK build-tools
（`aapt2`、`d8`、`zipalign`、`apksigner`）、`android.jar`（API 34）以及
Shizuku API 13.1.5 的 jar（`api`、`provider`、`aidl`、`shared`），加上
`org.jetbrains:annotations:1.3.0`。

```bash
bash pipa/android/build-apk.sh
```

預設情況下，指令碼使用 `.tmp/android-build` 作為 JDK、SDK、build-tools、
platform 與相依套件的位置，使用 `.tmp/android-build/debug.keystore` 簽署，
並使用 `.tmp/apk/SukiSU_Nova_v3.0.0_35000-arm64-v8a-release.apk` 作為隨附的
管理員 APK。可透過 `ANDROID_BUILD_DIR`、`ANDROID_DEPS`、`JAVA_HOME`、
`ANDROID_BUILD_TOOLS`、`ANDROID_JAR`、`KERNELSU_KO` 與 `SUKISU_APK` 覆寫
路徑。若未設定 `SUKISU_APK`，建置出的 APK 將不包含隨附的管理員，並預期
SukiSU Nova 已安裝。

### 核心模組

`pipa/lkm/build.sh` 從 SukiSU-Nova v3.0.0 原始碼、裝置 kheaders 與部分
`aosp-mirror/kernel_common` 樹（分支 `deprecated/android-4.19-stable`）重新
建置 `kernelsu-pipa.ko`。這些輸入並未隨儲存庫提供；隨附的是預先建置的模組。

```bash
NDK=/path/to/android-ndk \
SUKISU_SRC=/path/to/SukiSU-Nova \
KH=/path/to/kheaders \
TREE=/path/to/kernel_common \
bash pipa/lkm/build.sh
```

編譯器以 `-ffile-prefix-map=$ROOT=.` 呼叫，因此本機建置路徑不會出現在
`__FILE__` 或除錯資訊中。連結後，`check-exports.sh` 會將模組中每個未定義
符號與裝置 `/proc/kallsyms` 傾印（放置在 `.tmp/pipa_kallsyms.txt`）的匯出
進行比對：

```bash
bash pipa/lkm/check-exports.sh pipa/lkm/kernelsu-pipa.ko .tmp/pipa_kallsyms.txt
```

### 輔助執行檔

`pipa/gl12`、`pipa/samptest` 與 `pipa/stackprobe` 是靜態連結的 aarch64
執行檔；其原始碼位於旁邊。預先建置的執行檔已包含在儲存庫中。

## 移植到其他韌體（AI 輔助）

隨附的位移量繫結於 `OS2.0.6.0.UMZRUXM`（RU）。若要將 GhostLock Pipa 適配到
同一款 **Xiaomi Pad 6 (`pipa`)** 上的其他韌體版本，必須從該版本本身的核心映像
重新推導位移量設定檔與堆疊幾何，然後在裝置上驗證。這是逆向工程工作：AI 助理
可以加速，但無法取代驗證，而錯誤的位移量可能導致平板發生 kernel panic 或重新
開機。

### 您需要準備

* 您自己的 Xiaomi Pad 6 (`pipa`)，已啟用 USB 偵錯、連接至電腦並可在
  `adb devices` 中看到；
* 正在執行的 Shizuku `13.6.0`（供唯讀探測執行檔使用）；
* 平板所安裝韌體的**確切** OTA / boot 映像（相同地區與增量版本），以及用於
  擷取其核心 `Image` 的方法（例如用於 `payload.bin` 的 `payload-dumper-go`）；
* 此專案以及可存取檔案的 AI 助理：具備電腦終端機的編碼代理，或可上傳儲存庫
  封存檔與核心映像的聊天介面。

### 步驟

1. **確認韌體。** 記錄裝置實際執行的內容：

   ```bash
   adb shell 'uname -a; getprop ro.build.display.id; getprop ro.build.version.incremental; getprop ro.product.device'
   ```

   核心 banner 與建置編號必須與您要分析的映像相符；請勿使用其他版本或地區的
   映像。

2. **擷取核心映像。** 下載符合上述值的 OTA，從 `payload.bin` 提取 `boot`
   分割區核心，必要時將其解壓縮為原始 arm64 `Image`。驗證其 SHA-256 以及
   內部 `Linux version ...` banner。

3. **準備輸入。** 將核心映像放在 git 之外（例如 `.tmp/port/`）；可選擇加入
   來自裝置的 `/proc/kallsyms` 傾印。若 AI 沒有終端機存取權，請將專案封存檔
   與映像一起上傳。

4. **要求 AI 推導移植。** 原樣貼上以下提示詞。它會要求新的目標標頭檔、包含
   位址/反組譯的證據表，以及明確標示未驗證的項目，而非猜測的數字。

5. **先進行唯讀驗證。** 檢閱差異並建置輔助執行檔；從 Shizuku shell（uid
   2000）執行 `samptest` 與 `stackprobe`，並將 KASLR slide、`current` 洩漏與
   堆疊幾何和推導出的常數進行比對。只有在唯讀探測結果一致時，才應在您自己的
   裝置上嘗試寫入階段，且每次開機僅一次。

### 給 AI 助理的提示詞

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

## 限制

* 僅適用於執行 HyperOS `OS2.0.6.0.UMZRUXM`（RU）與核心
  `4.19.157-perf-g11e56ad66dc9` 的 Xiaomi Pad 6 (`pipa`)。不支援國際版
  `UMZMIXM` 及其他核心。
* Root 是臨時的：重新開機會移除模組與 root 存取權。沒有持久 root。
* 漏洞利用會操作核心記憶體；可能發生 kernel panic 或非預期的重新開機。
* 在此韌體上，Shizuku 不會在重新開機後自動啟動，因此每次重新開機後必須手動
  啟動 Shizuku 一次，自動啟動才能繼續。
* 在此韌體上，閒置負載平均值維持在約 2.2–3.0，接近 `3.0` 閾值；若負載未在
  20 分鐘內下降，執行會中止。
* APK 以 debug 金鑰簽署；以其他 keystore 建置的 APK 無法作為就地更新
  安裝。
* `su` 由已載入模組的 SukiSU Nova 提供。沒有模組時，`/data/adb` 下的殘留
  檔案不會授予 root。

## 已測試於

* Xiaomi Pad 6 (`pipa`)、HyperOS `OS2.0.6.0.UMZRUXM`（RU）、Android 14、
  核心 `4.19.157-perf-g11e56ad66dc9`；
* 透過無線偵錯的 Shizuku `13.6.0`；
* SukiSU Nova `v3.0.0`（`versionCode 35000`）。

結果：`/proc/modules` 中顯示 `kernelsu 421888 1 - Live`，`su -c id` 傳回
`uid=0(root) context=u:r:ksu:s0`，且 SukiSU Nova 顯示 **Работает**。手動啟動
與重新開機後自動啟動均已驗證。

## 解除安裝

```bash
# reboot first: root and the loaded module disappear
adb uninstall cn.yojigen.ghostlock.pipa
```

重新開機後，可在 shell 中移除 `/data/local/tmp/ghostlock` 下的暫存檔案與
`/data/local/tmp/gl12.log`。SukiSU Nova 可像一般應用程式一樣解除安裝；在未
載入模組的情況下，`/data/adb` 下的檔案不會產生作用。

## 來源與上游專案

GhostLock Pipa 組合並改編了多個獨立的上游專案。漏洞利用移植的衍生譜系如下：

`IonStack/CVE-2026-43499` → `ccp-p/ghostlock-cve-2026-43499-4.19-k40` → `Repobor/ghostlock-cve-2026-43499-4.19-thyme` → `mouyase/ghostlock-cve-2026-43499-4.19-alioth` → `pipa/gl12_pipa.c`

| 上游專案 | 連結 | 在本倉庫中的作用 | 授權條款 |
| --- | --- | --- | --- |
| IonStack/CVE-2026-43499 | [repository](https://github.com/IonStack/CVE-2026-43499) | Linux 6.x 的原始 PoC；利用技術的源頭 | Apache-2.0 |
| ccp-p/ghostlock-cve-2026-43499-4.19-k40 | [repository](https://github.com/ccp-p/ghostlock-cve-2026-43499-4.19-k40) | 漏洞利用向 Linux 4.19 的首次移植 | Apache-2.0 |
| Repobor/ghostlock-cve-2026-43499-4.19-thyme | [repository](https://github.com/Repobor/ghostlock-cve-2026-43499-4.19-thyme) | 4.19 的 perf 側通道路徑與 SukiSU 改編 | GPL-2.0 |
| mouyase/ghostlock-cve-2026-43499-4.19-alioth | [repository](https://github.com/mouyase/ghostlock-cve-2026-43499-4.19-alioth) | `pipa` 漏洞利用移植的直接上游（`tools/alioth/exploit/gl12.c`） | GPL-2.0 |
| SukiSU-Nova/SukiSU-Nova (`v3.0.0`) | [repository](https://github.com/SukiSU-Nova/SukiSU-Nova) | 核心模組原始碼、`ksud` 與管理員 APK | GPL-3.0-or-later |
| tiann/KernelSU | [repository](https://github.com/tiann/KernelSU) | SukiSU 核心部分的上游 | GPL-2.0 (kernel portion) |
| aosp-mirror/kernel_common (`deprecated/android-4.19-stable`) | [repository](https://github.com/aosp-mirror/kernel_common) | 重建模組時使用的 SELinux 標頭檔 | GPL-2.0 |
| RikkaApps/Shizuku-API (`13.1.5`) | [repository](https://github.com/RikkaApps/Shizuku-API) | Android 應用程式使用的 Shizuku API 與 `ShizukuProvider` | Apache-2.0 |

目標 Linux 4.19.157 核心及其裝置 kheaders 採用 GPL-2.0；因此合併後的核心模組以 GPL-2.0 散布，而 SukiSU-Nova 部分保留 GPL-3.0-or-later。完整元件清單與授權說明見 [NOTICE](NOTICE)。

## 授權條款

GPL-2.0 —— 請見 [LICENSE](LICENSE)。元件清單、上游專案及其授權條款列於
[NOTICE](NOTICE)。

此專案與 Xiaomi、Qualcomm、Google 或上游專案無關，亦未獲得其背書或支援。
