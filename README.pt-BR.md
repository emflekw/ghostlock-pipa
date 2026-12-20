# GhostLock Pipa

[English](README.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Español](README.es.md) · **Português (Brasil)** · [Русский](README.ru.md) · [Українська](README.uk.md) · [🤡 Рофлянский](README.rofl.md)

> Feito por diversão e vibe-coded com **DeepSeek V4.1 Flash**. Não leve muito a sério 🙂

![vibe coded](https://img.shields.io/badge/vibe--coded-DeepSeek%20V4.1%20Flash-blueviolet)

![License](https://img.shields.io/badge/license-GPL--2.0-blue) ![Android](https://img.shields.io/badge/Android-14-3DDC84?logo=android&logoColor=white) ![Kernel](https://img.shields.io/badge/kernel-4.19.157--perf-informational) ![Device](https://img.shields.io/badge/device-Xiaomi%20Pad%206%20(pipa)-ff6900)

**GhostLock Pipa** obtém root temporário no **Xiaomi Pad 6 (`pipa`)** com
HyperOS `OS2.0.6.0.UMZRUXM` (Android 14, kernel
`4.19.157-perf-g11e56ad66dc9`) via **CVE-2026-43499** (GhostLock), sem
desbloquear o bootloader. Ele tem:

* **um app de um toque** — instale o APK, inicie o Shizuku, conceda ao
  GhostLock Pipa acesso e pressione **«Запустить»** (Executar);
* **uma cadeia de exploit** — o `gl12` roda no domínio shell do Shizuku (uid
  2000), obtém root na memória do kernel e carrega um módulo de kernel
  SukiSU-Nova compilado para o kernel 4.19;
* **um `su` funcional** — o script de setup extrai o `ksud` do SukiSU Nova,
  adiciona o uid do shell à allowlist do SukiSU e inicia o gerenciador;
* **início automático após reinicialização** — o `BootReceiver` inicia o runner
  em primeiro plano após `BOOT_COMPLETED` e espera pelo Shizuku por até 60
  minutos;
* **travas de segurança** — o exploit nunca é executado novamente após
  `leak-start` na mesma inicialização, o runner espera por carga baixa e nunca
  tenta novamente de forma automática após uma falha no carregamento do módulo;
* **nada permanente** — sem desbloqueio de bootloader, sem gravação de
  partições, sem alterações no dm-verity. O root e o módulo carregado
  desaparecem na reinicialização; os apps do usuário e seus dados não são
  modificados.

> **Apenas para o seu próprio dispositivo e pesquisa de segurança.**
> O exploit mexe na memória do kernel: **kernel panic e reinicialização são possíveis**.
> Os offsets valem apenas para a build exata `OS2.0.6.0.UMZRUXM` (RU). Não o
> execute em outras builds ou modelos — a imagem global `UMZMIXM` difere em
> `__schedule` e `do_ip_setsockopt`.

## Recursos

* Root temporário via CVE-2026-43499 — um use-after-free de futex-PI em
  `kernel/locking/rtmutex.c`:
  * a amostragem perf vaza o slide do KASLR e `current`;
  * um `struct rt_mutex_waiter` pendurado fornece uma escrita de 8 bytes no
    kernel através de `rb_erase_cached()`;
  * a escrita zera `selinux_state.enforcing` e substitui `current->cred` por
    `&init_cred`.
* Módulo de kernel SukiSU-Nova `kernelsu-pipa.ko` compilado para `4.19.157-perf`
  sem kbuild, a partir dos kheaders do próprio dispositivo e dos fontes do
  SukiSU-Nova v3.0.0 com uma pequena camada de compatibilidade para 4.19.
* App Android mínimo (`cn.yojigen.ghostlock.pipa`, minSdk 30, targetSdk 34):
  * `RunnerService` em primeiro plano com log ao vivo e status;
  * `UserService` no domínio shell do Shizuku (uid 2000) — o domínio do app
    bloqueia `perf_event_open`, então o exploit roda a partir do shell;
  * extrai `gl12`, `kernelsu-pipa.ko`, `ksu-setup-app.sh` e, se o SukiSU Nova
    não estiver instalado, o `SukiSU.apk` embutido em
    `/data/local/tmp/ghostlock`;
  * espera `loadavg <= 3.0` antes de iniciar (no `pipa` a média de 1 minuto em
    ociosidade fica em torno de 2.2–3.0 por causa de threads em estado D);
  * verifica o resultado com `su -c id`.
* Início automático: o `BootReceiver` em `BOOT_COMPLETED` inicia o
  `RunnerService`, que espera até 60 minutos pelo Shizuku e sua permissão. Se o
  Shizuku pedir permissão, abra o GhostLock Pipa e confirme.
* Sem `rootd` no fluxo do APK: `ksu-setup-app.sh` usa o `ksud` regular e inicia
  o SukiSU Nova somente quando o usuário 0 está desbloqueado. O script apenas
  para adb `ksu-setup-pipa.sh` também cria um canal de comandos root
  desconectado para depuração.

## Requisitos

* **Xiaomi Pad 6 (`pipa`)** com **HyperOS `OS2.0.6.0.UMZRUXM`** (RU), Android
  14, kernel `4.19.157-perf-g11e56ad66dc9`;
* [Shizuku](https://shizuku.rikka.app/download/) `13.6.0`, iniciado por
  depuração sem fio;
* SukiSU Nova `v3.0.0` (`com.sukisu.nova`) — se não estiver instalado, o APK
  inclui `SukiSU.apk` e o instala durante a primeira execução;
* adb (ou um gerenciador de arquivos no tablet) para instalar o APK, e
  depuração sem fio para iniciar o Shizuku.

Os offsets em `pipa/target_pipa.h` estão vinculados à imagem exata do firmware
RU; não são portáveis para a build global ou outros kernels.

## Instalação

Baixe o APK em [releases](https://github.com/emflekw/ghostlock-pipa/releases)
ou instale a cópia do repositório:

```bash
adb install -r pipa/apk/ghostlock-pipa-1.0.apk
```

## Pacotes prontos

Arquivos pré-compilados estão disponíveis em
[releases](https://github.com/emflekw/ghostlock-pipa/releases):

* `ghostlock-pipa-1.0.apk` — app Android (version name `pipa-1.0`, version code
  1) com `gl12`, `kernelsu-pipa.ko`, `ksu-setup-app.sh` e `SukiSU.apk`
  embutidos;
* `SHA256SUMS` — checksums dos arquivos do release.

O repositório também contém `pipa/apk/ghostlock-pipa-1.0.apk` e o
`pipa/lkm/kernelsu-pipa.ko` pré-compilado.

| Arquivo | SHA-256 |
| --- | --- |
| `ghostlock-pipa-1.0.apk` | `24d17913f599aabcc8db6f1b5ca5073877beabeb7deee78689b26f36d9922c0a` |
| `kernelsu-pipa.ko` | `ebca8d7be3a728e8da45260567e5ea18521be053aeccf0ec893d213c89888731` |

O APK é assinado com uma debug keystore, e não com uma chave Play/upload.

## Uso

1. Instale e inicie o Shizuku (a depuração sem fio deve estar pareada e ativa),
   depois conceda ao **GhostLock Pipa** acesso ao Shizuku.
2. Abra o **GhostLock Pipa**, permita notificações se solicitado e pressione
   **«Запустить»**. O runner espera pelo Shizuku, extrai os arquivos em
   `/data/local/tmp/ghostlock`, espera a carga cair para `<= 3.0` e executa:

   ```
   gl12 sukisu kernelsu-pipa.ko ksu-setup-app.sh [SukiSU.apk]
   ```
3. Em caso de sucesso, o SukiSU Nova mostra **«Работает»** e o `su` funciona:

   ```bash
   adb shell su -c id
   # uid=0(root) context=u:r:ksu:s0
   ```

4. Reinicie para remover o root e o módulo. Nada persiste no kernel entre
   reinicializações.

### Início automático após reinicialização

Após uma reinicialização, o `BootReceiver` recebe `BOOT_COMPLETED` e inicia o
`RunnerService`, que espera até 60 minutos pelo Shizuku e sua permissão. Neste
firmware o Shizuku não reinicia sozinho após uma reinicialização, então abra
**Shizuku → Запустить** uma vez após cada inicialização; depois disso o
GhostLock Pipa conecta o serviço shell, espera por carga baixa e inicia o
`gl12` sem outro toque. Se o Shizuku pedir permissão, abra o GhostLock Pipa e
confirme.

### Travas de segurança

* **Nenhuma segunda execução após `leak-start` em uma inicialização.** Antes de
  iniciar, o runner verifica `/proc/sys/kernel/random/boot_id`, o carimbo
  `/data/local/tmp/ghostlock/last-boot`, `/data/local/tmp/gl12.log` e o diretório
  de lock `/data/local/tmp/ghostlock/.running`. Se o log contiver `leak-start`
  para a inicialização atual, qualquer nova execução é recusada até reiniciar.
  Se uma tentativa anterior morreu antes de `leak-start`, outra tentativa ainda
  é permitida.
* **Sem novas tentativas automáticas em caso de falha.** Se o módulo não
  carregou, o app pede uma reinicialização e não tenta novamente sozinho.
* **Limiar de carga `loadavg <= 3.0`.** O `pipa` nunca fica realmente ocioso:
  longpress, `hdcp_2x` e `dp_hcp2p2` mantêm a média de 1 minuto em torno de
  2.2–3.0. O runner espera até 20 minutos pela queda da carga e aborta caso
  contrário.
* **Apenas domínio shell do Shizuku (uid 2000).** O domínio do app bloqueia
  `perf_event_open`, que o `gl12` precisa, então o exploit roda por meio de um
  `UserService` do Shizuku no shell.
* **Sem `rootd` no fluxo do APK.** `ksu-setup-app.sh` usa o `ksud` do SukiSU
  Nova e adiciona o uid 2000 à allowlist.
* **Temporário por design.** Após reiniciar, o módulo e o root somem. Arquivos
  do SukiSU (`/data/adb/ksud`, `/data/adb/ksu/bin`),
  `/data/local/tmp/ghostlock` e `/data/local/tmp/gl12.log` podem permanecer no
  disco, mas sem o módulo carregado não concedem root.

## Como funciona

```
BootReceiver / botão «Запустить»
        │
        ▼
RunnerService (primeiro plano, espera pelo Shizuku até 60 min)
        │  Shizuku UserService no shell (uid 2000)
        ▼
gl12 sukisu <ko> <setup.sh> [SukiSU.apk]   (uma vez após leak-start por inicialização)
        │
        ├─ amostragem perf: slide do KASLR + current
        ├─ futex PI UAF: escrita de 8 bytes no kernel
        ├─ selinux_state.enforcing = 0
        ├─ current->cred = &init_cred
        ├─ init_module(kernelsu-pipa.ko)
        └─ ksu-setup-app.sh:
              extrai ksud do SukiSU Nova,
              adiciona o shell (uid 2000) à allowlist,
              inicia o gerenciador quando o usuário 0 está desbloqueado
```

* **Exploit** — `pipa/gl12_pipa.c` é um port do GhostLock para o `pipa`,
  derivado de `tools/alioth/exploit/gl12.c`. Ele usa `do_ip_setsockopt` para
  sobrescrever o waiter pendurado na pilha do kernel, dispara
  `rb_erase_cached()` na cadeia PI do rtmutex e obtém a escrita de 8 bytes.
  Todos os offsets da imagem estão em `pipa/target_pipa.h`, com o hash do
  firmware e notas de desmontagem.
* **Módulo de kernel** — `pipa/lkm/` compila `kernelsu-pipa.ko` a partir do
  SukiSU-Nova v3.0.0 sem kbuild: os kheaders do dispositivo fornecem os
  headers gerados e shims/patches de compatibilidade para 4.19 cobrem o resto.
  `mod_glue.c` fornece os metadados do módulo e o vermagic.
* **App Android** — o `RunnerService` concentra todo o trabalho longo, extrai
  os assets, executa o `gl12` por meio de um `UserService` shell e verifica o
  resultado com `moduleLoaded()` e `su -c id`. O `BootReceiver` apenas dispara
  o runner em `BOOT_COMPLETED`.

### Estrutura do repositório

```
pipa/
  gl12, gl12_pipa.c            binário e fonte do exploit
  target_pipa.h                offsets e proveniência para OS2.0.6.0.UMZRUXM
  samptest, samptest.c         auxiliar de teste da amostragem perf
  stackprobe, stackprobe_pipa.c sonda somente leitura da geometria da pilha do kernel
  ksu-setup-app.sh             setup usado pelo APK (sem rootd)
  ksu-setup-pipa.sh            setup para o cenário adb (rootd, depuração)
  lkm/                         script de build do módulo, compat 4.19, fontes, .ko pré-compilado
  android/                     fontes do app Android e build-apk.sh
  apk/ghostlock-pipa-1.0.apk   APK pré-compilado
kernel.config                  configuração do kernel do dispositivo alvo
NOTICE                         inventário de componentes e licenças upstream
LICENSE                        GNU GPL v2
```

## Compilação

### APK

O app é compilado sem Gradle. Você precisa de JDK 17, Android SDK
build-tools (`aapt2`, `d8`, `zipalign`, `apksigner`), um `android.jar`
(API 34) e os jars do Shizuku API 13.1.5 (`api`, `provider`, `aidl`, `shared`)
mais `org.jetbrains:annotations:1.3.0`.

```bash
bash pipa/android/build-apk.sh
```

Por padrão o script usa `.tmp/android-build` para o JDK, SDK, build-tools,
plataforma e dependências, `.tmp/android-build/debug.keystore` para assinatura e
`.tmp/apk/SukiSU_Nova_v3.0.0_35000-arm64-v8a-release.apk` para o APK do
gerenciador embutido. Substitua os caminhos com `ANDROID_BUILD_DIR`,
`ANDROID_DEPS`, `JAVA_HOME`, `ANDROID_BUILD_TOOLS`, `ANDROID_JAR`,
`KERNELSU_KO` e `SUKISU_APK`. Sem `SUKISU_APK` o APK é compilado sem o
gerenciador embutido e espera que o SukiSU Nova já esteja instalado.

### Módulo de kernel

`pipa/lkm/build.sh` recompila `kernelsu-pipa.ko` a partir dos fontes do
SukiSU-Nova v3.0.0, dos kheaders do dispositivo e de uma árvore parcial do
`aosp-mirror/kernel_common` (branch `deprecated/android-4.19-stable`). Essas
entradas não são distribuídas no repositório; o módulo pré-compilado é.

```bash
NDK=/path/to/android-ndk \
SUKISU_SRC=/path/to/SukiSU-Nova \
KH=/path/to/kheaders \
TREE=/path/to/kernel_common \
bash pipa/lkm/build.sh
```

O compilador é invocado com `-ffile-prefix-map=$ROOT=.` para que caminhos
locais de compilação não acabem em `__FILE__` ou nas informações de depuração.
Após a linkagem, `check-exports.sh` compara cada símbolo indefinido do módulo
com as exportações de um dump de `/proc/kallsyms` do dispositivo colocado em
`.tmp/pipa_kallsyms.txt`:

```bash
bash pipa/lkm/check-exports.sh pipa/lkm/kernelsu-pipa.ko .tmp/pipa_kallsyms.txt
```

### Binários auxiliares

`pipa/gl12`, `pipa/samptest` e `pipa/stackprobe` são binários aarch64
linkados estaticamente; seus fontes estão ao lado deles. Os binários
pré-compilados já estão no repositório.

## Portar para outro firmware (com assistência de IA)

Os offsets fornecidos estão vinculados a `OS2.0.6.0.UMZRUXM` (RU). Para adaptar
o GhostLock Pipa a outra build de firmware no mesmo **Xiaomi Pad 6 (`pipa`)**,
o perfil de offsets e a geometria da pilha devem ser re-derivados da imagem de
kernel dessa build e depois verificados no dispositivo. Isso é trabalho de
engenharia reversa: um assistente de IA pode acelerá-lo, mas não substitui a
verificação, e um offset errado pode causar kernel panic ou reiniciar o tablet.

### O que você precisa

* seu próprio Xiaomi Pad 6 (`pipa`) com depuração USB ativada, conectado ao
  computador e visível em `adb devices`;
* Shizuku `13.6.0` em execução (para os binários de sonda somente leitura);
* a **exata** OTA / imagem de boot do firmware instalado no tablet (mesma
  região e build incremental), além de uma forma de extrair seu kernel `Image`
  (por exemplo `payload-dumper-go` para `payload.bin`);
* o projeto mais um assistente de IA com acesso aos arquivos: um agente de
  código com terminal no computador, ou um chat onde você envie o arquivo do
  repositório e a imagem do kernel.

### Passos

1. **Identifique o firmware.** Registre o que o dispositivo realmente executa:

   ```bash
   adb shell 'uname -a; getprop ro.build.display.id; getprop ro.build.version.incremental; getprop ro.product.device'
   ```

   O banner do kernel e o número da build devem corresponder à imagem que você
   vai analisar; não use uma imagem de outra build ou região.

2. **Extraia a imagem do kernel.** Baixe a OTA correspondente a esses valores,
   extraia o kernel da partição `boot` de `payload.bin` e descompacte-o para um
   `Image` arm64 bruto, se necessário. Verifique o SHA-256 e o banner
   `Linux version ...` dentro dela.

3. **Prepare as entradas.** Mantenha a imagem do kernel fora do git (por
   exemplo em `.tmp/port/`); opcionalmente adicione um dump de `/proc/kallsyms`
   do dispositivo. Se a IA não tiver acesso ao terminal, envie o arquivo do
   projeto junto com a imagem.

4. **Peça à IA para derivar o port.** Cole o prompt abaixo na íntegra. Ele pede
   um novo header de target, uma tabela de evidências com endereços/desmontagem
   e itens explicitamente não verificados em vez de números adivinhados.

5. **Valide primeiro em somente leitura.** Revise o diff e compile os binários
   auxiliares; execute `samptest` e `stackprobe` a partir do shell do Shizuku
   (uid 2000) e compare o slide do KASLR, o vazamento de `current` e a geometria
   da pilha com as constantes derivadas. Somente se as sondas somente leitura
   concordarem as etapas de escrita devem ser tentadas, uma vez por
   inicialização, no seu próprio dispositivo.

### Prompt para o assistente de IA

Prompt em inglês — pode ser colado como está.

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

## Limitações

* Funciona apenas no Xiaomi Pad 6 (`pipa`) com HyperOS `OS2.0.6.0.UMZRUXM`
  (RU) e kernel `4.19.157-perf-g11e56ad66dc9`. A build global `UMZMIXM` e
  outros kernels não são suportados.
* O root é temporário: uma reinicialização remove o módulo e o acesso root. Não
  há root persistente.
* O exploit mexe na memória do kernel; um kernel panic ou reinicialização
  inesperada é possível.
* O Shizuku não inicia automaticamente após uma reinicialização neste firmware,
  então após cada reinicialização o Shizuku deve ser iniciado manualmente uma
  vez antes que o início automático possa continuar.
* Neste firmware a carga média em ociosidade fica em torno de 2.2–3.0, perto do
  limiar `3.0`; se a carga não cair em 20 minutos, a execução é abortada.
* O APK é assinado com uma chave de depuração; um APK compilado com outra
  keystore não será instalado como atualização no local.
* O `su` é fornecido pelo SukiSU Nova a partir do módulo carregado. Sem o
  módulo, os arquivos remanescentes em `/data/adb` não concedem root.

## Testado em

* Xiaomi Pad 6 (`pipa`), HyperOS `OS2.0.6.0.UMZRUXM` (RU), Android 14, kernel
  `4.19.157-perf-g11e56ad66dc9`;
* Shizuku `13.6.0` por depuração sem fio;
* SukiSU Nova `v3.0.0` (`versionCode 35000`).

Resultado: `kernelsu 421888 1 - Live` em `/proc/modules`, `su -c id` retorna
`uid=0(root) context=u:r:ksu:s0`, e o SukiSU Nova mostra **«Работает»**. O
início manual e o início automático após reinicialização foram verificados.

## Desinstalação

```bash
# reinicie primeiro: o root e o módulo carregado desaparecem
adb uninstall cn.yojigen.ghostlock.pipa
```

Os arquivos extraídos em `/data/local/tmp/ghostlock` e `/data/local/tmp/gl12.log`
podem ser removidos do shell após reiniciar. O SukiSU Nova pode ser desinstalado
como um app normal; arquivos em `/data/adb` são inertes sem o módulo carregado.

## Proveniência e projetos upstream

O GhostLock Pipa combina e adapta projetos upstream independentes. A linhagem de derivação do port do exploit é:

`IonStack/CVE-2026-43499` → `ccp-p/ghostlock-cve-2026-43499-4.19-k40` → `Repobor/ghostlock-cve-2026-43499-4.19-thyme` → `mouyase/ghostlock-cve-2026-43499-4.19-alioth` → `pipa/gl12_pipa.c`

| Projeto upstream | Referência | Papel neste repositório | Licença |
| --- | --- | --- | --- |
| IonStack/CVE-2026-43499 | [repository](https://github.com/IonStack/CVE-2026-43499) | PoC original para Linux 6.x; origem da técnica de exploração | Apache-2.0 |
| ccp-p/ghostlock-cve-2026-43499-4.19-k40 | [repository](https://github.com/ccp-p/ghostlock-cve-2026-43499-4.19-k40) | primeiro port do exploit para Linux 4.19 | Apache-2.0 |
| Repobor/ghostlock-cve-2026-43499-4.19-thyme | [repository](https://github.com/Repobor/ghostlock-cve-2026-43499-4.19-thyme) | rota do canal lateral perf e adaptação do SukiSU para 4.19 | GPL-2.0 |
| mouyase/ghostlock-cve-2026-43499-4.19-alioth | [repository](https://github.com/mouyase/ghostlock-cve-2026-43499-4.19-alioth) | upstream direto do port do exploit para `pipa` (`tools/alioth/exploit/gl12.c`) | GPL-2.0 |
| SukiSU-Nova/SukiSU-Nova (`v3.0.0`) | [repository](https://github.com/SukiSU-Nova/SukiSU-Nova) | fontes do módulo de kernel, `ksud` e APK do gerenciador | GPL-3.0-or-later |
| tiann/KernelSU | [repository](https://github.com/tiann/KernelSU) | upstream da parte de kernel do SukiSU | GPL-2.0 (kernel portion) |
| aosp-mirror/kernel_common (`deprecated/android-4.19-stable`) | [repository](https://github.com/aosp-mirror/kernel_common) | cabeçalhos SELinux usados ao recompilar o módulo | GPL-2.0 |
| RikkaApps/Shizuku-API (`13.1.5`) | [repository](https://github.com/RikkaApps/Shizuku-API) | API do Shizuku e `ShizukuProvider` usados pelo app Android | Apache-2.0 |

O kernel alvo Linux 4.19.157 e seus kheaders do dispositivo são GPL-2.0; portanto o módulo de kernel combinado é distribuído sob GPL-2.0, enquanto as partes do SukiSU-Nova mantêm GPL-3.0-or-later. O inventário completo de componentes e as notas de licença estão em [NOTICE](NOTICE).

## Licença

GPL-2.0 — consulte [LICENSE](LICENSE). O inventário de componentes, os projetos
upstream e suas licenças estão listados em [NOTICE](NOTICE).

Este projeto não é afiliado, endossado ou suportado pela Xiaomi, Qualcomm,
Google ou pelos projetos upstream.
