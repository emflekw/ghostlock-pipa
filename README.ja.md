# GhostLock Pipa

[English](README.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · **日本語** · [한국어](README.ko.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Español](README.es.md) · [Português (Brasil)](README.pt-BR.md) · [Русский](README.ru.md) · [Українська](README.uk.md) · [🤡 Рофлянский](README.rofl.md)

> ネタで作り、**DeepSeek V4.1 Flash** で Vibe Coding したものです。あまり真面目に受け取らないでください 🙂

![vibe coded](https://img.shields.io/badge/vibe--coded-DeepSeek%20V4.1%20Flash-blueviolet)

![License](https://img.shields.io/badge/license-GPL--2.0-blue) ![Android](https://img.shields.io/badge/Android-14-3DDC84?logo=android&logoColor=white) ![Kernel](https://img.shields.io/badge/kernel-4.19.157--perf-informational) ![Device](https://img.shields.io/badge/device-Xiaomi%20Pad%206%20(pipa)-ff6900)

**GhostLock Pipa** は、**Xiaomi Pad 6 (`pipa`)** 上の HyperOS
`OS2.0.6.0.UMZRUXM`（Android 14、カーネル
`4.19.157-perf-g11e56ad66dc9`）で、ブートローダーのロックを解除せずに
**CVE-2026-43499**（GhostLock）を使って一時的な root を取得します。次のものを
備えています：

* **ワンタップアプリ** — APK をインストールし、Shizuku を起動し、GhostLock
  Pipa にアクセスを許可して **«Запустить»**（実行）を押します；
* **単一のエクスプロイトチェーン** — `gl12` は Shizuku のシェルドメイン
  （uid 2000）内で動作し、カーネルメモリ内で root を取得して、4.19 カーネル
  向けにビルドされた SukiSU-Nova カーネルモジュールをロードします；
* **動作する `su`** — セットアップスクリプトが SukiSU Nova から `ksud` を
  抽出し、SukiSU の許可リストにシェル uid を追加してマネージャーを起動します；
* **再起動後の自動起動** — `BootReceiver` が `BOOT_COMPLETED` 後にフォア
  グラウンドランナーを起動し、最大 60 分間 Shizuku を待ちます；
* **セーフティゲート** — 同じブート内で `leak-start` の後はエクスプロイトを
  再実行せず、ランナーは低負荷を待ち、モジュールのロードに失敗しても自動的に
  再試行しません；
* **永続的な変更なし** — ブートローダーのロック解除、パーティションの書き込み、
  dm-verity の変更はありません。root とロードされたモジュールは再起動で消え
  ます。ユーザーアプリとそのデータは変更されません。

> **ご自身のデバイスでのセキュリティ研究のみに使用してください。**
> このエクスプロイトはカーネルメモリを扱います：**カーネルパニックと再起動が
> 発生する可能性があります**。
> オフセットは正確なビルド `OS2.0.6.0.UMZRUXM`（RU）専用です。他のビルドや
> モデルでは実行しないでください — global の `UMZMIXM` イメージは
> `__schedule` と `do_ip_setsockopt` が異なります。

## 機能

* CVE-2026-43499 による一時的な root — `kernel/locking/rtmutex.c` の
  futex-PI use-after-free：
  * perf サンプリングが KASLR スライドと `current` をリークします；
  * ダングリングした `struct rt_mutex_waiter` が `rb_erase_cached()` を通じて
    8 バイトのカーネル書き込みを可能にします；
  * この書き込みは `selinux_state.enforcing` をクリアし、`current->cred` を
    `&init_cred` に置き換えます。
* SukiSU-Nova カーネルモジュール `kernelsu-pipa.ko` は、デバイス自身の kheaders
  と SukiSU-Nova v3.0.0 のソースに小さな 4.19 互換レイヤーを加えて、
  `4.19.157-perf` 向けに kbuild なしでビルドされています。
* 最小限の Android アプリ（`cn.yojigen.ghostlock.pipa`、minSdk 30、targetSdk
  34）：
  * ライブログとステータス付きのフォアグラウンド `RunnerService`；
  * Shizuku のシェルドメイン（uid 2000）の `UserService` — アプリドメインは
    `perf_event_open` をブロックするため、エクスプロイトはシェルから実行され
    ます；
  * `gl12`、`kernelsu-pipa.ko`、`ksu-setup-app.sh`、および SukiSU Nova が
    未インストールの場合は同梱の `SukiSU.apk` を
    `/data/local/tmp/ghostlock` に配置します；
  * 起動前に `loadavg <= 3.0` を待ちます（`pipa` では D 状態スレッドのため、
    アイドル時の 1 分平均は約 2.2–3.0 にとどまります）；
  * 結果を `su -c id` で確認します。
* 自動起動：`BOOT_COMPLETED` で `BootReceiver` が `RunnerService` を起動し、
  最大 60 分間 Shizuku とその権限を待ちます。Shizuku が権限を要求した場合は、
  GhostLock Pipa を開いて許可してください。
* APK フローに `rootd` はありません：`ksu-setup-app.sh` は通常の `ksud` を
  使用し、ユーザー 0 がロック解除されている場合にのみ SukiSU Nova を起動
  します。adb 専用スクリプト `ksu-setup-pipa.sh` はさらに、デバッグ用に
  切り離された root コマンドチャネルを作成します。

## 必要環境

* **HyperOS `OS2.0.6.0.UMZRUXM`**（RU）、Android 14、カーネル
  `4.19.157-perf-g11e56ad66dc9` を搭載した **Xiaomi Pad 6 (`pipa`)**；
* ワイヤレスデバッグで起動した
  [Shizuku](https://shizuku.rikka.app/download/) `13.6.0`；
* SukiSU Nova `v3.0.0`（`com.sukisu.nova`） — 未インストールの場合、APK には
  `SukiSU.apk` が同梱されており、初回実行時にインストールされます；
* APK をインストールするための adb（またはタブレット上のファイルマネージャー）、
  および Shizuku を起動するためのワイヤレスデバッグ。

`pipa/target_pipa.h` のオフセットは正確な RU ファームウェアイメージに紐づいて
おり、global ビルドや他のカーネルには移植できません。

## インストール

[releases](https://github.com/emflekw/ghostlock-pipa/releases) から APK を
ダウンロードするか、リポジトリ内のコピーをインストールします：

```bash
adb install -r pipa/apk/ghostlock-pipa-1.0.apk
```

## 配布パッケージ

ビルド済みファイルは
[releases](https://github.com/emflekw/ghostlock-pipa/releases) にあります：

* `ghostlock-pipa-1.0.apk` — Android アプリ（version name `pipa-1.0`、
  version code 1）。`gl12`、`kernelsu-pipa.ko`、`ksu-setup-app.sh`、
  `SukiSU.apk` が埋め込まれています；
* `SHA256SUMS` — リリースファイルのチェックサム。

リポジトリには `pipa/apk/ghostlock-pipa-1.0.apk` とビルド済みの
`pipa/lkm/kernelsu-pipa.ko` も含まれています。

| ファイル | SHA-256 |
| --- | --- |
| `ghostlock-pipa-1.0.apk` | `24d17913f599aabcc8db6f1b5ca5073877beabeb7deee78689b26f36d9922c0a` |
| `kernelsu-pipa.ko` | `ebca8d7be3a728e8da45260567e5ea18521be053aeccf0ec893d213c89888731` |

APK は Play/アップロードキーではなく、デバッグキーストアで署名されています。

## 使い方

1. Shizuku をインストールして起動し（ワイヤレスデバッグがペアリング済みで
   実行中である必要があります）、次に **GhostLock Pipa** に Shizuku への
   アクセスを許可します。
2. **GhostLock Pipa** を開き、求められたら通知を許可して
   **«Запустить»** を押します。ランナーは Shizuku を待ち、ファイルを
   `/data/local/tmp/ghostlock` に配置し、負荷が `<= 3.0` に下がるのを待って
   次を実行します：

   ```
   gl12 sukisu kernelsu-pipa.ko ksu-setup-app.sh [SukiSU.apk]
   ```
3. 成功すると SukiSU Nova は **Работает** と表示し、`su` が動作します：

   ```bash
   adb shell su -c id
   # uid=0(root) context=u:r:ksu:s0
   ```

4. 再起動して root とモジュールを削除します。再起動をまたいでカーネルに
   何も残りません。

### 再起動後の自動起動

再起動後、`BootReceiver` は `BOOT_COMPLETED` を受け取り、`RunnerService`
を起動します。これは最大 60 分間 Shizuku とその権限を待ちます。このファーム
ウェアでは Shizuku は再起動後に自動で再起動しないため、各ブート後に一度
**Shizuku → Запустить** を開いてください。その後は GhostLock Pipa がシェル
サービスに接続し、低負荷を待って、追加のタップなしで `gl12` を起動します。
Shizuku が権限を求めた場合は、GhostLock Pipa を開いて許可してください。

### セーフティゲート

* **1 回のブートで `leak-start` の後に 2 回目の実行はできません。**
  起動前に、ランナーは `/proc/sys/kernel/random/boot_id`、
  `/data/local/tmp/ghostlock/last-boot` スタンプ、
  `/data/local/tmp/gl12.log`、`/data/local/tmp/ghostlock/.running` ロック
  ディレクトリを確認します。ログに現在のブートの `leak-start` が含まれて
  いる場合、再起動まで以降の起動は拒否されます。前回の試行が `leak-start`
  より前に終了した場合は、別の試行が依然として許可されます。
* **失敗時に自動再試行しません。** モジュールがロードされなかった場合、アプリは
  再起動を求め、自動的に再試行しません。
* **負荷しきい値 `loadavg <= 3.0`。** `pipa` が完全にアイドルになることは
  ありません：longpress、`hdcp_2x`、`dp_hcp2p2` が 1 分平均を約 2.2–3.0 に
  保ちます。ランナーは負荷が下がるまで最大 20 分待ち、下がらなければ中止
  します。
* **Shizuku シェルドメインのみ（uid 2000）。** アプリドメインは `gl12` が
  必要とする `perf_event_open` をブロックするため、エクスプロイトはシェル内の
  Shizuku `UserService` を通じて実行されます。
* **APK フローに `rootd` はありません。** `ksu-setup-app.sh` は SukiSU Nova
  の `ksud` を使用し、uid 2000 を許可リストに追加します。
* **設計上、一時的です。** 再起動後、モジュールと root は消えます。SukiSU
  のファイル（`/data/adb/ksud`、`/data/adb/ksu/bin`）、
  `/data/local/tmp/ghostlock`、`/data/local/tmp/gl12.log` はディスク上に
  残る場合がありますが、モジュールがロードされていなければ root は付与
  されません。

## 仕組み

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

* **エクスプロイト** — `pipa/gl12_pipa.c` は GhostLock の `pipa` へのポートで、
  `tools/alioth/exploit/gl12.c` から派生しています。`do_ip_setsockopt` を使って
  カーネルスタック上のダングリングした waiter を上書きし、rtmutex PI チェーン
  で `rb_erase_cached()` をトリガーして 8 バイトの書き込みを取得します。
  すべてのイメージオフセットは `pipa/target_pipa.h` にあり、ファームウェアの
  ハッシュと逆アセンブリのメモも記載されています。
* **カーネルモジュール** — `pipa/lkm/` は kbuild なしで SukiSU-Nova v3.0.0
  から `kernelsu-pipa.ko` をビルドします：デバイスの kheaders が生成
  ヘッダーを提供し、4.19 互換のシム/パッチが残りをカバーします。
  `mod_glue.c` がモジュールのメタデータと vermagic を提供します。
* **Android アプリ** — `RunnerService` がすべての長時間処理を担い、アセット
  を配置し、シェルの `UserService` を通じて `gl12` を実行し、
  `moduleLoaded()` と `su -c id` で結果を確認します。`BootReceiver` は
  `BOOT_COMPLETED` でランナーをトリガーするだけです。

### リポジトリ構成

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

## ビルド

### APK

アプリは Gradle なしでビルドされます。JDK 17、Android SDK build-tools
（`aapt2`、`d8`、`zipalign`、`apksigner`）、`android.jar`（API 34）、
Shizuku API 13.1.5 の jars（`api`、`provider`、`aidl`、`shared`）、および
`org.jetbrains:annotations:1.3.0` が必要です。

```bash
bash pipa/android/build-apk.sh
```

デフォルトでは、スクリプトは JDK、SDK、build-tools、プラットフォーム、依存
関係に `.tmp/android-build`、署名に
`.tmp/android-build/debug.keystore`、同梱マネージャー APK に
`.tmp/apk/SukiSU_Nova_v3.0.0_35000-arm64-v8a-release.apk` を使用します。
パスは `ANDROID_BUILD_DIR`、`ANDROID_DEPS`、`JAVA_HOME`、
`ANDROID_BUILD_TOOLS`、`ANDROID_JAR`、`KERNELSU_KO`、`SUKISU_APK` で
上書きできます。`SUKISU_APK` なしでは、APK は同梱マネージャーなしで
ビルドされ、SukiSU Nova がすでにインストールされていることを前提とします。

### カーネルモジュール

`pipa/lkm/build.sh` は SukiSU-Nova v3.0.0 のソース、デバイスの kheaders、
および部分的な `aosp-mirror/kernel_common` ツリー（ブランチ
`deprecated/android-4.19-stable`）から `kernelsu-pipa.ko` を再ビルドします。
これらの入力はリポジトリに同梱されていませんが、ビルド済みモジュールは
同梱されています。

```bash
NDK=/path/to/android-ndk \
SUKISU_SRC=/path/to/SukiSU-Nova \
KH=/path/to/kheaders \
TREE=/path/to/kernel_common \
bash pipa/lkm/build.sh
```

コンパイラは `-ffile-prefix-map=$ROOT=.` で呼び出されるため、ローカルの
ビルドパスが `__FILE__` やデバッグ情報に含まれません。リンク後、
`check-exports.sh` はモジュール内のすべての未定義シンボルを、
`.tmp/pipa_kallsyms.txt` に置かれたデバイスの `/proc/kallsyms` ダンプからの
エクスポートと比較します：

```bash
bash pipa/lkm/check-exports.sh pipa/lkm/kernelsu-pipa.ko .tmp/pipa_kallsyms.txt
```

### ヘルパーバイナリ

`pipa/gl12`、`pipa/samptest`、`pipa/stackprobe` は静的にリンクされた aarch64
バイナリです。ソースはそれぞれ隣にあります。ビルド済みバイナリはすでに
リポジトリにあります。

## 別のファームウェアへの移植（AI 支援）

同梱のオフセットは `OS2.0.6.0.UMZRUXM`（RU）に紐づいています。GhostLock
Pipa を同じ **Xiaomi Pad 6 (`pipa`)** 上の別のファームウェアビルドに適合
させるには、オフセットプロファイルとスタックジオメトリをそのビルド固有の
カーネルイメージから再導出し、デバイス上で検証する必要があります。これは
リバースエンジニアリング作業です：AI アシスタントは作業を加速できますが、
検証の代わりにはならず、オフセットを誤るとタブレットがカーネルパニックや
再起動を起こす可能性があります。

### 必要なもの

* USB デバッグを有効にし、コンピューターに接続して `adb devices` に表示
  される、ご自身の Xiaomi Pad 6 (`pipa`)；
* 実行中の Shizuku `13.6.0`（読み取り専用プローブバイナリ用）；
* タブレットにインストールされているファームウェアと**完全に一致する**
  OTA / boot イメージ（同じリージョンと同じインクリメンタルビルド）、および
  そのカーネル `Image` を抽出する方法（例えば `payload.bin` 向けの
  `payload-dumper-go`）；
* プロジェクトと、ファイルにアクセスできる AI アシスタント：コンピューター上
  にターミナルを持つコーディングエージェント、またはリポジトリアーカイブと
  カーネルイメージをアップロードするチャット。

### 手順

1. **ファームウェアを特定します。** デバイスで実際に動作している内容を記録
   します：

   ```bash
   adb shell 'uname -a; getprop ro.build.display.id; getprop ro.build.version.incremental; getprop ro.product.device'
   ```

   カーネルバナーとビルド番号は、これから分析するイメージと一致する必要が
   あります。別のビルドやリージョンのイメージは使用しないでください。

2. **カーネルイメージを抽出します。** それらの値に一致する OTA をダウンロード
   し、`payload.bin` から `boot` パーティションのカーネルを取り出し、必要に
   応じて生の arm64 `Image` に展開します。その SHA-256 と、内部の
   `Linux version ...` バナーを確認します。

3. **入力を配置します。** カーネルイメージは git の外（例えば
   `.tmp/port/`）に置きます。任意でデバイスの `/proc/kallsyms` ダンプも追加
   します。AI にターミナルアクセスがない場合は、プロジェクトアーカイブと
   イメージを一緒にアップロードします。

4. **AI にポートの導出を依頼します。** 以下のプロンプトをそのまま貼り付け
   ます。新しいターゲットヘッダー、アドレス/逆アセンブリを含む証拠テーブル、
   および推測値ではなく明示的な未検証項目を求めます。

5. **まず読み取り専用で検証します。** diff を確認し、ヘルパーバイナリをビルド
   します。Shizuku のシェル（uid 2000）から `samptest` と `stackprobe` を
   実行し、KASLR スライド、`current` のリーク、スタックジオメトリを導出した
   定数と比較します。読み取り専用プローブが一致した場合にのみ、ご自身の
   デバイス上で 1 ブートにつき 1 回、書き込みステージを試してください。

### AI アシスタント用プロンプト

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

## 制限事項

* Xiaomi Pad 6 (`pipa`) の HyperOS `OS2.0.6.0.UMZRUXM`（RU）およびカーネル
  `4.19.157-perf-g11e56ad66dc9` でのみ動作します。global の `UMZMIXM` ビルドや
  他のカーネルはサポートされていません。
* root は一時的です：再起動するとモジュールと root アクセスが削除されます。
  永続的な root はありません。
* このエクスプロイトはカーネルメモリに触れるため、カーネルパニックや予期
  しない再起動が発生する可能性があります。
* このファームウェアでは Shizuku は再起動後に自動起動しないため、自動起動を
  継続する前に、各再起動後に一度手動で Shizuku を起動する必要があります。
* このファームウェアではアイドル時の負荷平均が約 2.2–3.0 で、`3.0` の
  しきい値に近い状態です。20 分以内に負荷が下がらない場合、実行は中止
  されます。
* APK はデバッグキーで署名されています。別のキーストアでビルドされた APK は
  インプレース更新としてインストールできません。
* `su` はロードされたモジュールから SukiSU Nova によって提供されます。
  モジュールがない場合、`/data/adb` の下に残ったファイルは root を付与
  しません。

## 動作確認済み環境

* Xiaomi Pad 6 (`pipa`)、HyperOS `OS2.0.6.0.UMZRUXM`（RU）、Android 14、
  カーネル `4.19.157-perf-g11e56ad66dc9`；
* ワイヤレスデバッグ経由の Shizuku `13.6.0`；
* SukiSU Nova `v3.0.0`（`versionCode 35000`）。

結果：`/proc/modules` に `kernelsu 421888 1 - Live`、`su -c id` は
`uid=0(root) context=u:r:ksu:s0` を返し、SukiSU Nova は **Работает** と
表示します。手動起動と再起動後の自動起動が検証されました。

## アンインストール

```bash
# reboot first: root and the loaded module disappear
adb uninstall cn.yojigen.ghostlock.pipa
```

再起動後、`/data/local/tmp/ghostlock` と `/data/local/tmp/gl12.log` に
配置されたファイルはシェルから削除できます。SukiSU Nova は通常のアプリと
してアンインストールできます。`/data/adb` の下のファイルは、モジュールが
ロードされていなければ無効です。

## 出典と上流プロジェクト

GhostLock Pipa は独立した上流プロジェクトを組み合わせて改変しています。エクスプロイト移植の派生系統は次のとおりです：

`IonStack/CVE-2026-43499` → `ccp-p/ghostlock-cve-2026-43499-4.19-k40` → `Repobor/ghostlock-cve-2026-43499-4.19-thyme` → `mouyase/ghostlock-cve-2026-43499-4.19-alioth` → `pipa/gl12_pipa.c`

| 上流プロジェクト | リンク | このリポジトリでの役割 | ライセンス |
| --- | --- | --- | --- |
| IonStack/CVE-2026-43499 | [repository](https://github.com/IonStack/CVE-2026-43499) | Linux 6.x 向けのオリジナル PoC。エクスプロイト手法の起源 | Apache-2.0 |
| ccp-p/ghostlock-cve-2026-43499-4.19-k40 | [repository](https://github.com/ccp-p/ghostlock-cve-2026-43499-4.19-k40) | エクスプロイトの Linux 4.19 への最初の移植 | Apache-2.0 |
| Repobor/ghostlock-cve-2026-43499-4.19-thyme | [repository](https://github.com/Repobor/ghostlock-cve-2026-43499-4.19-thyme) | 4.19 向けの perf サイドチャネル経路と SukiSU の適応 | GPL-2.0 |
| mouyase/ghostlock-cve-2026-43499-4.19-alioth | [repository](https://github.com/mouyase/ghostlock-cve-2026-43499-4.19-alioth) | `pipa` へのエクスプロイト移植の直接の上流（`tools/alioth/exploit/gl12.c`） | GPL-2.0 |
| SukiSU-Nova/SukiSU-Nova (`v3.0.0`) | [repository](https://github.com/SukiSU-Nova/SukiSU-Nova) | カーネルモジュールのソース、`ksud`、マネージャー APK | GPL-3.0-or-later |
| tiann/KernelSU | [repository](https://github.com/tiann/KernelSU) | SukiSU カーネル部分の上流 | GPL-2.0 (kernel portion) |
| aosp-mirror/kernel_common (`deprecated/android-4.19-stable`) | [repository](https://github.com/aosp-mirror/kernel_common) | モジュール再ビルド時に使う SELinux ヘッダー | GPL-2.0 |
| RikkaApps/Shizuku-API (`13.1.5`) | [repository](https://github.com/RikkaApps/Shizuku-API) | Android アプリが使う Shizuku API と `ShizukuProvider` | Apache-2.0 |

対象の Linux 4.19.157 カーネルと端末の kheaders は GPL-2.0 です。したがって結合されたカーネルモジュールは GPL-2.0 で配布され、SukiSU-Nova の部分は GPL-3.0-or-later を保持します。コンポーネント一覧とライセンス注記は [NOTICE](NOTICE) にあります。

## ライセンス

GPL-2.0 — [LICENSE](LICENSE) を参照してください。コンポーネントの一覧、
上流プロジェクトとそのライセンスは [NOTICE](NOTICE) に記載されています。

このプロジェクトは Xiaomi、Qualcomm、Google、または上流プロジェクトと
提携、承認、サポートされていません。
