#!/bin/bash
set -e
ROOT=$(cd "$(dirname "$0")" && pwd)
BT=/usr/lib/android-sdk/build-tools/29.0.3
AJ=/usr/lib/android-sdk/platforms/android-23/android.jar
LIBS=$ROOT/libs
OUT=$ROOT/build
rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

"$BT/aapt2" compile --dir "$ROOT/res" -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$AJ" \
  --manifest "$ROOT/AndroidManifest.xml" --java "$OUT/gen" "$OUT/res.zip"

find "$ROOT/src" "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -source 8 -target 8 -XDstringConcat=inline -bootclasspath "$AJ" \
  -classpath "$LIBS/liquidglass.jar:$LIBS/kotlin-stdlib.jar:$LIBS/annotation.jar" \
  -d "$OUT/classes" @"$OUT/sources.txt"
java -cp "$ROOT/r8.jar" com.android.tools.r8.D8 --release --min-api 26 \
  --lib "$AJ" --output "$OUT/dex" \
  $(find "$OUT/classes" -name '*.class') \
  "$LIBS/liquidglass.jar" "$LIBS/kotlin-stdlib.jar" "$LIBS/annotation.jar"

(cd "$OUT" && cp dex/classes.dex classes.dex && zip -q -j base.apk classes.dex \
  && cp -r "$LIBS/jni" lib && zip -q -r base.apk lib)
/usr/bin/zipalign -f 4 "$OUT/base.apk" "$OUT/aligned.apk"

if [ ! -f "$ROOT/dsbalance.keystore" ]; then
  keytool -genkeypair -keystore "$ROOT/dsbalance.keystore" -alias dsbalance \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass dsbalance -keypass dsbalance \
    -dname "CN=DS Balance" -noprompt
fi
/usr/bin/apksigner sign --ks "$ROOT/dsbalance.keystore" \
  --ks-pass pass:dsbalance --key-pass pass:dsbalance \
  --out "$ROOT/DSBalance.apk" "$OUT/aligned.apk"
/usr/bin/apksigner verify "$ROOT/DSBalance.apk"
ls -lh "$ROOT/DSBalance.apk"
