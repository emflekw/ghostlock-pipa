#!/system/bin/sh
# pipa-specific post-load setup for SukiSU Nova.
#
# Runs as uid 0 in u:r:ksu:s0 from gl12 mode 52 after init_module() has already
# loaded kernelsu-pipa.ko.  Adds two things the reference alioth script does
# not need here:
#   - it does not wait for/start the manager while user 0 is RUNNING_LOCKED
#     (the device may still be locked; the exploit can run before unlock);
#   - it starts a detached root command channel, so root is usable over adb
#     before the lockscreen is unlocked.
#
# Command channel:
#   adb shell 'echo "id; cat /proc/self/attr/current" > /data/local/tmp/rootcmd.sh'
#   adb shell 'sleep 2; cat /data/local/tmp/rootout'
#
# The daemon is in the module's permissive ksu domain, inherits init_cred from
# gl12's credential swap (full capabilities), and is reparented to init.
set -u
MGR=com.sukisu.nova
KSD=/data/adb/ksud
TMP=/data/local/tmp
say() { echo "[ksu-setup $(date +%H:%M:%S)] $*"; }

say "uid=$(id -u) ctx=$(cat /proc/self/attr/current 2>/dev/null) se=$(getenforce 2>/dev/null)"

if ! grep -q '^kernelsu ' /proc/modules 2>/dev/null; then
    say "kernelsu module is NOT loaded - nothing to set up"
    exit 1
fi
say "module: $(grep '^kernelsu ' /proc/modules)"

APKP=$(pm path $MGR 2>/dev/null | sed 's/^package://' | head -1)
if [ -z "$APKP" ]; then
    say "manager $MGR is not installed"
    exit 1
fi
say "apk=$APKP"

# ksud is the largest arm64 native lib inside the manager APK.
LIB=$(unzip -l "$APKP" 2>/dev/null | awk '$4 ~ /^lib\/arm64-v8a\/.*\.so$/ {print $1" "$4}' \
      | sort -nr | head -1 | awk '{print $2}')
if [ -z "$LIB" ]; then
    say "no arm64 lib found in the APK"
    exit 1
fi
say "ksud lib=$LIB"

mkdir -p /data/adb/ksu/bin || { say "mkdir /data/adb/ksu/bin failed"; exit 1; }
if ! unzip -p "$APKP" "$LIB" > "$KSD"; then
    say "ksud extraction failed"
    exit 1
fi
chmod 755 "$KSD"
ln -sf "$KSD" /data/adb/ksu/bin/ksud
ln -sf "$KSD" /data/adb/ksu/bin/resetprop
ln -sf "$KSD" /data/adb/ksu/bin/su
say "ksud: $("$KSD" --version 2>&1 | head -1)"

# Detached root command channel.  The exploit child exits right after this
# script, so setsid is required: the daemon must survive its parent.
rm -f "$TMP/rootd.pid" "$TMP/rootd.ready" "$TMP/rootout" "$TMP/rootcmd.sh" "$TMP/rootcmd.run"
setsid /system/bin/sh -c '
    TMP=/data/local/tmp
    echo $$ > "$TMP/rootd.pid"
    chmod 644 "$TMP/rootd.pid"
    touch "$TMP/rootd.ready"
    chmod 644 "$TMP/rootd.ready"
    while :; do
        if [ -f "$TMP/rootcmd.sh" ]; then
            mv "$TMP/rootcmd.sh" "$TMP/rootcmd.run"
            /system/bin/sh "$TMP/rootcmd.run" > "$TMP/rootout" 2>&1
            chmod 666 "$TMP/rootout" 2>/dev/null
            rm -f "$TMP/rootcmd.run"
        fi
        sleep 1
    done
' </dev/null >/dev/null 2>&1 &

# First proof, queued for the daemon.
cat > "$TMP/rootcmd.sh" <<'EOC'
echo "== root daemon =="
id
echo "ctx=$(cat /proc/self/attr/current 2>/dev/null)"
grep -E '^(Uid|Gid|CapEff|CapPrm):' /proc/self/status
echo "se=$(getenforce 2>/dev/null)"
grep '^kernelsu ' /proc/modules
ls -ld /data/adb /data/adb/ksu /data/adb/ksu/bin
EOC
chmod 644 "$TMP/rootcmd.sh"

# Manager start is deferred while user 0 is locked: third-party activities do
# not resolve in Direct Boot.  Later, from the root channel:
#   echo 'am start -n com.sukisu.nova/.ui.jtrncdxzsyqActivityAliasDefaultStatic' \
#       > /data/local/tmp/rootcmd.sh
state=$(dumpsys user 2>/dev/null | grep -A1 'UserInfo{0:' | grep 'State:' | head -1)
case "$state" in
    *RUNNING_UNLOCKED*)
        comp=$(cmd package resolve-activity --brief -a android.intent.action.MAIN \
               -c android.intent.category.LAUNCHER -p $MGR 2>/dev/null | tail -1)
        case "$comp" in
            */*)
                say "component=$comp"
                am force-stop $MGR >/dev/null 2>&1
                sleep 1
                am start -n "$comp" >/dev/null 2>&1
                sleep 5
                say "app_pid=$(pidof $MGR 2>/dev/null)"
                ;;
            *) say "manager activity not resolvable" ;;
        esac
        ;;
    *) say "user 0 is locked; manager start deferred to the root channel" ;;
esac

say "dmesg tail:"
if [ -w /proc/sys/kernel/dmesg_restrict ]; then
    dr=$(cat /proc/sys/kernel/dmesg_restrict 2>/dev/null)
    echo 0 > /proc/sys/kernel/dmesg_restrict 2>/dev/null
    dmesg 2>/dev/null | grep -iE "KernelSU|ksu" | tail -20
    [ -n "$dr" ] && echo "$dr" > /proc/sys/kernel/dmesg_restrict 2>/dev/null
else
    say "dmesg_restrict is not writable here"
fi
say "done"
