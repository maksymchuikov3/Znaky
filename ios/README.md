# Старт ПДР для iOS · перша ітерація

На Mac відкрийте весь репозиторій у гілці ios-development. Для запуску потрібен Xcode з SDK iOS 17 або новішим. З кореня виконайте `open ios/StartPDR.xcodeproj`, виберіть StartPDR та iPhone Simulator і натисніть ⌘R. Для фізичного телефона виберіть свій Team у Signing & Capabilities і власний Bundle Identifier. Поточний com.znaky.startpdr є тимчасовим.

Проєкт використовує відносні посилання на файли Android. Завантажуйте весь репозиторій. Навчальні дані та ілюстрації компілюються в пакет iOS без серверного API.

## Перевірка з кореня репозиторію

```sh
xcrun swiftc ios/Model.swift ios/Checks/main.swift -o /tmp/startpdr-check && /tmp/startpdr-check
xcodebuild -project ios/StartPDR.xcodeproj -target StartPDR -configuration Debug -sdk iphonesimulator CODE_SIGNING_ALLOWED=NO build
```

## Перевірка сценаріїв

- Авто → Почати навчання → Загальні положення → Закріпити тему. Відповіді з поясненнями за наявності посилання на правило.
- Іспит → пропустити питання → повернутися до нього після інших. Перевірити третю помилку й завершення часу у фоні.
- Профіль → Змінити транспорт → Мото або Човен. Човен має окремий частковий тест із 10 питань.

Перша збірка призначена для перевірки навчального маршруту. Уроки поки текстові. 3D, повний дизайн Android, озвучення, план, нагадування, історія та відновлення сесій ще не реалізовані. Локально запам’ятовується лише вибір курсу.

## Готова збірка для Simulator

У GitHub Actions відкрийте останній успішний iOS Simulator для цієї гілки. У розділі Artifacts завантажте StartPDR-Simulator і розпакуйте обидва ZIP до StartPDR.app. У Xcode відкрийте Xcode → Open Developer Tool → Simulator. Перетягніть StartPDR.app на екран симулятора iPhone. Ця збірка не встановлюється на фізичний iPhone.
