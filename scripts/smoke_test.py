#!/usr/bin/env python3
"""Installs the APK on a running emulator, opens the main screens and fails on any crash.

Usage: smoke_test.py <apk> <package>
Catches problems unit tests can't see, such as R8 removing a class the app needs.
"""
import datetime
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

APK, PACKAGE = sys.argv[1], sys.argv[2]
# Earlier releases, to check that an update keeps the progress. CI downloads them; without them the check is skipped.
OLD_APKS = os.environ.get("OLD_APKS", "")


def adb(*args, check=True):
    out = subprocess.run(["adb", *args], capture_output=True, text=True, timeout=90)
    if check and out.returncode != 0:
        raise SystemExit(f"adb {' '.join(args)} failed ({out.returncode}): {out.stderr} {out.stdout[:500]}")
    return out.stdout


def alive():
    return adb("shell", "pidof", PACKAGE, check=False).strip() != ""


def crash_log():
    log = adb("logcat", "-d", "-b", "crash", check=False)
    return log if PACKAGE in log else ""


def screen_size():
    out = adb("shell", "wm", "size", check=False)
    m = re.findall(r"(\d+)x(\d+)", out)
    return tuple(map(int, m[-1])) if m else (1080, 1920)


def tap_text(text, last=False):
    """Taps the first on-screen element whose text or description equals `text`.

    With `last`, taps the last match instead: tab bar labels come after a screen's
    own headings with the same words (for example "Вчити").
    """
    root = ET.Element("hierarchy")
    up = last
    prev = None
    still = 0
    settle = 0
    for attempt in range(24):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml", check=False)
        xml = adb("shell", "cat", "/sdcard/ui.xml", check=False)
        try:
            root = ET.fromstring(xml[xml.find("<?xml"):] if "<?xml" in xml else xml)
        except ET.ParseError:
            time.sleep(1)
            continue
        matches = [n for n in root.iter("node") if text in (n.get("text"), n.get("content-desc"))]
        if matches:
            node = matches[-1] if last else matches[0]
            x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds")))
            w, h = screen_size()
            labels = {n.get("text") for n in root.iter("node")}
            # Only screens with the floating tab bar (its two labels are on screen).
            if not last and {"Головна", "Профіль"} <= labels and (y1 + y2) // 2 > h * 4 // 5:
                # The floating tab bar covers the bottom of the screen: scroll the target up first.
                adb("shell", "input", "swipe", str(w // 2), str(h * 3 // 4), str(w // 2), str(h // 2), "400", check=False)
                time.sleep(1)
                continue
            # Found by scrolling: the list may still move, or show only the lower edge of the target under the status bar.
            # A target whose middle is under the status bar cannot be tapped: it is pulled down until it shows.
            cut = y1 < h // 10 and (y2 - y1 < 36 or (y1 + y2) // 2 < h // 20)
            if attempt and not last and settle < (8 if cut else 3) and (xml != prev or cut):
                settle += 1
                if cut and (xml == prev or settle >= 3):
                    x = "6" if settle <= 4 else str(w // 2)
                    adb("shell", "input", "swipe", x, str(h * 2 // 5), x, str(h * 3 // 5), "400", check=False)
                    time.sleep(1)
                prev = xml
                continue
            adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
            time.sleep(2)
            if attempt:
                print(f"tapped {text} at {node.get('bounds')} after {attempt} tries", flush=True)
            return
        # Not visible yet: the target may be further down a scrolling screen.
        w, h = screen_size()
        # Scroll down until the screen stops moving, then look back up: a screen may already
        # be scrolled past the target. Tab labels always scroll up: that brings the bar back.
        still = still + 1 if xml == prev else 0
        if not up and still >= 3:
            up = True
        prev = xml
        x = str(w // 2)
        if text == "Трансмісія":
            x = str(w // 6)
        # A swipe that moved nothing may have started on a pinned part of the screen (the 3D scene on top,
        # the main button at the bottom): the next one starts in the middle.
        middle = still % 2 == 1
        if up:
            start, end = (h * 3 // 5, h * 17 // 20) if middle else (h * 2 // 5, h * 3 // 4)
            adb("shell", "input", "swipe", x, str(start), x, str(end), "400", check=False)
        else:
            # A swipe that starts on the middle tab of the floating bar does not scroll the screen under it.
            tabs = {"Головна", "Профіль"} <= {n.get("text") for n in root.iter("node")}
            start, end = (h * 3 // 4, h * 2 // 5) if tabs or middle else (h * 9 // 10, h * 11 // 20)
            adb("shell", "input", "swipe", x, str(start), x, str(end), "400", check=False)
        time.sleep(1)
    seen = [n.get("text") or n.get("content-desc") for n in root.iter("node") if n.get("text") or n.get("content-desc")]
    shot("not-found")
    raise SystemExit(f"'{text}' not found on screen. Visible: {seen}")


def check(step):
    log = crash_log()
    if log or not alive():
        print(log)
        raise SystemExit(f"App crashed after: {step}")
    print(f"ok: {step}", flush=True)


def check_portrait():
    """Turns the display sideways: the app must stay upright."""
    def rotation(side):
        adb("shell", "settings", "put", "system", "accelerometer_rotation", "0")
        adb("shell", "settings", "put", "system", "user_rotation", side)
        time.sleep(3)

    # With auto-rotate off, user_rotation is the way the phone is held for any app that allows turning.
    rotation("1")
    png = subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True, timeout=60).stdout
    width, height = int.from_bytes(png[16:20], "big"), int.from_bytes(png[20:24], "big")
    rotation("0")
    if width >= height:
        raise SystemExit(f"The app turned to landscape: {width}x{height}")
    print(f"Portrait kept: {width}x{height}", flush=True)


def exam_day():
    """The 15th of the next month as the calendar on home names it: «15 січня, п’ятниця»."""
    months = "січня лютого березня квітня травня червня липня серпня вересня жовтня листопада грудня".split()
    days = "понеділок вівторок середа четвер п’ятниця субота неділя".split()
    now = datetime.date.fromisoformat(adb("shell", "date", "+%Y-%m-%d").strip())
    day = (now.replace(day=1) + datetime.timedelta(days=32)).replace(day=15)
    return f"15 {months[day.month - 1]}, {days[day.weekday()]}"


EXAM_DAY = exam_day()


def launch(wait=6):
    adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/com.znaky.app.MainActivity")
    time.sleep(wait)


def see(text):
    """Fails unless some text or description on the screen contains `text`."""
    xml = ""
    for _ in range(6):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml", check=False)
        xml = adb("shell", "cat", "/sdcard/ui.xml", check=False)
        if text in xml:
            print(f"on screen: {text}", flush=True)
            return
        time.sleep(2)
    raise SystemExit(f"'{text}' is not on the screen: {re.findall(r'(?:text|content-desc)=\"([^\"]+)\"', xml)}")


def shot(name):
    # Screenshots for review go to ./shots (uploaded by CI).
    os.makedirs("shots", exist_ok=True)
    time.sleep(2)
    with open(f"shots/{name}.png", "wb") as f:
        f.write(subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True, timeout=60).stdout)


APP_NAME = "Старт ПДР"


def check_name():
    """The name outside the app (Android settings, launcher) and inside it on a narrow screen with the largest font."""
    adb("shell", "am", "start", "-W", "-a", "android.settings.APPLICATION_DETAILS_SETTINGS", "-d", f"package:{PACKAGE}")
    see(APP_NAME)
    shot("name-android-settings")
    w, h = screen_size()
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    time.sleep(2)
    adb("shell", "input", "swipe", str(w // 2), str(h * 4 // 5), str(w // 2), str(h // 5), "300")
    shot("name-launcher")
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    # 320 dp wide.
    adb("shell", "wm", "density", str(w * 160 // 320))
    adb("shell", "settings", "put", "system", "font_scale", "2.0")
    try:
        adb("shell", "am", "force-stop", PACKAGE)
        adb("shell", "am", "start", "-n", f"{PACKAGE}/com.znaky.app.MainActivity")
        for i in range(3):
            with open(f"shots/name-splash-{i}.png", "wb") as f:
                f.write(subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True, timeout=60).stdout)
            time.sleep(0.4)
        time.sleep(5)
        see(APP_NAME)
        shot("name-narrow-large-font")
    finally:
        adb("shell", "wm", "density", "reset")
        adb("shell", "settings", "put", "system", "font_scale", "1.0")
    adb("shell", "am", "force-stop", PACKAGE)
    launch()


LOCAL_TRANSPORT = "com.android.localtransport/.LocalTransport"


def android_copy():
    """Android's own backup into the emulator, a removal of the app and a new installation: the progress has to be back."""
    adb("shell", "bmgr", "enable", "true")
    print(adb("shell", "bmgr", "transport", LOCAL_TRANSPORT))
    adb("shell", "settings", "put", "secure", "backup_local_transport_parameters", "is_encrypted=true")
    out = adb("shell", "bmgr", "backupnow", PACKAGE)
    if f"Package {PACKAGE} with result: Success" not in out:
        raise SystemExit(f"Android backup failed: {out}")
    adb("uninstall", PACKAGE)
    adb("install", APK)
    launch(8)


# Progress made in a release, and where it has to be after this version is installed over it.
UPDATES = {
    "0.1.54": (
        ["Далі", "Далі", "Далі", "Не зараз", "Почати вчитись", "Загальні положення", "Як книга", "BACK", "BACK", "BACK", "20 випадкових", "ANSWER", "RESTART"],
        ["SEE:Дата іспиту", "Підтвердити", "SEE:До іспиту", "SEE:Змінити курс: Автомобіль", "SEE:Загальні положення"],
    ),
    "0.1.55": (
        ["Почати з категорії\u00a0B", "Додати дату іспиту", "Наступний місяць", EXAM_DAY, f"Зберегти {EXAM_DAY.split(',')[0]}", "Почати вчитись", "RESTART",
         "20 випадкових", "ANSWER", "RESTART"],
        # The home button follows the theory; the unfinished practice goes on from its own tile, with the answer given.
        ["SEE:Змінити курс: Автомобіль", "SEE:Продовжити навчання", "SEE:До іспиту", "20 випадкових", "SEE:Далі", "BACK"],
    ),
}

BACKUP_STEPS = [
    "Далі", "Пропустити", "Додати дату іспиту", "Наступний місяць", EXAM_DAY, f"Зберегти {EXAM_DAY.split(',')[0]}", "Почати навчання", "RESTART", "20 випадкових", "ANSWER", "RESTART",
    # The progress file: saved through the system window, then a changed course is put back from it.
    "Налаштування", "Резервна копія", "SHOT:backup", "Зберегти у файл", "WAIT:3", "SHOT:backup-system-save", "SYSTEM_SAVE", "WAIT:3", "SEE:Файл збережено", "SHOT:backup-saved", "BACK",
    "Тип транспорту", "Мотоцикл", "Зберегти", "Резервна копія", "Відновити з файлу", "WAIT:3", "SHOT:backup-system-open", "FILE:.backup", "WAIT:3", "SEE:Відновити з файлу?", "SHOT:backup-compare",
    "Відновити", "WAIT:8", "SEE:Прогрес відновлено", "SEE:Змінити курс: Автомобіль", "SEE:Продовжити навчання", "SHOT:backup-restored", "Закрити повідомлення про відновлення", "20 випадкових", "SEE:Далі", "BACK",
    # Back to what the phone had before the restore, then the same through Android: a new installation gets the course,
    # the unfinished practice, the answer and the exam date.
    "Налаштування", "Резервна копія", "Скасувати відновлення", "Повернути попередні дані", "WAIT:8", "SEE:Змінити курс: Мотоцикл",
    "ANDROID_COPY", "SEE:Прогрес відновлено", "SEE:Змінити курс: Мотоцикл", "SHOT:android-copy-restored",
    "Налаштування", "Тип транспорту", "Автомобіль", "Зберегти", "BACK", "SEE:До іспиту", "20 випадкових", "SEE:Далі", "BACK", "SHOT:android-copy-car", "TAB:Профіль", "SEE:менше 1%",
]
# A term whose picture is a live 3D scene: two shots show that it moves, then the dark theme. The emulator runs with
# animations switched off, and the app then keeps the still picture, so they are switched on for this part.
LIVE_TERM = [
    # A mechanism (reflections, a cut through the part), then a scene on the road.
    "PART", "ANIM:1", "Словник водія", "Амортизатор", "SHOT:slovnyk-amortyzator-1", "SHOT:slovnyk-amortyzator-2", "LOGGED:glossary scene: first frame",
    "BACK", "BACK", "Словник водія", "ПДР 1.10", *["SWIPE:500"] * 6, "Обгін", "SHOT:slovnyk-obgin-1", "SHOT:slovnyk-obgin-2", "BACK", "BACK",
    "Налаштування", "Темна", "BACK", "Словник водія", "ПДР 1.10", *["SWIPE:500"] * 6, "Обгін", "SHOT:slovnyk-obgin-dark", "WAIT:15",
    "SHOT:slovnyk-obgin-dark-later", "LOG:StartPdr3D", "BACK", "BACK", "Налаштування", "Світла", "BACK",
    # The guide from home: a row under «Будова авто».
    "PART", "SWIPE:1100", "SWIPE:1100", "SHOT:holovna-osnovy", "Основи керування ТЗ", "WAIT:2", "Посадка за кермом", "WAIT:3", "SHOT:osnovy-z-holovnoi", "BACK", "BACK",
    # The guide «Основи керування ТЗ» at the end of the theory: a live scene on a page of the reader.
    "PART", "ANIM:1", "Теорія ПДР", *["SWIPE:1100"] * 6, "Основи керування ТЗ", "SHOT:osnovy-zmist", "Швидкість і дистанція", "WAIT:6", "SHOT:osnovy-hlava-4",
    "TURN", "WAIT:6", "SHOT:osnovy-hlava-4-2", "LOGGED:glossary scene: first frame, zup_shvydkist", "TURN", "WAIT:5", "SHOT:osnovy-hlava-4-3", "BACK",
    "Посадка за кермом", "TURN", "WAIT:5", "SHOT:osnovy-hlava-1", "BACK", "BACK", "BACK",
    # «Будова»: the blocks, one block, one part with its live scene, the next part, the questions of a block.
    "PART", "ANIM:1", "Будова авто", "SHOT:bloky", "Гальма", "WAIT:6", "SHOT:blok-halma", "Дискові гальма", "WAIT:6", "SHOT:vuzol-dysk",
    "LOGGED:glossary scene: first frame, halm_dysk", "Далі: Барабанні гальма", "WAIT:5", "SHOT:vuzol-baraban", "BACK", "BACK", "Лампи на панелі", "Тест: 22 питання", "WAIT:3", "SHOT:blok-lampy-test",
    "PART", "RESTART", "Налаштування", "Темна", "BACK", "Будова авто", "SHOT:bloky-dark", "Догляд і перевірка", "WAIT:5", "SHOT:blok-dohliad-dark", "Рівень оливи", "WAIT:5", "SHOT:vuzol-olyva-dark",
    "BACK", "BACK", "BACK", "Налаштування", "Світла", "BACK", "ANIM:0",
]
DEFAULT_STEPS = [
    # First launch: only the vehicle, then the tour and home, not a test. The date is added on home; the reminder is offered after a lesson.
    "SHOT:first-launch", "Мотоцикл. Категорії A і A1", "SHOT:first-launch-moto", "Човен. Маломірні судна", "SHOT:first-launch-boat", "Автомобіль. Категорія B",
    "Далі",
    # The tour of the app: four moving scenes, then home.
    "WAIT:2", "SHOT:tour-theory", "Далі", "WAIT:3", "SHOT:tour-situations", "Далі", "WAIT:2", "SHOT:tour-overview", "Далі", "WAIT:3", "SHOT:tour-exam", "На головну", "SEE:Змінити курс: Автомобіль", "SHOT:first-home",
    "Додати дату іспиту", "Наступний місяць", EXAM_DAY, "SHOT:exam-date", f"Зберегти {EXAM_DAY.split(',')[0]}", "SHOT:home-with-date",
    # Exercise both paths to plan settings before any WebView or theme switches.
    "TAB:Профіль", "SHOT:progress-home", "TAB:Іспит", "SHOT:exam-tab", "План підготовки", "SHOT:plan-today",
    "Час і дні навчання", "SHOT:progress-settings", "BACK", "PLAN_SCROLL", "SHOT:before-calendar",
    "Весь план", "SHOT:plan-calendar", "BACK", "SHOT:plan-return", "BACK",
    "TAB:Профіль", "SCROLL", "SHOT:progress-week", "TOP", "Налаштування", "SHOT:profile-settings", "BACK",
    "TAB:Головна",
    # Every gear opens the same settings screen.
    "Налаштування", "Дата іспиту і план", "BACK", "SHOT:home-settings", "BACK",
    # Home: «Теорія ПДР» opens the contents and does not start the course; «Почати навчання» opens the first section.
    "Теорія ПДР", "BACK", "Почати навчання", "SEE:Як книга", "SEE:1.1", "SHOT:section-points", "Як книга", "SEE:МЕНЮ", "SHOT:resume-section", "Пункти", "SEE:Як книга", "BACK",
    # A section opens in «Пункти» from the contents too, with «Як книга» beside it (Maks, 2027-01-02).
    "Загальні положення", "SEE:Як книга", "SEE:1.1", "BACK", "BACK", "SEE:Продовжити навчання", "SEE:Розділ 1. Загальні положення", "SHOT:home-resume",
    "Теорія ПДР", "Дорожні знаки",
    # The game is dark in the light theme too: the status bar icons must be light there.
    "Гра", "SHOT:game-status-bar", "BACK", "BACK",
    # The reference cards of the theory: markings, the traffic officer and first aid.
    "Дорожня розмітка", "BACK",
    "Регулювальник", "Руки в сторони: усі боки", "BACK", "BACK",
    "Медицина", "Серцево-легенева реанімація", "BACK", "BACK",
    "BACK",
    "Продовжити навчання", "BACK", "BACK",
    # The vehicle changes from the card or in the settings, only after «Зберегти»; closing the sheet keeps the old one.
    "Змінити курс: Автомобіль · категорія B", "SHOT:vehicle-choice", "Мотоцикл", "Закрити без збереження", "Продовжити навчання", "BACK", "BACK",
    "Налаштування", "Тип транспорту", "Мотоцикл", "SHOT:vehicle-choice-moto", "Зберегти", "SHOT:settings-moto", "BACK", "SHOT:home-moto", "Почати навчання", "BACK", "BACK",
    # The skipper course: lessons, signs, the two books and the test by the rules, on home and in the profile.
    "Налаштування", "Тип транспорту", "Човен", "Зберегти", "BACK", "SHOT:home-boat",
    "Почати навчання", "Далі", "SHOT:boat-lesson", "Відкрити пункт", "SHOT:boat-point", "BACK", "BACK", "BACK", "Продовжити навчання", "BACK", "BACK",
    "Довідник", "SHOT:boat-guide", "BACK",
    "Знаки", "SHOT:boat-signs", "А.1", "SHOT:boat-sign", "BACK", "Назвати знак", "BACK", "BACK",
    "TAB:Тест", "SHOT:boat-test", "Почати тест", "SHOT:boat-question", "Закрити", "Завершити", "SHOT:boat-result", "Розібрати 10 питань", "SHOT:boat-review", "BACK", "На головну",
    "TAB:Профіль", "SHOT:profile-boat", "Продовжити курс", "BACK", "TAB:Головна",
    "NIGHT:yes", "SHOT:home-boat-dark", "Налаштування", "Тип транспорту", "SHOT:vehicle-choice-dark", "Автомобіль", "Зберегти", "BACK", "SHOT:home-car-dark", "NIGHT:no",
    # Sources of the questions: only in the settings, not on the exam tab.
    "TAB:Іспит", "SHOT:exam-tab-date", "Налаштування", "Про базу питань", "SHOT:sources", "Інші документи", "SHOT:source-documents", "BACK", "BACK",
    "Можливості застосунку", "Пропустити", "BACK", "TAB:Головна",
    # «Ситуації в 3D»: open the first scene, walk through the silent tour (3 steps),
    # switch views, answer, watch both animations, go through the breakdown step by step.
    "PART", "Ситуації в 3D", "SHOT:situations-gallery", "Рівнозначні перехрестя", "SHOT:topic-preview", "BACK", "Почати", "Далі", "Далі", "Почати", "SHOT:ticket", "Місто", "SHOT:city", "На весь екран", "Схема", "SHOT:situation-full", "Білет", "Згорнути", "Легковий, що наближається праворуч",
    "На весь екран", "SHOT:review-full", "Згорнути", "SHOT:review-summary", "Приклад ДТП", "Правильний проїзд",
    "SCROLL", "Далі", "WAIT:4", "SHOT:review-step-2", "Далі", "WAIT:4", "SHOT:review-step-3", "BACK", "BACK",
    "PART", "Збережене", "BACK",
    "Повторення", "SHOT:repetition", "BACK",
    "20 випадкових", "BACK",
    # «Словник водія»: the «Вгадати термін» game and the flashcards, then back home.
    "PART", "Словник водія", "Вгадати термін", "BACK", "Картки", "BACK", "BACK",
    "PART", "Будова авто", "Деталі", "WAIT:2", "SHOT:overview-actions", "На весь екран · 3D", "WAIT:18", "SHOT:vehicle-ready",
    # The sheet over the model: the whole description, the next part, the list of parts.
    "Повний опис", "SHOT:vehicle-sheet-full", "Наступна", "SHOT:vehicle-sheet-next", "BACK", "Усі деталі", "SHOT:vehicle-list", "Коробка передач", "SHOT:vehicle-picked",
    "Розібрати", "WAIT:15", "SHOT:vehicle-fullscreen", "Зібрати", "BACK",
    "Схема", "SHOT:vehicle-schema", "Список усіх деталей", "SHOT:vehicle-parts",
    # «Будова»: a part from the list, its full description with the quoted clause, the other views, the other vehicle.
    "Коробка передач", "SHOT:budova-part", "Повний опис", "SHOT:budova-full", "BACK", "Схема", "SHOT:budova-top", "Усі деталі", "Уроки", "SHOT:budova-lessons", "Деталі", "Авто з ДВЗ", "Мотоцикл", "SHOT:budova-moto", "BACK", "TOP", "Каталог", "До уроків", "SHOT:lessons", "Двигун", "BACK",
    # Both lessons used to render two tabs keyed by the same caption.
    "Мащення", "SHOT:oil-open", "Анімація", "BACK",
    "Охолодження", "SHOT:cooling-open", "Анімація", "BACK",
    "Механічна КПП", "SHOT:gearbox-open", "1-ша", "SHOT:gearbox-first", "CHECK_MUTED", "BACK",
    "Механічна КПП", "CHECK_MUTED", "BACK", "Акумулятор", "BACK", "BACK",
    # «Будова» 3D: x-ray, taken apart, one group in focus; screenshots in light and dark. Each course opens its own vehicle.
    "PART", "Будова авто", "Деталі", "WAIT:5", "SWIPE:240", "WAIT:15", "SHOT:overview-light-1", "Розібрати на вузли", "WAIT:3", "SHOT:overview-light-2", "LOG:StartPdr3D",
    "TOP", "Авто з ДВЗ", "Електромобіль", "WAIT:5", "SHOT:studio-ev", "SWIPE:240", "Розібрати на вузли", "WAIT:3", "SHOT:overview-ev-light-2", "TOP", "Електромобіль", "Авто з ДВЗ", "WAIT:5",
    "SWIPE:240", "Трансмісія", "WAIT:3", "SHOT:overview-light-3", "SCROLL", "SHOT:overview-light-4", "LOG:StartPdr3D", "BACK",
    "PART", "Налаштування", "Тип транспорту", "Мотоцикл", "Зберегти", "BACK",
    "Будова мотоцикла", "Деталі", "WAIT:5", "SHOT:studio-moto", "3D · 360°", "SHOT:live-moto", "SWIPE:240", "SHOT:overview-moto-light-1", "Розібрати на вузли", "WAIT:3", "SHOT:overview-moto-light-2",
    "Зібрати", "SWIPE:500", "SHOT:catalog-moto-light", "Ходова й гальма", "SWIPE:400", "SHOT:catalog-moto-group-light",
    "TOP", "Схема", "SHOT:schema-moto-light", "BACK",
    "PART", "NIGHT:yes", "Будова мотоцикла", "Деталі", "WAIT:5", "SWIPE:240", "Розібрати на вузли", "WAIT:3", "SHOT:overview-moto-dark-2",
    "Зібрати", "SWIPE:500", "SHOT:catalog-moto-dark", "TOP", "Схема", "SHOT:schema-moto-dark", "BACK", "NIGHT:no",
    "PART", "Налаштування", "Тип транспорту", "Човен", "Зберегти", "BACK",
    "Будова судна", "Деталі", "WAIT:5", "SWIPE:240", "SHOT:overview-boat-light-1", "Розібрати на вузли", "WAIT:3", "SHOT:overview-boat-light-2", "BACK",
    "NIGHT:yes", "Будова судна", "Деталі", "WAIT:5", "SWIPE:240", "Розібрати на вузли", "WAIT:3", "SHOT:overview-boat-dark-2", "BACK",
    "PART", "Налаштування", "Тип транспорту", "Автомобіль", "Зберегти", "BACK",
    "Будова авто", "Деталі", "WAIT:5", "SWIPE:240", "WAIT:15", "SHOT:overview-dark-1", "Розібрати на вузли", "WAIT:3", "SHOT:overview-dark-2",
    "Трансмісія", "WAIT:3", "SHOT:overview-dark-3", "SCROLL", "SHOT:overview-dark-4", "BACK", "NIGHT:no",
    # «Словник водія» screenshots for review (light and dark), saved to shots/ and uploaded by CI.
    "PART", "Словник водія", "SHOT:1-slovnyk-light", "Абсорбер", "SHOT:2-absorber-light", "BACK",
    "Актуатор зчеплення", "SHOT:10-aktuator-light", "BACK", "SWIPE:900", "SWIPE:900", "SHOT:11-slovnyk-nahoru", "Нагору", "SHOT:12-slovnyk-top",
    "Мото", "SHOT:6-slovnyk-moto-light", "Човен", "SHOT:7-slovnyk-choven-light", "Авто",
    "ПДР 1.10", "Автобус", "SHOT:3-avtobus-light", "NIGHT:yes", "SHOT:4-avtobus-dark", "BACK",
    "SHOT:5-slovnyk-pdr-dark", "Мото", "SHOT:8-slovnyk-moto-dark", "Човен", "SHOT:9-slovnyk-choven-dark", "Авто", "NIGHT:no", "BACK",
    *LIVE_TERM,
    "PART", "TAB:Іспит", "Почати іспит", "SHOT:exam-first", "Пропустити", "SHOT:exam-next",
    # The system may close the app during an exam: it opens again on the same question.
    "RESTART", "Питання 2 з 20. Список питань", "SHOT:exam-restored",
    # The review of a finished exam, one question per screen with the official clause.
    "Закрити", "Завершити", "SHOT:exam-result", "Розібрати 20 питань", "SHOT:exam-review", "Наступне", "SHOT:exam-review-2", "BACK",
]


def run(step):
    if step == "BACK":
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(2)
    elif step == "CHECK_MUTED":
        # Read accessibility state without starting narration or the animation.
        for _ in range(5):
            adb("shell", "uiautomator", "dump", "/sdcard/lesson.xml")
            xml = adb("shell", "cat", "/sdcard/lesson.xml")
            if 'content-desc="Увімкнути озвучення"' in xml and 'content-desc="Грати"' in xml:
                break
            w, h = screen_size()
            adb("shell", "input", "swipe", "8", str(h*3//4), "8", str(h//2), "450")
            time.sleep(1)
        else:
            raise SystemExit("Lesson did not open paused and muted")
    elif step == "PLAN_SCROLL":
        # Use the same gutter as TOP. A centre swipe can start on the large primary action.
        w, h = screen_size()
        print(f"Plan scroll on {w}x{h}", flush=True)
        adb("shell", "input", "swipe", "6", str(h * 7 // 8), "6", str(h // 2), "550")
        time.sleep(2)
    elif step == "RESTART":
        adb("shell", "am", "force-stop", PACKAGE)
        adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/com.znaky.app.MainActivity")
        time.sleep(6)
    elif step == "SCROLL":
        w, h = screen_size()
        adb("shell", "input", "swipe", str(w // 2), str(h * 3 // 4), str(w // 2), str(h // 3), "400")
        time.sleep(2)
    elif step == "TOP":
        # Back to the top of a scrolling screen.
        w, h = screen_size()
        # Stay in the side padding to avoid hitting the 3D viewer on slow devices.
        x = "6"
        for _ in range(5):
            adb("shell", "input", "swipe", x, str(h // 4), x, str(h * 9 // 10), "300", check=False)
        time.sleep(2)
    elif step.startswith("SWIPE:"):
        # Scrolls the content up by about this many pixels.
        w, h = screen_size()
        dy = int(step[6:])
        adb("shell", "input", "swipe", str(w // 5), str(h * 9 // 10), str(w // 5), str(h * 9 // 10 - dy), "600", check=False)
        time.sleep(2)
    elif step == "TURN":
        # The next page of the reader, with a swipe below the pictures.
        w, h = screen_size()
        adb("shell", "input", "swipe", str(w * 4 // 5), str(h * 3 // 4), str(w // 5), str(h * 3 // 4), "250", check=False)
        time.sleep(2)
    elif step.startswith("LOG:"):
        # Prints the app's log lines with this tag (diagnostics of WebView screens).
        print(adb("logcat", "-d", "-s", f"{step[4:]}:*", check=False)[-4000:])
    elif step.startswith("LOGGED:"):
        if step[7:] not in adb("logcat", "-d", "-s", "StartPdr3D:*", check=False):
            raise SystemExit(f"Not in the log: {step[7:]}")
    elif step.startswith("ANIM:"):
        adb("shell", "settings", "put", "global", "animator_duration_scale", step[5:])
    elif step.startswith("WAIT:"):
        time.sleep(int(step[5:]))
    elif step.startswith("FILE:"):
        # A file in the system window, by a part of its name.
        see(step[5:])
        root = ET.fromstring(adb("shell", "cat", "/sdcard/ui.xml"))
        node = next(n for n in root.iter("node") if step[5:] in n.get("text", ""))
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds")))
        adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
    elif step == "ANSWER":
        # The first answer of the question on the screen, whatever it says.
        w, h = screen_size()
        for _ in range(8):
            adb("shell", "uiautomator", "dump", "/sdcard/ui.xml", check=False)
            root = ET.fromstring(adb("shell", "cat", "/sdcard/ui.xml"))
            boxes = [list(map(int, re.findall(r"\d+", n.get("bounds")))) for n in root.iter("node") if n.get("class") == "android.widget.RadioButton"]
            # Nothing covers the answers before one is chosen, and a long one can fill half of the screen.
            boxes = [b for b in boxes if b[3] - b[1] >= 40 and (b[1] + b[3]) // 2 < h * 9 // 10]
            if boxes:
                break
            adb("shell", "input", "swipe", "8", str(h * 3 // 4), "8", str(h // 2), "400")
            time.sleep(1)
        else:
            shot("no-answers")
            raise SystemExit(f"No answers on the screen: {[n.get('text') for n in root.iter('node') if n.get('text')]}")
        adb("shell", "input", "tap", str((boxes[0][0] + boxes[0][2]) // 2), str((boxes[0][1] + boxes[0][3]) // 2))
        time.sleep(2)
        if "Відповісти" in {n.get("text") for n in root.iter("node")}:
            tap_text("Відповісти")
        shot("answered")
    elif step == "SYSTEM_SAVE":
        # The button of the system window: its words depend on the language and the Android version.
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        root = ET.fromstring(adb("shell", "cat", "/sdcard/ui.xml"))
        node = next(n for n in root.iter("node") if n.get("resource-id") == "android:id/button1" or n.get("text", "").lower() == "save")
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds")))
        adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
    elif step == "ANDROID_COPY":
        android_copy()
    elif step.startswith("SEE:"):
        see(step[4:])
    elif step.startswith("SHOT:"):
        shot(step[5:])
    elif step.startswith("NIGHT:"):
        adb("shell", "cmd", "uimode", "night", step[6:], check=False)
        time.sleep(4)
    elif step.startswith("TAB:"):
        tap_text(step[4:], last=True)
    else:
        tap_text(step)
    check(step)


adb("logcat", "-c", check=False)
for version, (before, after) in UPDATES.items():
    old = os.path.join(OLD_APKS, f"rushai-{version}.apk")
    if not OLD_APKS or not os.path.isfile(old):
        print(f"No {version} to update from", flush=True)
        continue
    adb("install", old)
    launch()
    for step in before:
        run(step)
    # The version code of a CI build is lower than that of a release.
    adb("install", "-r", "-d", APK)
    packages = adb("shell", "pm", "list", "packages", "com.znaky").split()
    if packages != [f"package:{PACKAGE}"]:
        raise SystemExit(f"The update made a second app: {packages}")
    launch()
    for step in after + ["TAB:Профіль", "SEE:менше 1%", f"SHOT:updated-from-{version}"]:
        run(step)
    print(f"Update from {version} keeps the progress", flush=True)
    adb("uninstall", PACKAGE)
if not sys.argv[3:]:
    adb("install", APK)
    launch()
    for step in BACKUP_STEPS:
        run(step)
    # Otherwise Android would bring this progress to the next installation too.
    adb("shell", "bmgr", "wipe", LOCAL_TRANSPORT, PACKAGE)
    adb("shell", "bmgr", "enable", "false")
    adb("uninstall", PACKAGE)
adb("install", "-r", APK)
launch()
check("launch")
check_portrait()
check("portrait lock")
check_name()
check("name")
failed = []
steps = ["Далі", "Пропустити", "WAIT:2", *LIVE_TERM] if sys.argv[3:] == ["LIVE_TERM"] else sys.argv[3:] or DEFAULT_STEPS
i = 0
while i < len(steps):
    if steps[i] == "PART":
        i += 1
        continue
    try:
        run(steps[i])
        i += 1
    except SystemExit as e:
        # A crash ends the run. A step that is not on the screen ends only its part: the next one starts from home,
        # so one run shows everything that does not fit. The test still fails at the end.
        if crash_log() or not alive() or "PART" not in steps[i:]:
            raise
        print(f"FAILED {steps[i]}: {e}", flush=True)
        shot(f"failed-{len(failed) + 1}")
        failed.append(steps[i])
        i += steps[i:].index("PART") + 1
        adb("shell", "cmd", "uimode", "night", "no", check=False)
        run("RESTART")
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml", check=False)
        course = "Автомобіль"
        if steps[i:i + 2] == ["NIGHT:yes", "Будова мотоцикла"]:
            course = "Мотоцикл"
        if steps[i:i + 3] == ["Налаштування", "Тип транспорту", "Автомобіль"]:
            i += 5
        if f"Змінити курс: {course}" not in adb("shell", "cat", "/sdcard/ui.xml", check=False):
            for step in ("Налаштування", "Тип транспорту", course, "Зберегти", "BACK"):
                run(step)
if failed:
    raise SystemExit(f"Not found on screen: {failed}")
print("Smoke test passed")
