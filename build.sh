#!/usr/bin/env bash
# Build JJY-Sim.apk without Gradle (aapt2 + javac + d8 + apksigner).
# Requires: JDK 17, Android SDK build-tools 34.0.0, platform android-34.
# Override paths with JAVA_HOME / ANDROID_SDK if needed.
set -euo pipefail
cd "$(dirname "$0")"
if [ -z "${JAVA_HOME:-}" ]; then export JAVA_HOME=$(ls -d ~/tools/jdk-17* 2>/dev/null | head -1); fi
export PATH=$JAVA_HOME/bin:$PATH
SDK=${ANDROID_SDK:-${ANDROID_HOME:-$HOME/tools/android-sdk}}
BT=$SDK/build-tools/34.0.0
JAR=$SDK/platforms/android-34/android.jar
# Signing: set KS / KS_PASS to use your own key. Otherwise a local key is generated
# on first build (it is git-ignored; never commit it).
KS=${KS:-release.keystore}
KS_PASS=${KS_PASS:-jjysim-local}
rm -rf build && mkdir -p build/classes build/dex
$BT/aapt2 link -o build/base.apk -I "$JAR" --manifest AndroidManifest.xml \
  --min-sdk-version 23 --target-sdk-version 34 --version-code 1 --version-name 1.0
javac -nowarn -Xlint:-options -source 8 -target 8 -encoding UTF-8 -classpath "$JAR" -d build/classes $(find src -name '*.java')
$BT/d8 --release --min-api 23 --lib "$JAR" --output build/dex $(find build/classes -name '*.class')
cp build/base.apk build/unsigned.apk
python3 -c "import zipfile;z=zipfile.ZipFile('build/unsigned.apk','a',zipfile.ZIP_DEFLATED);z.write('build/dex/classes.dex','classes.dex');z.close()"
$BT/zipalign -f -p 4 build/unsigned.apk build/aligned.apk
[ -f "$KS" ] || keytool -genkeypair -keystore "$KS" -storepass "$KS_PASS" -keypass "$KS_PASS" \
  -alias jjy -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=JJY Sim" >/dev/null 2>&1
$BT/apksigner sign --ks "$KS" --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" --out build/JJY-Sim.apk build/aligned.apk
$BT/apksigner verify build/JJY-Sim.apk && ls -la build/JJY-Sim.apk
