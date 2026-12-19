#!/system/bin/sh
# pipa post-load setup for the GhostLock Pipa app.
#
# Runs as uid 0 in u:r:ksu:s0 from gl12 mode 52 after kernelsu-pipa.ko has been
# loaded.  Unlike the recovery script used from adb, this one:
#   - does not create a detached root command channel (no rootd backdoor);
#   - adds the adb shell uid (2000) to the SukiSU allowlist through ksud, so
#     `su -c ...` works immediately after the module is up;
#   - starts the manager only when user 0 is unlocked.
set -u
MGR=com.sukisu.nova
KSD=/data/adb/ksud
BIN=/data/adb/ksu/bin
say() { echo "[ksu-setup $(date +%H:%M:%S)] $*"; }

say "uid=$(id -u) ctx=$(cat /proc/self/attr/current 2>/dev/null) se=$(getenforce 2>/dev/null)"

if ! grep -q '^kernelsu ' /proc/modules 2>/dev/null; then
    say "kernelsu module is NOT loaded"
    exit 1
fi
say "module: $(grep '^kernelsu ' /proc/modules)"

APKP=$(pm path "$MGR" 2>/dev/null | sed 's/^package://' | head -1)
if [ -z "$APKP" ]; then
    say "manager $MGR is not installed"
    exit 1
fi
say "apk=$APKP"

# ksud is the largest arm64 native library inside the manager APK.
LIB=$(unzip -l "$APKP" 2>/dev/null | awk '$4 ~ /^lib\/arm64-v8a\/.*\.so$/ {print $1" "$4}' \
      | sort -nr | head -1 | awk '{print $2}')
if [ -z "$LIB" ]; then
    say "no arm64 lib found in the APK"
    exit 1
fi
say "ksud lib=$LIB"

mkdir -p "$BIN" || { say "mkdir $BIN failed"; exit 1; }
if ! unzip -p "$APKP" "$LIB" > "$KSD"; then
    say "ksud extraction failed"
    exit 1
fi
chmod 755 "$KSD"
ln -sf "$KSD" "$BIN/ksud"
ln -sf "$KSD" "$BIN/resetprop"
ln -sf "$KSD" "$BIN/su"
say "ksud: $("$KSD" --version 2>&1 | head -1)"

# Grant the adb shell uid a root profile.  This is the same entry the manager's
# UI would write; doing it here means `su -c id` works without a first manual
# tap in the manager.  The profile lives in kernel memory and dies on reboot.
MGR_UID=$(stat -c %u /data/data/"$MGR" 2>/dev/null)
if [ -z "$MGR_UID" ]; then
    MGR_UID=$(dumpsys package "$MGR" 2>/dev/null \
        | sed -n 's/.*userId=\([0-9][0-9]*\).*/\1/p' | head -1)
fi
if [ -n "$MGR_UID" ]; then
    "$KSD" temporary-root apply "$MGR_UID" permanent false \
        '{"name":"shell","currentUid":2000,"allowSu":true,"rootUseDefault":true,"rootTemplate":null,"uid":0,"gid":0,"groups":[],"capabilities":[],"context":"u:r:ksu:s0","namespace":0,"nonRootUseDefault":true,"umountModules":false,"rules":"","flags":1}' \
        >/dev/null 2>&1
    say "allowlist shell rc=$? manager_uid=$MGR_UID"
else
    say "manager uid not found; open the manager and grant shell manually"
fi

# Start the manager only in an unlocked user session.  While locked, third-party
# activities do not resolve in Direct Boot; root is still available from adb.
state=$(dumpsys user 2>/dev/null | grep -A1 'UserInfo{0:' | grep 'State:' | head -1)
case "$state" in
    *RUNNING_UNLOCKED*)
        comp=$(cmd package resolve-activity --brief -a android.intent.action.MAIN \
               -c android.intent.category.LAUNCHER -p "$MGR" 2>/dev/null | tail -1)
        case "$comp" in
            */*)
                say "component=$comp"
                am start -n "$comp" >/dev/null 2>&1
                sleep 5
                say "app_pid=$(pidof "$MGR" 2>/dev/null)"
                ;;
            *) say "manager activity not resolvable" ;;
        esac
        ;;
    *) say "user 0 is locked; manager start deferred" ;;
esac

say "done"
