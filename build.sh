#!/usr/bin/env bash
# Builds the unsigned APK with the plain Android tools and checks the rules: ./build.sh out.apk
# The code is compiled against the library of Android 1.1, so nothing newer can slip in (only Speech and Voice need 1.6).
set -euo pipefail
cd "$(dirname "$0")"; OUT=$(realpath -m "${1:-ninedarter-legacy-unsigned.apk}"); W=$(mktemp -d); S=${ANDROID_HOME:?}
BT=$(ls -d "$S"/build-tools/3[5-9].* | grep -v rc | sort -V | tail -1); JAR=$S/platforms/android-35/android.jar; C="${CACHE:-$HOME/.cache/nd-legacy}"; mkdir -p "$C"
V=$(sed -n 's/.*VERSION = "\(.*\)";/\1/p' src/com/renstek/ninedarter/legacy/Main.java); IFS=. read -r a b c <<< "$V"
CODE=$((1000 + a * 10000 + b * 100 + c)) # the 1000: the very first file was 1.0.0 with the code 100, and the new numbers have to install over it
for p in 1.1_r1 1.6_r03; do [ -f "$C/$p.jar" ] || { curl -fsSL -o "$W/p.zip" "https://dl.google.com/android/repository/android-$p-linux.zip"; unzip -q -o "$W/p.zip" '*/android.jar' -d "$W/p$p"; cp "$(find "$W/p$p" -name android.jar | head -1)" "$C/$p.jar"; }; done
mkdir -p "$W/t" "$W/cls" "$W/sp"
P=src/com/renstek/ninedarter/legacy
javac -nowarn --release 11 -d "$W/t" $P/{Darts,X01,Cricket,Bot}.java test/com/renstek/ninedarter/legacy/Cases.java
java -cp "$W/t" com.renstek.ninedarter.legacy.Cases test/cases.txt
# the real pages on a small stand-in for Android (test/fake; android-json.jar is its JSON code from Maven, Apache 2.0), used like a person does
mkdir "$W/pg"; javac -nowarn -Xlint:-options -encoding UTF-8 -d "$W/pg" -cp "test/android-json.jar:$JAR" $(find test/fake -name '*.java') $P/*.java test/com/renstek/ninedarter/legacy/Pages.java
java -cp "$W/pg:test/android-json.jar:$JAR" com.renstek.ninedarter.legacy.Pages
J="javac -nowarn -Xlint:-options -encoding UTF-8 -source 8 -target 8"
$J -bootclasspath "$C/1.6_r03.jar" -d "$W/sp" $P/Speech.java $P/Voice.java
$J -bootclasspath "$C/1.1_r1.jar:$BT/core-lambda-stubs.jar" -cp "$W/sp" -d "$W/cls" $(ls $P/*.java | grep -v "Speech\|Voice"); cp -r "$W/sp/." "$W/cls/"
"$BT/aapt2" compile --dir res -o "$W/res.zip"
"$BT/aapt2" link -I "$JAR" --manifest AndroidManifest.xml --min-sdk-version 2 --target-sdk-version 19 --version-code $CODE --version-name "$V" -o "$W/app.apk" "$W/res.zip"
"$BT/d8" --release --min-api 1 --lib "$JAR" --output "$W" $(find "$W/cls" -name '*.class')
(cd "$W" && zip -q app.apk classes.dex)
"$BT/zipalign" -f 4 "$W/app.apk" "$OUT"
rm -rf "$W"; echo "$OUT version $V, $(stat -c %s "$OUT") bytes"
