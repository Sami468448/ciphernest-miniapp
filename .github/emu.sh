set -u
APK="$1"
OUT="$2"
PKG=com.noor.dafq
mkdir -p "$OUT"
adb shell settings put global airplane_mode_on 1
adb shell cmd connectivity airplane-mode enable || true
adb shell svc wifi disable || true
adb shell svc data disable || true
adb install -r "$APK"
adb logcat -c
shot() {
  adb exec-out screencap -p > "$OUT/$1.png"
}
tap_text() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml "$OUT/ui.xml" >/dev/null 2>&1
  python3 - "$OUT/ui.xml" "$1" <<'PY' > "$OUT/xy.txt"
import re, sys
xml = open(sys.argv[1], encoding="utf-8").read()
want = sys.argv[2]
for m in re.finditer(r'<node [^>]*>', xml):
    n = m.group(0)
    t = re.search(r' text="([^"]*)"', n)
    d = re.search(r' content-desc="([^"]*)"', n)
    if (t and t.group(1) == want) or (d and d.group(1) == want):
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n)
        x1, y1, x2, y2 = map(int, b.groups())
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
PY
  if [ -s "$OUT/xy.txt" ]; then
    adb shell input tap $(cat "$OUT/xy.txt")
    echo "tapped $1"
  else
    echo "NOT FOUND $1"
  fi
}
fatal() {
  echo "----- crash check: $1"
  adb logcat -d -b crash | tail -80
  adb logcat -d | grep -E "AndroidRuntime|FATAL EXCEPTION|com.noor.dafq" | tail -60
  adb logcat -c
  adb logcat -c -b crash || true
}
adb shell am start -W -n $PKG/.StartActivity
sleep 8; shot 01-welcome; fatal welcome
tap_text "تسجيل الدخول بحسابك"
sleep 6; shot 01b-signin; fatal signin
adb shell dumpsys activity activities | grep -E "topResumedActivity|mResumedActivity" | head -2
adb shell input keyevent 4; sleep 3
adb shell am start -W -n $PKG/.StartActivity; sleep 4
tap_text "تصفّح بلا حساب"
sleep 8; shot 02-home; fatal home
tap_text "استكشاف"; sleep 4; shot 03-explore; fatal explore
tap_text "المحفوظات"; sleep 4; shot 04-saved; fatal saved
tap_text "حسابي"; sleep 4; shot 05-me; fatal me
tap_text "البث"; sleep 3
tap_text "طريقة العرض"; sleep 4; shot 06-grid; fatal grid
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.StartActivity
sleep 8; shot 07-relaunch; fatal relaunch
adb shell am start -W -a android.intent.action.VIEW -d "dafq://auth?code=x&state=y" $PKG
sleep 5; shot 08-callback; fatal callback
adb shell am start -W -a android.intent.action.VIEW -d "https://www.deviantart.com/someartist" $PKG
sleep 5; shot 09-artist; fatal artist
adb shell run-as $PKG cat files/last_error.txt 2>/dev/null || true
adb shell dumpsys activity activities | grep -E "mResumedActivity|topResumedActivity" | head -3
