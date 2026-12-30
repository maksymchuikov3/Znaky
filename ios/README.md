# Старт ПДР для iPhone та iPad

Робоча гілка `ios-development`. Основа Android — [e3ef271](https://github.com/maksymchuikov3/Znaky/commit/e3ef271f552c79c296ff04625f4e6e60af5e5f6d). [Відповідність екранів і залишок робіт](PARITY.md).

## Запуск у Xcode

1. Візьміть **увесь репозиторій**. Проєкт використовує відносні посилання на `core` та `feature`.
2. На Mac потрібні Xcode з iOS SDK і симулятором iOS 17 або новішим, Python 3 та JDK 17. Перевірте `/usr/libexec/java_home -v 17`. Для першого завантаження залежностей Gradle і Kotlin потрібне інтернет-з’єднання.
3. Виконайте з кореня репозиторію ці команди.

```sh
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
bash ios/prepare.sh
open ios/StartPDR.xcodeproj
```

4. Виберіть схему StartPDR, модель iPhone у Simulator та натисніть ⌘R. Xcode повторно перевіряє графічні ресурси під час збірки. Якщо macOS використовує іншу Java, у параметрах збірки задайте JAVA_HOME зі значенням, яке вивела команда вище.

## Готова збірка симулятора

У GitHub Actions відкрийте успішний запуск iOS Simulator і завантажте StartPDR-Simulator. Розпакуйте обидва ZIP і перетягніть StartPDR.app у запущений iPhone Simulator. Збірка призначена лише для симулятора. Для встановлення на фізичний iPhone виберіть у Xcode свою команду в Signing & Capabilities та унікальний Bundle Identifier. `com.znaky.startpdr` тимчасовий. Для симулятора використано масштабовану іконку Android. Перед публікацією перевірте оригінал у роздільності 1024×1024, підпис і TestFlight.

## Як влаштовано проєкт

SwiftUI керує навігацією, теорією, практикою, іспитом та профілем. WKWebView відкриває локальні довідники й інтерактивні сцени. `engine/prepare.py` готує копії вихідного коду для Kotlin/JS у `ios/engine/build/input`. Зміни Android для цього не потрібні. JSON та зображення входять у пакет застосунку. Голос використовує системний синтез мовлення українською. Наявність голосу залежить від пристрою. Дані залишаються локально. Імпорт підтримує тільки копії курсу iOS.

## Перевірки з кореня

```sh
python3 ios/Checks/coverage.py
xcrun swiftc ios/Model.swift ios/Checks/main.swift -o /tmp/startpdr-check
/tmp/startpdr-check
```

У GitHub Actions графіка перевіряється окремо від збірки Xcode. Після змін спільного коду перевірте обидва процеси. Для порівняння з Android відкрийте однакові курси на обох пристроях і пройдіть сценарії з PARITY.md. Перед релізом потрібна окрема перевірка актуальності джерел запитань.
