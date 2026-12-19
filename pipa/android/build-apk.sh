#!/bin/bash
# Build GhostLock Pipa without Gradle.  Requires the JDK/build-tools/platform
# downloaded under .tmp/android-build (see the commands in the repository
# history), or set JAVA_HOME / ANDROID_BUILD_TOOLS / ANDROID_JAR explicitly.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
APP="$ROOT/pipa/android"
BUILD="${ANDROID_BUILD_DIR:-$ROOT/.tmp/android-build}"
OUT="$ROOT/pipa/apk"
NAME="ghostlock-pipa-1.0.apk"

if [ -z "${JAVA_HOME:-}" ]; then
    JAVA_HOME="$(find "$BUILD" -maxdepth 6 -type f -path '*/Contents/Home/bin/java' -print -quit 2>/dev/null | sed 's#/bin/java$##')"
fi
if [ -z "${JAVA_HOME:-}" ] || [ ! -x "$JAVA_HOME/bin/javac" ]; then
    echo "JAVA_HOME not found (expected under $BUILD/jdk-*/Contents/Home)" >&2
    exit 1
fi
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"

BT="${ANDROID_BUILD_TOOLS:-}"
if [ -z "$BT" ] || [ ! -x "$BT/aapt2" ]; then
    BT="$(find "$BUILD/sdk" -maxdepth 1 -type d -name 'android-*' -exec test -x '{}/aapt2' \; -print | sort | tail -1)"
fi
ANDROID_JAR="${ANDROID_JAR:-$(find "$BUILD/sdk" -maxdepth 2 -name android.jar | sort | tail -1)}"
DEPS="${ANDROID_DEPS:-$BUILD/deps}"
KO="${KERNELSU_KO:-$ROOT/pipa/lkm/kernelsu-pipa.ko}"
for f in "$BT/aapt2" "$BT/d8" "$BT/zipalign" "$BT/apksigner" "$ANDROID_JAR" "$KO"; do
    [ -e "$f" ] || { echo "missing build input: $f" >&2; exit 1; }
done

rm -rf "$BUILD/work"
mkdir -p "$BUILD/work/assets" "$BUILD/work/gen" "$BUILD/work/classes" "$BUILD/work/dex" "$OUT"

cp "$ROOT/pipa/gl12" "$BUILD/work/assets/gl12"
cp "$KO" "$BUILD/work/assets/kernelsu-pipa.ko"
cp "$ROOT/pipa/ksu-setup-app.sh" "$BUILD/work/assets/ksu-setup-app.sh"
SUKISU_APK="${SUKISU_APK:-$ROOT/.tmp/apk/SukiSU_Nova_v3.0.0_35000-arm64-v8a-release.apk}"
if [ -f "$SUKISU_APK" ]; then
    cp "$SUKISU_APK" "$BUILD/work/assets/SukiSU.apk"
else
    echo "warning: SukiSU APK not found; the app will require a preinstalled manager" >&2
fi

echo "== aapt2 compile"
"$BT/aapt2" compile --dir "$APP/res" -o "$BUILD/work/res.zip"

echo "== aapt2 link"
"$BT/aapt2" link \
    -o "$BUILD/work/base.apk" \
    -I "$ANDROID_JAR" \
    --manifest "$APP/AndroidManifest.xml" \
    -R "$BUILD/work/res.zip" \
    -A "$BUILD/work/assets" \
    --java "$BUILD/work/gen" \
    --auto-add-overlay \
    --min-sdk-version 30 \
    --target-sdk-version 34 \
    --version-code 1 \
    --version-name pipa-1.0

CP="$ANDROID_JAR:$DEPS/api-13.1.5/classes.jar:$DEPS/provider-13.1.5/classes.jar:$DEPS/aidl-13.1.5/classes.jar:$DEPS/shared-13.1.5/classes.jar:$DEPS/annotation-1.3.0.jar"
echo "== javac"
SOURCES="$(find "$APP/java" "$BUILD/work/gen" -name '*.java' -print)"
"$JAVA_HOME/bin/javac" \
    -source 8 -target 8 -Xlint:-options \
    -bootclasspath "$ANDROID_JAR:$BT/core-lambda-stubs.jar" \
    -classpath "$CP" \
    -d "$BUILD/work/classes" \
    $SOURCES

echo "== d8"
(cd "$BUILD/work/classes" && "$JAVA_HOME/bin/jar" cf ../classes.jar .)
"$BT/d8" --lib "$ANDROID_JAR" --min-api 30 \
    --output "$BUILD/work/dex" "$BUILD/work/classes.jar" \
    "$DEPS/api-13.1.5/classes.jar" \
    "$DEPS/provider-13.1.5/classes.jar" \
    "$DEPS/aidl-13.1.5/classes.jar" \
    "$DEPS/shared-13.1.5/classes.jar"
ls -lh "$BUILD/work/dex"

echo "== package"
cp "$BUILD/work/base.apk" "$BUILD/work/unaligned.apk"
(cd "$BUILD/work/dex" && zip -q -j ../unaligned.apk classes.dex)
"$BT/zipalign" -f -p 4 "$BUILD/work/unaligned.apk" "$BUILD/work/aligned.apk"

KS="$BUILD/debug.keystore"
if [ ! -f "$KS" ]; then
    "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$KS" -storepass android \
        -alias androiddebugkey -keypass android -dname "CN=Android Debug,O=Android,C=US" \
        -keyalg RSA -keysize 2048 -validity 10000 >/dev/null 2>&1
fi

echo "== sign"
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
    --out "$OUT/$NAME" "$BUILD/work/aligned.apk"
"$BT/apksigner" verify --print-certs "$OUT/$NAME" | head -20
shasum -a 256 "$OUT/$NAME"
ls -lh "$OUT/$NAME"
