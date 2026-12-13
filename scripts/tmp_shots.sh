set -x
mkdir -p shots
adb shell wm size 1080x2340; adb shell wm density 420; sleep 3
APK=$(find app/build/outputs/apk -name '*release*.apk' | head -1)
STEPS=("Далі" "Далі" "Далі" "Не зараз" "Ситуації в 3D" "Почати" "Легковий, що наближається праворуч")
for mode in light dark; do
  adb shell pm clear com.znaky.app
  if [ $mode = dark ]; then adb shell cmd uimode night yes; sleep 3; fi
  python3 scripts/smoke_test.py "$APK" com.znaky.app "${STEPS[@]}" || true
  sleep 4
  adb exec-out screencap -p > shots/$mode-1.png
  adb shell input swipe 540 1600 540 1000 400; sleep 2
  adb exec-out screencap -p > shots/$mode-2.png
done
true
