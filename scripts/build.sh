#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

rm -rf build/gen build/classes build/dex build/res.zip build/app-unsigned.apk build/app-aligned.apk build/gesture-restorer.apk build/gesture-restorer.apk.idsig
mkdir -p build/gen build/classes build/dex

aapt2 compile --dir res -o build/res.zip
aapt2 link -o build/app-unsigned.apk \
  -I /usr/share/android-framework-res/framework-res.apk \
  --manifest AndroidManifest.xml \
  --java build/gen \
  build/res.zip \
  --auto-add-overlay

javac -source 11 -target 11 -classpath tools/android.jar -d build/classes $(find src build/gen -name '*.java')

java -cp tools/r8-8.13.25.jar com.android.tools.r8.D8 \
  --min-api 26 \
  --lib tools/android.jar \
  --output build/dex \
  $(find build/classes -name '*.class')

python3 -c "import zipfile
with zipfile.ZipFile('build/app-unsigned.apk', 'a', zipfile.ZIP_DEFLATED) as z:
    z.write('build/dex/classes.dex', 'classes.dex')"

/usr/lib/android-sdk/build-tools/debian/zipalign -f -p 4 build/app-unsigned.apk build/app-aligned.apk

if [ ! -f release.jks ]; then
  keytool -genkeypair -v -keystore release.jks -alias gesture \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass gesturerestorer -keypass gesturerestorer \
    -dname "CN=GestureRestorer,O=Local"
fi

apksigner sign --ks release.jks --ks-pass pass:gesturerestorer --key-pass pass:gesturerestorer \
  --out build/gesture-restorer.apk build/app-aligned.apk

apksigner verify --verbose build/gesture-restorer.apk
ls -lh build/gesture-restorer.apk
sha256sum build/gesture-restorer.apk
