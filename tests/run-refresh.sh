#!/usr/bin/env bash
# Offline. Run after a build and tests/run-tv.sh so classes and the fixture exist.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_JAR:?}" "${ROBO_CP:?}" "${ROBO_PLATFORM:?}" "${JAVA_HOME:?}"
mkdir -p out/refresh-qa
for api in 34 35; do
    for suite in Flicker220Test ClockRefresh220Test; do
        sed "s/sdk={34}/sdk={$api}/" "tests/android/$suite.java" > "out/refresh-qa/$suite.java"
        "$JAVA_HOME/bin/javac" -encoding UTF-8 -proc:none -cp "out/classes:classes/ui221:$ROBO_CP:$ANDROID_JAR" -d out/refresh-qa "out/refresh-qa/$suite.java"
        "$JAVA_HOME/bin/java" -Xmx1010m --add-opens=java.base/java.io=ALL-UNNAMED -Djava.awt.headless=true -Djava.io.tmpdir="$PWD/tmp-ui221" -Drobolectric.offline=true -Drobolectric.dependency.dir="$ROBO_PLATFORM" -cp "out/refresh-qa:out/classes:classes/ui221:$ROBO_CP:$ANDROID_JAR" org.junit.runner.JUnitCore "com.tvstyle.app.$suite"
    done
done
