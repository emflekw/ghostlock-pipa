# GhostLock Pipa

[English](README.md) · **简体中文** · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Español](README.es.md) · [Português (Brasil)](README.pt-BR.md) · [Русский](README.ru.md) · [Українська](README.uk.md) · [🤡 Рофлянский](README.rofl.md)

> 纯属娱乐，由 **DeepSeek V4.1 Flash** 氛围编程（vibe-coded）而成。别太当真 🙂

![vibe coded](https://img.shields.io/badge/vibe--coded-DeepSeek%20V4.1%20Flash-blueviolet)

![License](https://img.shields.io/badge/license-GPL--2.0-blue) ![Android](https://img.shields.io/badge/Android-14-3DDC84?logo=android&logoColor=white) ![Kernel](https://img.shields.io/badge/kernel-4.19.157--perf-informational) ![Device](https://img.shields.io/badge/device-Xiaomi%20Pad%206%20(pipa)-ff6900)

**GhostLock Pipa** 可在运行 HyperOS `OS2.0.6.0.UMZRUXM`（Android 14，内核
`4.19.157-perf-g11e56ad66dc9`）的 **Xiaomi Pad 6（`pipa`）** 上，通过
**CVE-2026-43499**（GhostLock）获取临时 root，无需解锁 bootloader。它包含：

* **一键应用** —— 安装 APK，启动 Shizuku，授予 GhostLock Pipa 访问权限，
  然后按下 **«Запустить»**（运行）；
* **一条漏洞利用链** —— `gl12` 在 Shizuku 的 shell 域（uid 2000）中运行，
  在内核内存中取得 root，并加载为 4.19 内核构建的 SukiSU-Nova 内核模块；
* **可用的 `su`** —— 安装脚本从 SukiSU Nova 中提取 `ksud`，把 shell uid
  加入 SukiSU 允许列表，并启动管理器；
* **重启后自动启动** —— `BootReceiver` 在收到 `BOOT_COMPLETED` 后启动前台
  runner，并最多等待 Shizuku 60 分钟；
* **安全机制** —— 同一次启动中，`leak-start` 之后绝不会再次运行漏洞利用；
  runner 会等待负载降低，并且在模块加载失败后绝不自动重试；
* **不留下任何永久性改动** —— 不解锁 bootloader，不刷写分区，不修改
  dm-verity。root 和已加载的模块会在重启后消失；用户应用及其数据不会被修改。

> **仅限用于你自己的设备和安全研究。**
> 该漏洞利用会操作内核内存：**可能发生 kernel panic 和重启**。
> 偏移量仅适用于确切的构建 `OS2.0.6.0.UMZRUXM`（RU）。不要在其他构建或机型上
> 运行 —— 全球版 `UMZMIXM` 镜像在 `__schedule` 和 `do_ip_setsockopt` 上有所
> 不同。

## 功能

* 通过 CVE-2026-43499 获取临时 root —— `kernel/locking/rtmutex.c` 中的
  futex-PI use-after-free：
  * perf 采样泄漏 KASLR slide 和 `current`；
  * 悬空的 `struct rt_mutex_waiter` 通过 `rb_erase_cached()` 实现一次 8 字节
    内核写入；
  * 该写入清除 `selinux_state.enforcing`，并把 `current->cred` 替换为
    `&init_cred`。
* SukiSU-Nova 内核模块 `kernelsu-pipa.ko`，针对 `4.19.157-perf` 构建，不使用
  kbuild，基于设备自身的 kheaders 和 SukiSU-Nova v3.0.0 源码，并附带一个小型
  4.19 兼容层。
* 极简 Android 应用（`cn.yojigen.ghostlock.pipa`，minSdk 30，targetSdk 34）：
  * 前台 `RunnerService`，带实时日志和状态；
  * Shizuku shell 域（uid 2000）中的 `UserService` —— 应用域会阻止
    `perf_event_open`，因此漏洞利用从 shell 运行；
  * 将 `gl12`、`kernelsu-pipa.ko`、`ksu-setup-app.sh` 以及（如果未安装
    SukiSU Nova）内置的 `SukiSU.apk` 放置到 `/data/local/tmp/ghostlock`；
  * 启动前等待 `loadavg <= 3.0`（在 `pipa` 上，由于 D 状态线程，空闲时的
    1 分钟平均负载保持在 2.2–3.0 左右）；
  * 用 `su -c id` 检查结果。
* 自动启动：`BootReceiver` 在 `BOOT_COMPLETED` 时启动 `RunnerService`，后者
  最多等待 Shizuku 及其权限 60 分钟。如果 Shizuku 请求权限，请打开
  GhostLock Pipa 并确认。
* APK 流程中没有 `rootd`：`ksu-setup-app.sh` 使用常规的 `ksud`，并且仅在
  用户 0 解锁时启动 SukiSU Nova。仅用于 adb 的脚本 `ksu-setup-pipa.sh`
  还会额外创建一个分离的 root 命令通道用于调试。

## 环境要求

* **Xiaomi Pad 6（`pipa`）**，搭载 **HyperOS `OS2.0.6.0.UMZRUXM`**（RU）、
  Android 14、内核 `4.19.157-perf-g11e56ad66dc9`；
* [Shizuku](https://shizuku.rikka.app/download/) `13.6.0`，通过无线调试启动；
* SukiSU Nova `v3.0.0`（`com.sukisu.nova`）—— 如果未安装，APK 内置了
  `SukiSU.apk`，会在首次运行时安装它；
* adb（或平板上的文件管理器）用于安装 APK，无线调试用于启动 Shizuku。

`pipa/target_pipa.h` 中的偏移量绑定到确切的 RU 固件镜像；它们无法移植到
全球版构建或其他内核。

## 安装

从 [releases](https://github.com/emflekw/ghostlock-pipa/releases) 下载 APK，
或安装仓库中的副本：

```bash
adb install -r pipa/apk/ghostlock-pipa-1.0.apk
```

## 现成安装包

预构建文件可在
[releases](https://github.com/emflekw/ghostlock-pipa/releases) 中获取：

* `ghostlock-pipa-1.0.apk` —— Android 应用（version name `pipa-1.0`，
  version code 1），内置 `gl12`、`kernelsu-pipa.ko`、`ksu-setup-app.sh` 和
  `SukiSU.apk`；
* `SHA256SUMS` —— 发布文件的校验和。

仓库中还包含 `pipa/apk/ghostlock-pipa-1.0.apk` 和预构建的
`pipa/lkm/kernelsu-pipa.ko`。

| 文件 | SHA-256 |
| --- | --- |
| `ghostlock-pipa-1.0.apk` | `24d17913f599aabcc8db6f1b5ca5073877beabeb7deee78689b26f36d9922c0a` |
| `kernelsu-pipa.ko` | `ebca8d7be3a728e8da45260567e5ea18521be053aeccf0ec893d213c89888731` |

APK 使用 debug keystore 签名，而非 Play/upload 密钥。

## 使用

1. 安装并启动 Shizuku（无线调试必须已配对并运行），然后授予
   **GhostLock Pipa** Shizuku 访问权限。
2. 打开 **GhostLock Pipa**，如有提示则允许通知，然后按下 **«Запустить»**。
   runner 会等待 Shizuku，把文件放置到 `/data/local/tmp/ghostlock`，等待负载
   降到 `<= 3.0`，然后运行：

   ```
   gl12 sukisu kernelsu-pipa.ko ksu-setup-app.sh [SukiSU.apk]
   ```
3. 成功后，SukiSU Nova 显示 **Работает**，且 `su` 可用：

   ```bash
   adb shell su -c id
   # uid=0(root) context=u:r:ksu:s0
   ```

4. 重启以移除 root 和模块。内核中的任何内容都不会跨重启保留。

### 重启后自动启动

重启后，`BootReceiver` 会收到 `BOOT_COMPLETED` 并启动 `RunnerService`，后者
最多等待 Shizuku 及其权限 60 分钟。在此固件上，Shizuku 在重启后不会自行
重启，因此每次启动后请打开一次 **Shizuku → Запустить**；之后 GhostLock Pipa
会连接 shell 服务、等待低负载，并在无需再次点击的情况下启动 `gl12`。如果
Shizuku 请求权限，请打开 GhostLock Pipa 并确认。

### 安全机制

* **同一次启动中，`leak-start` 之后不再有第二次运行。** 启动前，runner 会
  检查 `/proc/sys/kernel/random/boot_id`、`/data/local/tmp/ghostlock/last-boot`
  标记、`/data/local/tmp/gl12.log` 以及 `/data/local/tmp/ghostlock/.running`
  锁目录。如果日志中包含当前启动的 `leak-start`，则任何后续启动都会被拒绝，
  直到重启。如果上一次尝试在 `leak-start` 之前就失败了，仍允许再次尝试。
* **失败时不自动重试。** 如果模块没有加载，应用会要求重启，并且不会自行
  再次尝试。
* **负载阈值 `loadavg <= 3.0`。** `pipa` 从不会真正空闲：longpress、
  `hdcp_2x` 和 `dp_hcp2p2` 使 1 分钟平均值保持在 2.2–3.0 左右。runner 最多
  等待 20 分钟让负载下降，否则就会中止。
* **仅限 Shizuku shell 域（uid 2000）。** 应用域会阻止 `perf_event_open`，
  而 `gl12` 需要它，因此漏洞利用通过 shell 中的 Shizuku `UserService` 运行。
* **APK 流程中没有 `rootd`。** `ksu-setup-app.sh` 使用 SukiSU Nova 中的
  `ksud`，并把 uid 2000 加入允许列表。
* **设计上就是临时的。** 重启后模块和 root 都会消失。SukiSU 文件
  （`/data/adb/ksud`、`/data/adb/ksu/bin`）、`/data/local/tmp/ghostlock` 和
  `/data/local/tmp/gl12.log` 可能仍留在磁盘上，但在没有加载模块的情况下它们
  不会授予 root。

## 工作原理

```
BootReceiver / «Запустить» 按钮
        │
        ▼
RunnerService（前台，最多等待 Shizuku 60 分钟）
        │  shell 中的 Shizuku UserService（uid 2000）
        ▼
gl12 sukisu <ko> <setup.sh> [SukiSU.apk]   （每次启动在 leak-start 之后运行一次）
        │
        ├─ perf 采样：KASLR slide + current
        ├─ futex PI UAF：8 字节内核写入
        ├─ selinux_state.enforcing = 0
        ├─ current->cred = &init_cred
        ├─ init_module(kernelsu-pipa.ko)
        └─ ksu-setup-app.sh：
              从 SukiSU Nova 中提取 ksud，
              把 shell（uid 2000）加入允许列表，
              在用户 0 解锁时启动管理器
```

* **漏洞利用** —— `pipa/gl12_pipa.c` 是 GhostLock 到 `pipa` 的移植，源自
  `tools/alioth/exploit/gl12.c`。它使用 `do_ip_setsockopt` 覆盖内核栈上
  悬空的 waiter，触发 rtmutex PI 链中的 `rb_erase_cached()`，并获得 8 字节
  写入。所有镜像偏移量都在 `pipa/target_pipa.h` 中，附有固件哈希和反汇编
  说明。
* **内核模块** —— `pipa/lkm/` 不使用 kbuild，从 SukiSU-Nova v3.0.0 构建
  `kernelsu-pipa.ko`：设备的 kheaders 提供生成的头部文件，4.19 兼容垫片和
  补丁覆盖其余部分。`mod_glue.c` 提供模块元数据和 vermagic。
* **Android 应用** —— `RunnerService` 负责所有长时间运行的工作，放置资源，
  通过 shell `UserService` 运行 `gl12`，并用 `moduleLoaded()` 和 `su -c id`
  检查结果。`BootReceiver` 仅在 `BOOT_COMPLETED` 时触发 runner。

### 仓库结构

```
pipa/
  gl12, gl12_pipa.c            漏洞利用二进制和源码
  target_pipa.h                OS2.0.6.0.UMZRUXM 的偏移量和来源
  samptest, samptest.c         perf 采样测试辅助工具
  stackprobe, stackprobe_pipa.c 只读内核栈几何探测
  ksu-setup-app.sh             APK 使用的安装脚本（无 rootd）
  ksu-setup-pipa.sh            adb 场景的安装脚本（rootd，调试）
  lkm/                         模块构建脚本、4.19 兼容层、源码、预构建 .ko
  android/                     Android 应用源码和 build-apk.sh
  apk/ghostlock-pipa-1.0.apk   预构建 APK
kernel.config                  目标设备的内核配置
NOTICE                         组件清单和上游许可证
LICENSE                        GNU GPL v2
```

## 构建

### APK

应用不使用 Gradle 构建。你需要 JDK 17、Android SDK build-tools
（`aapt2`、`d8`、`zipalign`、`apksigner`）、`android.jar`（API 34）以及
Shizuku API 13.1.5 的 jars（`api`、`provider`、`aidl`、`shared`），外加
`org.jetbrains:annotations:1.3.0`。

```bash
bash pipa/android/build-apk.sh
```

默认情况下，脚本使用 `.tmp/android-build` 存放 JDK、SDK、build-tools、平台和
依赖，使用 `.tmp/android-build/debug.keystore` 签名，并使用
`.tmp/apk/SukiSU_Nova_v3.0.0_35000-arm64-v8a-release.apk` 作为内置管理器
APK。可通过 `ANDROID_BUILD_DIR`、`ANDROID_DEPS`、`JAVA_HOME`、
`ANDROID_BUILD_TOOLS`、`ANDROID_JAR`、`KERNELSU_KO` 和 `SUKISU_APK` 覆盖
路径。没有 `SUKISU_APK` 时，构建出的 APK 不含内置管理器，并会假定已安装
SukiSU Nova。

### 内核模块

`pipa/lkm/build.sh` 从 SukiSU-Nova v3.0.0 源码、设备 kheaders 以及部分
`aosp-mirror/kernel_common` 树（分支 `deprecated/android-4.19-stable`）重新
构建 `kernelsu-pipa.ko`。这些输入不随仓库提供；仓库中提供的是预构建模块。

```bash
NDK=/path/to/android-ndk \
SUKISU_SRC=/path/to/SukiSU-Nova \
KH=/path/to/kheaders \
TREE=/path/to/kernel_common \
bash pipa/lkm/build.sh
```

编译器以 `-ffile-prefix-map=$ROOT=.` 调用，因此本地构建路径不会出现在
`__FILE__` 或调试信息中。链接后，`check-exports.sh` 会将模块中每个未定义
符号与设备 `/proc/kallsyms` 转储（放在 `.tmp/pipa_kallsyms.txt`）中的导出
进行比对：

```bash
bash pipa/lkm/check-exports.sh pipa/lkm/kernelsu-pipa.ko .tmp/pipa_kallsyms.txt
```

### 辅助二进制文件

`pipa/gl12`、`pipa/samptest` 和 `pipa/stackprobe` 是静态链接的 aarch64
二进制文件；它们的源码就在旁边。预构建的二进制文件已在仓库中。

## 移植到其他固件（AI 辅助）

随附的偏移量绑定到 `OS2.0.6.0.UMZRUXM`（RU）。要将 GhostLock Pipa 适配到
同一 **Xiaomi Pad 6（`pipa`）** 上的其他固件构建，必须从该构建自己的内核
镜像重新推导偏移量配置和栈几何，然后在设备上验证。这是逆向工程工作：
AI 助手可以加速，但不能取代验证，错误的偏移量可能导致平板出现 kernel panic
或重启。

### 需要准备什么

* 你自己的 Xiaomi Pad 6（`pipa`），已启用 USB 调试，连接到电脑并能在
  `adb devices` 中看到；
* 运行中的 Shizuku `13.6.0`（用于只读探测二进制文件）；
* 与平板所装固件**完全一致**的 OTA / boot 镜像（相同区域和增量构建号），
  以及提取其中内核 `Image` 的方法（例如用于 `payload.bin` 的
  `payload-dumper-go`）；
* 项目本身，以及能访问这些文件的 AI 助手：在电脑上带终端的 coding agent，
  或者一个可以上传仓库归档和内核镜像的聊天窗口。

### 步骤

1. **确认固件。** 记录设备实际运行的内容：

   ```bash
   adb shell 'uname -a; getprop ro.build.display.id; getprop ro.build.version.incremental; getprop ro.product.device'
   ```

   内核 banner 和构建号必须与你将要分析的镜像一致；不要使用其他构建或
   区域的镜像。

2. **提取内核镜像。** 下载与这些值匹配的 OTA，从 `payload.bin` 中取出
   `boot` 分区的内核，如有需要将其解压为原始 arm64 `Image`。校验其 SHA-256
   以及其中 `Linux version ...` banner。

3. **准备输入。** 将内核镜像放在 git 之外（例如 `.tmp/port/`）；可选地添加
   来自设备的 `/proc/kallsyms` 转储。如果 AI 没有终端访问权限，请将项目
   归档与镜像一起上传。

4. **请 AI 推导移植。** 原样粘贴下面的提示词。它要求提供新的 target
   头文件、包含地址和反汇编的证据表，以及明确的未验证项，而不是猜测的
   数字。

5. **先做只读验证。** 审阅 diff 并构建辅助二进制文件；从 Shizuku shell
   （uid 2000）运行 `samptest` 和 `stackprobe`，并将 KASLR slide、`current`
   泄漏和栈几何与推导出的常量进行比较。只有在只读探测结果一致时，才应在
   你自己的设备上、每次启动仅一次地尝试写入阶段。

### 给 AI 助手的提示词

提示词为英文，可原样粘贴。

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

* 仅在 Xiaomi Pad 6（`pipa`）搭配 HyperOS `OS2.0.6.0.UMZRUXM`（RU）和内核
  `4.19.157-perf-g11e56ad66dc9` 上可用。全球版 `UMZMIXM` 构建和其他内核
  不受支持。
* root 是临时的：重启会移除模块和 root 访问权限。不存在持久 root。
* 漏洞利用会操作内核内存；可能发生 kernel panic 或意外重启。
* 在此固件上，Shizuku 重启后不会自动启动，因此每次重启后都必须先手动启动
  一次 Shizuku，自动启动才能继续。
* 在此固件上，空闲负载平均值保持在 2.2–3.0 左右，接近 `3.0` 阈值；如果
  20 分钟内负载没有下降，运行就会中止。
* APK 使用 debug 密钥签名；用其他 keystore 构建的 APK 无法作为原地更新
  安装。
* `su` 由已加载模块中的 SukiSU Nova 提供。没有该模块时，`/data/adb` 下的
  遗留文件不会授予 root。

## 已测试平台

* Xiaomi Pad 6（`pipa`），HyperOS `OS2.0.6.0.UMZRUXM`（RU），Android 14，
  内核 `4.19.157-perf-g11e56ad66dc9`；
* 通过无线调试的 Shizuku `13.6.0`；
* SukiSU Nova `v3.0.0`（`versionCode 35000`）。

结果：`/proc/modules` 中显示 `kernelsu 421888 1 - Live`，`su -c id` 返回
`uid=0(root) context=u:r:ksu:s0`，SukiSU Nova 显示 **Работает**。手动启动和
重启后自动启动均已验证。

## 卸载

```bash
# 先重启：root 和已加载的模块会消失
adb uninstall cn.yojigen.ghostlock.pipa
```

`/data/local/tmp/ghostlock` 和 `/data/local/tmp/gl12.log` 下放置的文件可在
重启后从 shell 中删除。SukiSU Nova 可以像普通应用一样卸载；在没有加载模块的
情况下，`/data/adb` 下的文件不会起作用。

## 来源与上游项目

GhostLock Pipa 组合并改编了多个独立的上游项目。漏洞利用移植的衍生谱系如下：

`IonStack/CVE-2026-43499` → `ccp-p/ghostlock-cve-2026-43499-4.19-k40` → `Repobor/ghostlock-cve-2026-43499-4.19-thyme` → `mouyase/ghostlock-cve-2026-43499-4.19-alioth` → `pipa/gl12_pipa.c`

| 上游项目 | 链接 | 在本仓库中的作用 | 许可证 |
| --- | --- | --- | --- |
| IonStack/CVE-2026-43499 | [repository](https://github.com/IonStack/CVE-2026-43499) | Linux 6.x 的原始 PoC；利用技术的源头 | Apache-2.0 |
| ccp-p/ghostlock-cve-2026-43499-4.19-k40 | [repository](https://github.com/ccp-p/ghostlock-cve-2026-43499-4.19-k40) | 漏洞利用向 Linux 4.19 的首次移植 | Apache-2.0 |
| Repobor/ghostlock-cve-2026-43499-4.19-thyme | [repository](https://github.com/Repobor/ghostlock-cve-2026-43499-4.19-thyme) | 4.19 的 perf 侧信道路径与 SukiSU 适配 | GPL-2.0 |
| mouyase/ghostlock-cve-2026-43499-4.19-alioth | [repository](https://github.com/mouyase/ghostlock-cve-2026-43499-4.19-alioth) | `pipa` 漏洞利用移植的直接上游（`tools/alioth/exploit/gl12.c`） | GPL-2.0 |
| SukiSU-Nova/SukiSU-Nova (`v3.0.0`) | [repository](https://github.com/SukiSU-Nova/SukiSU-Nova) | 内核模块源码、`ksud` 和管理器 APK | GPL-3.0-or-later |
| tiann/KernelSU | [repository](https://github.com/tiann/KernelSU) | SukiSU 内核部分的上游 | GPL-2.0 (kernel portion) |
| aosp-mirror/kernel_common (`deprecated/android-4.19-stable`) | [repository](https://github.com/aosp-mirror/kernel_common) | 重建模块时使用的 SELinux 头文件 | GPL-2.0 |
| RikkaApps/Shizuku-API (`13.1.5`) | [repository](https://github.com/RikkaApps/Shizuku-API) | Android 应用使用的 Shizuku API 和 `ShizukuProvider` | Apache-2.0 |

目标 Linux 4.19.157 内核及其设备 kheaders 采用 GPL-2.0；因此组合后的内核模块以 GPL-2.0 分发，而 SukiSU-Nova 部分保留 GPL-3.0-or-later。完整组件清单和许可说明见 [NOTICE](NOTICE)。

## 许可证

GPL-2.0 —— 参见 [LICENSE](LICENSE)。组件清单、上游项目及其许可证列在
[NOTICE](NOTICE) 中。

本项目与 Xiaomi、Qualcomm、Google 或上游项目无关联，也未获得其认可或支持。
