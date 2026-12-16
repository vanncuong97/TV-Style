#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
app="$PWD"
dest="$PWD/out/package221"
mkdir -p "$dest/classes/com/android/tools" "$dest/tmp"
printf '%s\n' "android_merged_manifest=$app/AndroidManifest.xml" "android_merged_resources=$app/res" "android_merged_assets=$app/assets" "android_resource_apk=$app/out/TV-Style-Projectivy-v2.21-public.apk" "android_custom_package=com.tvstyle.app" > "$dest/classes/com/android/tools/test_config.properties"
"$JAVA_HOME/bin/javac" -encoding UTF-8 -proc:none -cp "$app/out/classes:$ROBO_CP:$ANDROID_JAR" -d "$dest/classes" tests/android/Package221Test.java
"$JAVA_HOME/bin/java" -Xmx900m --add-opens=java.base/java.io=ALL-UNNAMED -Djava.awt.headless=true -Djava.io.tmpdir="$dest/tmp" -Drobolectric.offline=true -Drobolectric.dependency.dir="$ROBO_PLATFORM" -cp "$dest/classes:$app/out/classes:$ROBO_CP:$ANDROID_JAR" org.junit.runner.JUnitCore com.tvstyle.app.Package221Test
