#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_JAR:?Set ANDROID_JAR to platforms/android-35/android.jar}"
: "${BUILD_TOOLS:?Set BUILD_TOOLS to Android Build Tools 35.0.0 directory}"
: "${WEATHER_KEYSTORE:?Set WEATHER_KEYSTORE to a private PKCS12 signing key}"
: "${WEATHER_STOREPASS:?Set WEATHER_STOREPASS to the private key password}"
mkdir -p out/{aidl,classes,dex}
"$BUILD_TOOLS/aidl" -Iaidl -oout/aidl aidl/tv/projectivy/plugin/wallpaperprovider/api/IWallpaperProviderService.aidl
javac --release 8 -encoding UTF-8 -cp "$ANDROID_JAR" -d out/classes $(find src out/aidl -name '*.java')
jar cf out/classes.jar -C out/classes .
"$BUILD_TOOLS/d8" --release --min-api 23 --lib "$ANDROID_JAR" --output out/dex out/classes.jar
"$BUILD_TOOLS/aapt2" compile --dir res -o out/res.zip
"$BUILD_TOOLS/aapt2" link -I "$ANDROID_JAR" -A assets -0 jpg --manifest AndroidManifest.xml   -o out/base.apk out/res.zip
zip -jq out/base.apk out/dex/classes.dex NOTICE.md LICENSE-Apache-2.0
"$BUILD_TOOLS/zipalign" -f 4 out/base.apk out/aligned.apk
"$BUILD_TOOLS/apksigner" sign --ks "$WEATHER_KEYSTORE" --ks-key-alias weather --ks-pass env:WEATHER_STOREPASS   --out out/TV-Style-Projectivy-v2.21-public.apk out/aligned.apk
"$BUILD_TOOLS/apksigner" verify --verbose out/TV-Style-Projectivy-v2.21-public.apk
