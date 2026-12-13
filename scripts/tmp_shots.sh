set -x
mkdir -p shots
APK=$(find app/build/outputs/apk -name '*release*.apk' | head -1)
python3 scripts/smoke_test.py "$APK" com.znaky.app "Далі" "Далі" "Далі" "Не зараз" "Ситуації в 3D" "Почати" "Легковий, що наближається праворуч" || true
sleep 3
adb exec-out screencap -p > shots/light-1.png
adb shell input swipe 540 1400 540 900 400; sleep 2
adb exec-out screencap -p > shots/light-2.png
adb shell cmd uimode night yes; sleep 4
adb shell input swipe 540 900 540 1400 400; sleep 2
adb exec-out screencap -p > shots/dark-1.png
adb shell input swipe 540 1400 540 900 400; sleep 2
adb exec-out screencap -p > shots/dark-2.png
true
