set -x
mkdir -p shots
tap() { adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb pull /sdcard/u.xml /tmp/u.xml >/dev/null; python3 - "$1" <<'PY'
import re,sys,subprocess,xml.etree.ElementTree as ET
for n in ET.parse('/tmp/u.xml').iter('node'):
    if n.get('text')==sys.argv[1] or n.get('content-desc')==sys.argv[1]:
        x1,y1,x2,y2=map(int,re.findall(r'\d+',n.get('bounds'))); subprocess.run(['adb','shell','input','tap',str((x1+x2)//2),str((y1+y2)//2)]); break
PY
}
APK=$(find app/build/outputs/apk -name '*release*.apk' | head -1)
python3 scripts/smoke_test.py "$APK" com.znaky.app "Далі" "Далі" "Далі" "Не зараз" "Ситуації в 3D" "Почати" "Ви, бо їдете прямо" || true
sleep 4
read W H < <(adb shell wm size | grep -o '[0-9]*x[0-9]*' | tail -1 | tr 'x' ' ')
adb exec-out screencap -p > shots/light-1.png
adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*45/100)) 600; sleep 2
adb exec-out screencap -p > shots/light-2.png
adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*45/100)) 600; sleep 2
adb exec-out screencap -p > shots/light-3.png
tap "Схема"; sleep 3
adb exec-out screencap -p > shots/light-4.png
tap "Місто"; sleep 3
adb exec-out screencap -p > shots/light-5.png
true
