#!/usr/bin/env bash
# Tries an APK on an emulated old phone: test/phone.sh 1.1|1.5|1.6-small|2.1|2.2-tablet|2.3|3.2-tablet|4.0|4.1|4.4 app.apk
# The phones up to 3.2 come from the first Android kits and run with the emulator of 2017.
set -uo pipefail
N=$1; APK=$(realpath "$2"); cd "$(dirname "$0")"; mkdir -p ../shots; O=$(realpath ../shots); G=https://dl.google.com/android/repository; S=${ANDROID_HOME:?}; K=$HOME/old; mkdir -p "$K"; HERE=$PWD; cd "$K"
W=320; H=480; D=160; Z=; I=
case $N in
  1.1) Z=android-1.1_r1-linux.zip;; 1.5) Z=android-1.5_r04-linux.zip;; 1.6-small) Z=android-1.6_r03-linux.zip; W=240; H=320; D=120;; 2.1) Z=android-2.1_r03-linux.zip; W=480; H=800; D=240;;
  2.2-tablet) Z=android-2.2_r03-linux.zip; W=1024; H=600;; 3.2-tablet) Z=android-3.2_r01-linux.zip; W=1280; H=800;;
  2.3) I=10;; 4.0) I=15;; 4.1) I=16;; 4.4) I=19; W=720; H=1280; D=320;; esac
[ -e /dev/kvm ] && sudo chmod 666 /dev/kvm
export ANDROID_AVD_HOME=$K/avd; mkdir -p avd/p.avd
printf 'avd.ini.encoding=UTF-8\npath=%s\ntarget=android-10\n' "$K/avd/p.avd" > avd/p.ini
if [ -n "$Z" ]; then
  curl -fsSL -o p.zip "$G/$Z" && unzip -q p.zip -d pz || { echo "FAIL no image"; exit 1; }
  curl -fsSL -o t.zip "$G/tools_r25.2.5-linux.zip" && unzip -q t.zip -d sdk; mkdir -p sdk/platforms sdk/platform-tools; mv pz/* sdk/platforms/old; ls sdk/platforms/old/images 2>/dev/null || find sdk/platforms/old -name '*.img'
  IMG=$(dirname "$(find sdk/platforms/old -name system.img | head -1)"); API=$(sed -n 's/.*ApiLevel=//p' sdk/platforms/old/source.properties); echo "api $API images $IMG"
  cat > avd/p.avd/config.ini <<E
abi.type=armeabi
hw.cpu.arch=arm
hw.cpu.model=arm926
image.sysdir.1=${IMG#sdk/}/
hw.lcd.density=$D
hw.ramSize=$([ $W -gt 1000 ] && echo 768 || echo 256)
vm.heapSize=48
hw.keyboard=$([ $W -lt $H ] && echo no || echo yes)
hw.dPad=yes
hw.mainKeys=yes
hw.gpu.enabled=no
skin.name=${W}x$H
skin.path=${W}x$H
E
  cp "$IMG/userdata.img" avd/p.avd/ 2>/dev/null; export ANDROID_HOME=$K/sdk ANDROID_SDK_ROOT=$K/sdk; E="$K/sdk/tools/emulator -avd p -engine classic -no-window -no-audio -no-boot-anim -skin ${W}x$H -memory $([ $W -gt 1000 ] && echo 768 || echo 256)"
else
  yes | "$S"/cmdline-tools/latest/bin/sdkmanager --install "system-images;android-$I;default;x86" emulator > sdkm.log 2>&1; [ -f "$S/system-images/android-$I/default/x86/system.img" ] || { tail -5 sdkm.log; echo "FAIL no image"; exit 1; }
  sed -i "s/android-10/android-$I/" avd/p.ini
  cat > avd/p.avd/config.ini <<E
abi.type=x86
hw.cpu.arch=x86
image.sysdir.1=system-images/android-$I/default/x86/
hw.lcd.density=$D
hw.lcd.width=$W
hw.lcd.height=$H
hw.ramSize=768
hw.keyboard=$([ $W -lt $H ] && echo no || echo yes)
hw.dPad=yes
hw.mainKeys=yes
E
  E="$S/emulator/emulator -avd p -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect -no-snapshot"
fi
A=$S/platform-tools/adb; $A start-server 2>/dev/null
up() { for i in $(seq 1 "$1"); do [ -n "$($A devices | grep -w device)" ] && return 0; sleep 3; done; return 1; }
sh() { timeout 60 $A shell "$@" | tr -d '\r'; }
boot() { # starts the phone and installs the app
  $E -verbose $1 > emu.log 2>&1 & EP=$!
  up 60 || { echo "the phone does not start"; tail -40 emu.log; return 1; }
  for i in $(seq 1 60); do sh ps | grep -q android.process.acore && break; [ $i = 60 ] && { echo "Android does not start"; return 1; }; sleep 4; done
  echo "phone: Android $(sh getprop ro.build.version.release) api $(sh getprop ro.build.version.sdk), started after $((i * 4)) s"; sleep 25
  sh "logcat -c"; key 82 4
  for i in 1 2; do sh rm /data/local/tmp/a.apk > /dev/null; timeout 200 $A push "$APK" /data/local/tmp/a.apk 2>&1 | tail -1; T=$(timeout 150 $A shell pm install -r /data/local/tmp/a.apk | tr -d '\r'); echo "$T" | tail -3; echo "$T" | grep -q Success && return 0; sleep 15; done; return 1
}
shot() { # 2.3, 4.0 and 4.1: the emulator (black from inside the phone), 4.4: screencap, the others: the memory of the screen
  if [ -n "$I" ] && [ "$I" -le 16 ]; then rm -rf scr; mkdir scr; timeout 30 $A emu screenrecord screenshot "$K/scr" > /dev/null; mv scr/*.png "$O/$N-$1.png"
  elif [ -n "$I" ] && [ "$I" -ge 15 ]; then sh "screencap -p /data/local/tmp/s.png"; timeout 60 $A pull /data/local/tmp/s.png "$O/$N-$1.png" > /dev/null 2>&1
  else sh "cat /dev/graphics/fb0 > /data/local/tmp/fb"; timeout 60 $A pull /data/local/tmp/fb fb.raw > /dev/null 2>&1; [ -s fb.raw ] && { ls -l fb.raw | awk '{print "screen bytes " $5}'; PAN=$(sh cat /sys/class/graphics/fb0/pan | cut -d, -f2) node "$HERE/shot.mjs" fb.raw $W $H "$O/$N-$1.png"; }; fi; }
key() { for k in "$@"; do sh input keyevent $k > /dev/null; done; sleep 3; }
# A finger: the phone's own command since 4.1, before that the emulator; the one of 2017 only knows raw events. Android 2.2 stands upright on the wide screen.
at() { node "$HERE/where.mjs" $W $H $D $([ $N = 3.2-tablet ] && echo 1 || echo 0) $1 $([ $N = 2.2-tablet ] && echo 1 || echo 0); }
mouse() { if [ -n "$Z" ]; then timeout 20 $A emu event send EV_ABS:0:$1 EV_ABS:1:$2 EV_KEY:330:$3 EV_SYN:0:0; else timeout 20 $A emu event mouse $1 $2 0 $3; fi 2>&1 | grep KO; }
own() { [ -n "$I" ] && [ "$I" -ge 16 ]; }
tap() { for t in "$@"; do local p=($(at $t)); if own; then sh input tap ${p[*]}; else mouse ${p[*]} 1; sleep 0.2; mouse ${p[*]} 0; fi; sleep 1.5; done; sleep 2; }
swipe() { local a=($(at low)) b=($(at high)) i; if own; then sh input swipe ${a[*]} ${b[*]}; else for i in 0 1 2 3 4 5 6 7 8; do mouse $((a[0] + (b[0] - a[0]) * i / 8)) $((a[1] + (b[1] - a[1]) * i / 8)) 1; done; mouse ${b[*]} 0; fi; sleep 3; }
P=com.renstek.ninedarter.legacy; R=0; ok() { if [ "$2" = 1 ]; then echo "ok   $1"; else echo "FAIL $1"; R=1; fi; }
T=; for n in 1 2 3; do boot "$([ $n = 1 ] || echo -wipe-data)" && break; echo "start $n of the emulator failed"; timeout 20 $A logcat -d 2>/dev/null | grep -E " ?[EF]/|FATAL" | tail -25; timeout 10 $A emu kill > /dev/null 2>&1; sleep 5; kill $EP 2>/dev/null; sleep 5; done
ok "installs with the signature of the project" "$(echo "$T" | grep -c Success)"
timeout 20 $A root > /dev/null 2>&1; sleep 5; timeout 60 $A wait-for-device # to read what the app saves
open() { sh am start -n $P/.Main > /dev/null; sleep ${1:-8}; }
saved() { for i in 1 2 3; do sh "cat /data/data/$P/shared_prefs/ninedarter.xml" > "$O/$N.xml"; grep -q '</map>' "$O/$N.xml" && break; sleep 3; done; }
step() { saved; node "$HERE/saved.mjs" "$O/$N.xml" $1 || R=1; }
visit() { key "$@"; sleep 5; }
case $N in 2.1|2.3) IM=com.android.inputmethod.latin/.LatinIME; sh ime enable $IM; sh ime set $IM;; esac # these two start with a Chinese keyboard
open 20; shot 1-home
key 66 20 20; shot 2a-focus; key 66; shot 2b-question; key 66; shot 2c-setup   # X01 against a bot of level 1
key 66; shot 3-game
visit 8 15 7 66; step thrown; key 20 22 66; step undone                # undo with the keys
visit 8 15 7 66; visit 8 15 7 66; shot 4-game                                  # 180 180
key 8 11 9 66; shot 4-bust; sleep 4                                            # 142 of 141
visit 8 11 8 66; shot 5-leg                                                    # 141: finished with three darts, the bot begins the next leg
visit 8 15 7 66; visit 8 15 7 66; visit 8 11 8 66; shot 6-result
key 4; key 66                                                                  # X01 again, with a third player and a finger
key 20 20 20 21 66; sh input text Ada; sleep 2; shot 7-name; key 66; shot 7-three
swipe; tap legs3; shot 7-legs; tap start; step name; step swipe
tap hundred; sleep 4; step tap; tap undo; sleep 2; step undone; tap hundred; sleep 4; shot 7-tap
sh kill $(sh ps | grep $P | awk '{print $2}'); sleep 4; ok "app is closed" "$([ -z "$(sh ps | grep $P)" ] && echo 1)"
open; shot 8-again; key 66; key 13 7 66; step killed                           # continue: 60
key 4; key 20 20 22 66; key 20 20 66 66; key 66; shot 8-drop; key 66; sleep 2; shot 9-cricket   # Cricket against a bot, the running match is dropped
tap treble n20 double n19 bull; sleep 4; step cricket; shot 9-marks
key 66; sleep 5; key 66; sleep 5
key 4; key 20 20 20 20 66; key 20 66; key 20 22 66; shot a-settings            # Turkish and light
key 4; key 66; sleep 3; shot b-cricket; [ $N = 4.4 ] && { sh settings put system accelerometer_rotation 0; sh settings put system user_rotation 1; sleep 5; shot b-sideways; sh settings put system user_rotation 0; sleep 5; }; key 4; key 20 20 20 66; shot c-history; key 20 66; shot d-result; key 4 66
saved
node "$HERE/saved.mjs" "$O/$N.xml" || R=1
ok "app is running" "$(sh ps | grep -c $P)"
sh "logcat -d" > "$O/$N.log"; grep -E "FATAL|AndroidRuntime.*(Exception|Error)|VerifyError|VFY.*renstek|ANR in $P" "$O/$N.log" | head -12
grep -E "Displayed.*(activity|cmp=)? *$P|Displayed .*$P" "$O/$N.log" | sed 's/.*Displayed/time to the first page:/'
[ $N = 2.3 ] && grep -nE "renstek|TextToSpeech|TTS|dalvikvm.*DexOpt|SurfaceFlinger|dropping" "$O/$N.log" | cut -c1-200 | tail -60 # TEMP
ok "no crash" "$([ "$(grep -E 'E/AndroidRuntime' "$O/$N.log" | grep -cE 'renstek|FATAL|Uncaught')" = 0 ] && echo 1)"
[ $R = 0 ] && echo "ALL OK $N" || echo "FAILED $N"; kill $EP 2>/dev/null; exit $R
