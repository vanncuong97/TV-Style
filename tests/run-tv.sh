#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_JAR:?}" "${ROBO_CP:?}" "${ROBO_PLATFORM:?}"
app="."
jdk="${JAVA_HOME:?}/bin"
mkdir -p tmp-ui221 classes/ui221 shots-ui221
python3 - <<'PY'
import zipfile
from pathlib import Path
base=Path('.')
with zipfile.ZipFile('tmp-ui221/fixture.zip','w') as z:
    for key in ('5y6m35','vp3dep','3qg623'):
        for suffix in ('','-preview','-mini'):
            src=base/'assets'/'wallpapers'/(key+suffix+'.jpg')
            if src.is_symlink() or not src.is_file():
                raise RuntimeError('Missing test landscape: '+str(src))
            z.write(src,src.relative_to(base).as_posix())
PY
mapfile -t sources < <(find "$app/src/com/tvstyle/app" -name '*.java' ! -name WeatherService.java ! -name ImageProvider.java)
"$jdk/javac" -encoding UTF-8 -proc:none -cp "$ANDROID_JAR:$ROBO_CP" -d classes/ui221 "${sources[@]}" "$app/src/io/nayuki/qrcodegen/"*.java "$app/tests/android/"{WeatherUiTest,ProvinceData217Test}.java
"$jdk/java" -Xmx1010m --add-opens=java.base/java.io=ALL-UNNAMED -Djava.awt.headless=true -Djava.io.tmpdir="$PWD/tmp-ui221" -Drobolectric.offline=true -Drobolectric.dependency.dir="$ROBO_PLATFORM" -cp "classes/ui221:$ROBO_CP:$ANDROID_JAR" org.junit.runner.JUnitCore com.tvstyle.app.{ProvinceData217Test,WeatherUiTest}
