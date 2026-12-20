# GhostLock Pipa

[English](README.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md) · **한국어** · [Deutsch](README.de.md) · [Français](README.fr.md) · [Español](README.es.md) · [Português (Brasil)](README.pt-BR.md) · [Русский](README.ru.md) · [Українська](README.uk.md) · [🤡 Рофлянский](README.rofl.md)

> 재미로 만들었고 **DeepSeek V4.1 Flash**로 바이브 코딩했습니다. 너무 진지하게 받아들이지 마세요 🙂

![vibe coded](https://img.shields.io/badge/vibe--coded-DeepSeek%20V4.1%20Flash-blueviolet)

![License](https://img.shields.io/badge/license-GPL--2.0-blue) ![Android](https://img.shields.io/badge/Android-14-3DDC84?logo=android&logoColor=white) ![Kernel](https://img.shields.io/badge/kernel-4.19.157--perf-informational) ![Device](https://img.shields.io/badge/device-Xiaomi%20Pad%206%20(pipa)-ff6900)

**GhostLock Pipa**는 HyperOS `OS2.0.6.0.UMZRUXM`(Android 14, 커널
`4.19.157-perf-g11e56ad66dc9`)을 실행하는 **Xiaomi Pad 6(`pipa`)**에서
부트로더 잠금 해제 없이 **CVE-2026-43499**(GhostLock)를 통해 임시 root를
얻습니다. 구성은 다음과 같습니다.

* **원탭 앱** — APK를 설치하고, Shizuku를 시작하고, GhostLock Pipa에 접근
  권한을 부여한 뒤 **«Запустить»**(실행)를 누릅니다;
* **하나의 익스플로이트 체인** — `gl12`는 Shizuku의 셸 도메인(uid 2000)에서
  실행되어 커널 메모리에서 root를 얻고, 4.19 커널용으로 빌드된 SukiSU-Nova
  커널 모듈을 로드합니다;
* **작동하는 `su`** — 설정 스크립트가 SukiSU Nova에서 `ksud`를 추출하고,
  SukiSU 허용 목록에 셸 uid를 추가하며, 매니저를 시작합니다;
* **재부팅 후 자동 시작** — `BootReceiver`는 `BOOT_COMPLETED` 후 포그라운드
  러너를 시작하고 최대 60분 동안 Shizuku를 기다립니다;
* **안전 게이트** — 같은 부팅에서 `leak-start` 이후에는 익스플로이트를 다시
  실행하지 않으며, 러너는 낮은 부하를 기다리고 모듈 로드에 실패해도 자동으로
  재시도하지 않습니다;
* **영구적인 것은 없음** — 부트로더 잠금 해제, 파티션 플래싱, dm-verity 변경이
  없습니다. root와 로드된 모듈은 재부팅 시 사라지며, 사용자 앱과 데이터는
  수정되지 않습니다.

> **본인 기기와 보안 연구 용도로만 사용하세요.**
> 이 익스플로이트는 커널 메모리를 다룹니다: **커널 패닉과 재부팅이 발생할 수
> 있습니다**.
> 오프셋은 정확히 `OS2.0.6.0.UMZRUXM`(RU) 빌드 전용입니다. 다른 빌드나
> 모델에서 실행하지 마세요 — 글로벌 `UMZMIXM` 이미지는 `__schedule`과
> `do_ip_setsockopt`가 다릅니다.

## 기능

* CVE-2026-43499를 통한 임시 root — `kernel/locking/rtmutex.c`의 futex-PI
  use-after-free:
  * perf 샘플링으로 KASLR 슬라이드와 `current`를 유출합니다;
  * 댕글링된 `struct rt_mutex_waiter`가 `rb_erase_cached()`를 통해 8바이트
    커널 쓰기를 제공합니다;
  * 이 쓰기는 `selinux_state.enforcing`을 지우고 `current->cred`를
    `&init_cred`로 교체합니다.
* SukiSU-Nova 커널 모듈 `kernelsu-pipa.ko`는 기기의 kheaders와 SukiSU-Nova
  v3.0.0 소스에 작은 4.19 호환 레이어를 더해 kbuild 없이
  `4.19.157-perf`용으로 빌드되었습니다.
* 최소 Android 앱(`cn.yojigen.ghostlock.pipa`, minSdk 30, targetSdk 34):
  * 실시간 로그와 상태가 있는 포그라운드 `RunnerService`;
  * Shizuku 셸 도메인(uid 2000)의 `UserService` — 앱 도메인은
    `perf_event_open`을 차단하므로 익스플로이트는 셸에서 실행됩니다;
  * `gl12`, `kernelsu-pipa.ko`, `ksu-setup-app.sh` 및 SukiSU Nova가 설치되어
    있지 않으면 번들 `SukiSU.apk`를 `/data/local/tmp/ghostlock`에 배치합니다;
  * 실행 전에 `loadavg <= 3.0`을 기다립니다(`pipa`에서는 D 상태 스레드 때문에
    유휴 시 1분 평균이 약 2.2–3.0에 머뭅니다);
  * `su -c id`로 결과를 확인합니다.
* 자동 시작: `BOOT_COMPLETED`에서 `BootReceiver`가 `RunnerService`를 시작하고
  최대 60분 동안 Shizuku와 해당 권한을 기다립니다. Shizuku가 권한을 요청하면
  GhostLock Pipa를 열어 확인하세요.
* APK 흐름에는 `rootd`가 없습니다: `ksu-setup-app.sh`는 일반 `ksud`를
  사용하며 사용자 0이 잠금 해제된 경우에만 SukiSU Nova를 시작합니다. adb 전용
  스크립트 `ksu-setup-pipa.sh`는 디버깅을 위해 분리된 root 명령 채널을 추가로
  만듭니다.

## 요구 사항

* **HyperOS `OS2.0.6.0.UMZRUXM`**(RU), Android 14, 커널
  `4.19.157-perf-g11e56ad66dc9`가 있는 **Xiaomi Pad 6(`pipa`)**;
* 무선 디버깅으로 시작한
  [Shizuku](https://shizuku.rikka.app/download/) `13.6.0`;
* SukiSU Nova `v3.0.0`(`com.sukisu.nova`) — 설치되어 있지 않으면 APK에
  `SukiSU.apk`가 포함되어 있으며 첫 실행 중에 설치합니다;
* APK 설치용 adb(또는 태블릿의 파일 관리자)와 Shizuku 시작용 무선 디버깅.

`pipa/target_pipa.h`의 오프셋은 정확한 RU 펌웨어 이미지에 묶여 있으며 글로벌
빌드나 다른 커널로 이식할 수 없습니다.

## 설치

[releases](https://github.com/emflekw/ghostlock-pipa/releases)에서 APK를
다운로드하거나 저장소의 사본을 설치하세요:

```bash
adb install -r pipa/apk/ghostlock-pipa-1.0.apk
```

## 바로 사용할 수 있는 패키지

미리 빌드된 파일은
[releases](https://github.com/emflekw/ghostlock-pipa/releases)에서 사용할 수
있습니다:

* `ghostlock-pipa-1.0.apk` — Android 앱(version name `pipa-1.0`, version code
  1)으로 `gl12`, `kernelsu-pipa.ko`, `ksu-setup-app.sh`, `SukiSU.apk`가
  포함되어 있습니다;
* `SHA256SUMS` — 릴리스 파일용 체크섬.

저장소에는 `pipa/apk/ghostlock-pipa-1.0.apk`와 미리 빌드된
`pipa/lkm/kernelsu-pipa.ko`도 들어 있습니다.

| 파일 | SHA-256 |
| --- | --- |
| `ghostlock-pipa-1.0.apk` | `24d17913f599aabcc8db6f1b5ca5073877beabeb7deee78689b26f36d9922c0a` |
| `kernelsu-pipa.ko` | `ebca8d7be3a728e8da45260567e5ea18521be053aeccf0ec893d213c89888731` |

APK는 Play/업로드 키가 아닌 디버그 키스토어로 서명되었습니다.

## 사용법

1. Shizuku를 설치하고 시작한 뒤(무선 디버깅이 페어링되고 실행 중이어야 함)
   **GhostLock Pipa**에 Shizuku 접근 권한을 부여하세요.
2. **GhostLock Pipa**를 열고, 요청되면 알림을 허용한 뒤
   **«Запустить»**를 누르세요. 러너는 Shizuku를 기다리고, 파일을
   `/data/local/tmp/ghostlock`에 배치하고, 부하가 `<= 3.0`으로 떨어질 때까지
   기다린 뒤 다음을 실행합니다:

   ```
   gl12 sukisu kernelsu-pipa.ko ksu-setup-app.sh [SukiSU.apk]
   ```
3. 성공하면 SukiSU Nova에 **Работает**가 표시되고 `su`가 작동합니다:

   ```bash
   adb shell su -c id
   # uid=0(root) context=u:r:ksu:s0
   ```

4. root와 모듈을 제거하려면 재부팅하세요. 재부팅을 넘어 커널에 남는 것은
   없습니다.

### 재부팅 후 자동 시작

재부팅 후 `BootReceiver`는 `BOOT_COMPLETED`를 받고 `RunnerService`를
시작하며, 이는 최대 60분 동안 Shizuku와 해당 권한을 기다립니다. 이 펌웨어에서는
Shizuku가 재부팅 후 스스로 다시 시작하지 않으므로, 부팅할 때마다 한 번
**Shizuku → Запустить**를 여세요. 그 후 GhostLock Pipa가 셸 서비스를
연결하고, 낮은 부하를 기다린 뒤 추가 탭 없이 `gl12`를 시작합니다. Shizuku가
권한을 요청하면 GhostLock Pipa를 열어 확인하세요.

### 안전 게이트

* **한 번의 부팅에서 `leak-start` 후 두 번째 실행 금지.** 실행 전에 러너는
  `/proc/sys/kernel/random/boot_id`,
  `/data/local/tmp/ghostlock/last-boot` 스탬프, `/data/local/tmp/gl12.log`,
  `/data/local/tmp/ghostlock/.running` 잠금 디렉터리를 확인합니다. 로그에
  현재 부팅의 `leak-start`가 있으면 재부팅할 때까지 추가 실행이 거부됩니다.
  이전 시도가 `leak-start` 전에 종료되었다면 다른 시도가 여전히 허용됩니다.
* **실패 시 자동 재시도 없음.** 모듈이 로드되지 않으면 앱은 재부팅을
  요청하고 스스로 다시 시도하지 않습니다.
* **부하 임계값 `loadavg <= 3.0`.** `pipa`는 결코 완전히 유휴 상태가 되지
  않습니다: longpress, `hdcp_2x`, `dp_hcp2p2`가 1분 평균을 약 2.2–3.0으로
  유지합니다. 러너는 부하가 떨어질 때까지 최대 20분 기다리고, 그렇지 않으면
  중단합니다.
* **Shizuku 셸 도메인 전용(uid 2000).** 앱 도메인은 `gl12`에 필요한
  `perf_event_open`을 차단하므로 익스플로이트는 셸의 Shizuku `UserService`를
  통해 실행됩니다.
* **APK 흐름에 `rootd` 없음.** `ksu-setup-app.sh`는 SukiSU Nova의 `ksud`를
  사용하고 uid 2000을 허용 목록에 추가합니다.
* **설계상 임시적.** 재부팅 후 모듈과 root는 사라집니다. SukiSU 파일
  (`/data/adb/ksud`, `/data/adb/ksu/bin`), `/data/local/tmp/ghostlock`,
  `/data/local/tmp/gl12.log`는 디스크에 남을 수 있지만, 로드된 모듈이 없으면
  root를 부여하지 않습니다.

## 작동 방식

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

* **익스플로이트** — `pipa/gl12_pipa.c`는 `tools/alioth/exploit/gl12.c`에서
  파생된 GhostLock의 `pipa` 이식본입니다. `do_ip_setsockopt`를 사용해 커널
  스택의 댕글링된 waiter를 덮어쓰고, rtmutex PI 체인에서
  `rb_erase_cached()`를 트리거하여 8바이트 쓰기를 얻습니다. 모든 이미지
  오프셋은 펌웨어 해시와 디스어셈블리 메모와 함께 `pipa/target_pipa.h`에
  있습니다.
* **커널 모듈** — `pipa/lkm/`은 kbuild 없이 SukiSU-Nova v3.0.0에서
  `kernelsu-pipa.ko`를 빌드합니다: 기기의 kheaders가 생성된 헤더를 제공하고,
  4.19 호환 심/패치가 나머지를 처리합니다. `mod_glue.c`가 모듈 메타데이터와
  vermagic을 제공합니다.
* **Android 앱** — `RunnerService`가 모든 장시간 작업을 맡아 에셋을 배치하고,
  셸 `UserService`를 통해 `gl12`를 실행하며, `moduleLoaded()`와 `su -c id`로
  결과를 확인합니다. `BootReceiver`는 `BOOT_COMPLETED`에서 러너를
  트리거하기만 합니다.

### 저장소 구성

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

## 빌드

### APK

앱은 Gradle 없이 빌드됩니다. JDK 17, Android SDK build-tools(`aapt2`, `d8`,
`zipalign`, `apksigner`), `android.jar`(API 34), Shizuku API 13.1.5
jars(`api`, `provider`, `aidl`, `shared`), 그리고
`org.jetbrains:annotations:1.3.0`이 필요합니다.

```bash
bash pipa/android/build-apk.sh
```

기본적으로 스크립트는 JDK, SDK, build-tools, 플랫폼 및 종속성에
`.tmp/android-build`를, 서명에 `.tmp/android-build/debug.keystore`를, 번들
매니저 APK에 `.tmp/apk/SukiSU_Nova_v3.0.0_35000-arm64-v8a-release.apk`를
사용합니다. 경로는 `ANDROID_BUILD_DIR`, `ANDROID_DEPS`, `JAVA_HOME`,
`ANDROID_BUILD_TOOLS`, `ANDROID_JAR`, `KERNELSU_KO`, `SUKISU_APK`로 재정의할
수 있습니다. `SUKISU_APK`가 없으면 APK는 번들 매니저 없이 빌드되며 SukiSU
Nova가 이미 설치되어 있다고 가정합니다.

### 커널 모듈

`pipa/lkm/build.sh`는 SukiSU-Nova v3.0.0 소스, 기기 kheaders, 그리고 부분
`aosp-mirror/kernel_common` 트리(브랜치 `deprecated/android-4.19-stable`)에서
`kernelsu-pipa.ko`를 다시 빌드합니다. 이러한 입력은 저장소에 포함되어 있지
않으며, 미리 빌드된 모듈만 포함되어 있습니다.

```bash
NDK=/path/to/android-ndk \
SUKISU_SRC=/path/to/SukiSU-Nova \
KH=/path/to/kheaders \
TREE=/path/to/kernel_common \
bash pipa/lkm/build.sh
```

컴파일러는 `-ffile-prefix-map=$ROOT=.`로 호출되므로 로컬 빌드 경로가
`__FILE__`이나 디버그 정보에 들어가지 않습니다. 링크 후 `check-exports.sh`는
모듈의 모든 정의되지 않은 심볼을 `.tmp/pipa_kallsyms.txt`에 배치된 기기
`/proc/kallsyms` 덤프의 내보내기와 비교합니다:

```bash
bash pipa/lkm/check-exports.sh pipa/lkm/kernelsu-pipa.ko .tmp/pipa_kallsyms.txt
```

### 헬퍼 바이너리

`pipa/gl12`, `pipa/samptest`, `pipa/stackprobe`는 정적으로 링크된 aarch64
바이너리이며, 소스는 각 바이너리 옆에 있습니다. 미리 빌드된 바이너리는 이미
저장소에 들어 있습니다.

## 다른 펌웨어로 포팅(AI 지원)

포함된 오프셋은 `OS2.0.6.0.UMZRUXM`(RU)에 묶여 있습니다. GhostLock Pipa를
같은 **Xiaomi Pad 6(`pipa`)**의 다른 펌웨어 빌드에 맞추려면 오프셋 프로필과
스택 지오메트리를 해당 빌드의 커널 이미지에서 다시 도출한 뒤 기기에서
검증해야 합니다. 이는 리버스 엔지니어링 작업입니다: AI 어시스턴트가 속도를
높일 수는 있지만 검증을 대신할 수 없으며, 잘못된 오프셋은 태블릿의 커널
패닉이나 재부팅을 일으킬 수 있습니다.

### 필요한 것

* USB 디버깅이 활성화되어 컴퓨터에 연결되고 `adb devices`에 표시되는 본인의
  Xiaomi Pad 6(`pipa`);
* 실행 중인 Shizuku `13.6.0`(읽기 전용 프로브 바이너리용);
* 태블릿에 설치된 펌웨어와 **정확히 일치하는** OTA / boot 이미지(같은 지역 및
  증분 빌드), 그리고 커널 `Image`를 추출할 방법(예: `payload.bin`용
  `payload-dumper-go`);
* 프로젝트와 파일에 접근할 수 있는 AI 어시스턴트: 컴퓨터에 터미널이 있는
  코딩 에이전트, 또는 저장소 아카이브와 커널 이미지를 업로드하는 채팅.

### 단계

1. **펌웨어를 식별합니다.** 기기에서 실제로 실행 중인 내용을 기록하세요:

   ```bash
   adb shell 'uname -a; getprop ro.build.display.id; getprop ro.build.version.incremental; getprop ro.product.device'
   ```

   커널 배너와 빌드 번호는 분석할 이미지와 일치해야 합니다. 다른 빌드나
   지역의 이미지를 사용하지 마세요.

2. **커널 이미지를 추출합니다.** 해당 값과 일치하는 OTA를 다운로드하고,
   `payload.bin`에서 `boot` 파티션 커널을 꺼내 필요하면 원시 arm64 `Image`로
   압축을 해제하세요. SHA-256과 내부의 `Linux version ...` 배너를 확인하세요.

3. **입력을 배치합니다.** 커널 이미지는 git 밖(예: `.tmp/port/`)에 두고,
   선택적으로 기기의 `/proc/kallsyms` 덤프를 추가하세요. AI에 터미널 접근
   권한이 없으면 프로젝트 아카이브와 이미지를 함께 업로드하세요.

4. **AI에게 포팅을 도출해 달라고 요청합니다.** 아래 프롬프트를 그대로
   붙여넣으세요. 새 대상 헤더, 주소/디스어셈블리가 포함된 증거 표, 추측한
   숫자 대신 명시적인 미검증 항목을 요구합니다.

5. **먼저 읽기 전용으로 검증합니다.** diff를 검토하고 헬퍼 바이너리를
   빌드하세요. Shizuku 셸(uid 2000)에서 `samptest`와 `stackprobe`를 실행하고
   KASLR 슬라이드, `current` 유출, 스택 지오메트리를 도출한 상수와 비교하세요.
   읽기 전용 프로브가 일치하는 경우에만 본인 기기에서 부팅당 한 번 쓰기 단계를
   시도해야 합니다.

### AI 어시스턴트용 프롬프트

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

## 제한 사항

* HyperOS `OS2.0.6.0.UMZRUXM`(RU) 및 커널 `4.19.157-perf-g11e56ad66dc9`가
  있는 Xiaomi Pad 6(`pipa`)에서만 작동합니다. 글로벌 `UMZMIXM` 빌드와 다른
  커널은 지원되지 않습니다.
* root는 임시적입니다: 재부팅하면 모듈과 root 접근이 제거됩니다. 영구적인
  root는 없습니다.
* 익스플로이트는 커널 메모리를 건드리므로 커널 패닉이나 예기치 않은 재부팅이
  발생할 수 있습니다.
* 이 펌웨어에서는 Shizuku가 재부팅 후 자동으로 시작되지 않으므로, 자동
  시작이 계속되려면 재부팅할 때마다 Shizuku를 한 번 수동으로 시작해야 합니다.
* 이 펌웨어의 유휴 부하 평균은 `3.0` 임계값에 가까운 약 2.2–3.0입니다. 20분
  이내에 부하가 떨어지지 않으면 실행이 중단됩니다.
* APK는 디버그 키로 서명되었습니다. 다른 키스토어로 빌드한 APK는 제자리
  업데이트로 설치되지 않습니다.
* `su`는 로드된 모듈에서 SukiSU Nova가 제공합니다. 모듈이 없으면
  `/data/adb` 아래에 남은 파일은 root를 부여하지 않습니다.

## 테스트 환경

* Xiaomi Pad 6(`pipa`), HyperOS `OS2.0.6.0.UMZRUXM`(RU), Android 14, 커널
  `4.19.157-perf-g11e56ad66dc9`;
* 무선 디버깅을 통한 Shizuku `13.6.0`;
* SukiSU Nova `v3.0.0`(`versionCode 35000`).

결과: `/proc/modules`에 `kernelsu 421888 1 - Live`, `su -c id`는
`uid=0(root) context=u:r:ksu:s0`를 반환하고, SukiSU Nova는 **Работает**를
표시합니다. 수동 실행과 재부팅 후 자동 시작이 검증되었습니다.

## 제거

```bash
# reboot first: root and the loaded module disappear
adb uninstall cn.yojigen.ghostlock.pipa
```

재부팅 후 셸에서 `/data/local/tmp/ghostlock`과 `/data/local/tmp/gl12.log`에
배치된 파일을 제거할 수 있습니다. SukiSU Nova는 일반 앱처럼 제거할 수 있으며,
`/data/adb` 아래의 파일은 로드된 모듈 없이는 아무 효과가 없습니다.

## 출처 및 업스트림 프로젝트

GhostLock Pipa는 독립적인 업스트림 프로젝트를 결합하고 개작합니다. 익스플로이트 포팅의 파생 계보는 다음과 같습니다:

`IonStack/CVE-2026-43499` → `ccp-p/ghostlock-cve-2026-43499-4.19-k40` → `Repobor/ghostlock-cve-2026-43499-4.19-thyme` → `mouyase/ghostlock-cve-2026-43499-4.19-alioth` → `pipa/gl12_pipa.c`

| 업스트림 프로젝트 | 링크 | 이 저장소에서의 역할 | 라이선스 |
| --- | --- | --- | --- |
| IonStack/CVE-2026-43499 | [repository](https://github.com/IonStack/CVE-2026-43499) | Linux 6.x용 원본 PoC; 익스플로이트 기법의 기원 | Apache-2.0 |
| ccp-p/ghostlock-cve-2026-43499-4.19-k40 | [repository](https://github.com/ccp-p/ghostlock-cve-2026-43499-4.19-k40) | 익스플로이트의 Linux 4.19 최초 포팅 | Apache-2.0 |
| Repobor/ghostlock-cve-2026-43499-4.19-thyme | [repository](https://github.com/Repobor/ghostlock-cve-2026-43499-4.19-thyme) | 4.19용 perf 부채널 경로와 SukiSU 적응 | GPL-2.0 |
| mouyase/ghostlock-cve-2026-43499-4.19-alioth | [repository](https://github.com/mouyase/ghostlock-cve-2026-43499-4.19-alioth) | `pipa` 익스플로이트 포팅의 직접 업스트림(`tools/alioth/exploit/gl12.c`) | GPL-2.0 |
| SukiSU-Nova/SukiSU-Nova (`v3.0.0`) | [repository](https://github.com/SukiSU-Nova/SukiSU-Nova) | 커널 모듈 소스, `ksud`, 관리자 APK | GPL-3.0-or-later |
| tiann/KernelSU | [repository](https://github.com/tiann/KernelSU) | SukiSU 커널 부분의 업스트림 | GPL-2.0 (kernel portion) |
| aosp-mirror/kernel_common (`deprecated/android-4.19-stable`) | [repository](https://github.com/aosp-mirror/kernel_common) | 모듈 재빌드에 쓰이는 SELinux 헤더 | GPL-2.0 |
| RikkaApps/Shizuku-API (`13.1.5`) | [repository](https://github.com/RikkaApps/Shizuku-API) | Android 앱이 사용하는 Shizuku API와 `ShizukuProvider` | Apache-2.0 |

대상 Linux 4.19.157 커널과 기기의 kheaders는 GPL-2.0입니다. 따라서 결합된 커널 모듈은 GPL-2.0으로 배포되며, SukiSU-Nova 부분은 GPL-3.0-or-later를 유지합니다. 전체 구성요소 목록과 라이선스 고지는 [NOTICE](NOTICE)에 있습니다.

## 라이선스

GPL-2.0 — [LICENSE](LICENSE)를 참조하세요. 구성 요소 목록, 업스트림 프로젝트
및 라이선스는 [NOTICE](NOTICE)에 나와 있습니다.

이 프로젝트는 Xiaomi, Qualcomm, Google 또는 업스트림 프로젝트와 제휴하거나,
이들의 보증 또는 지원을 받지 않습니다.
