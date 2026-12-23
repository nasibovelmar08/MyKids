# MyKids

Дневник ребёнка для Android: рост и вес с графиком норм ВОЗ, размеры обуви и одежды, календарь прививок Минздрава АР
с напоминаниями, визиты к врачу, болезни, фото важных моментов, несколько детей.

- Kotlin, Jetpack Compose (Material 3), Room. Работает без интернета.
- Языки: English, Русский, Azərbaycanca (в Настройках).
- PIN и отпечаток, бэкап в zip вместе с фото, PDF для врача, виджет «Следующая прививка».
- Стиль и части кода — из MyWallet (тема, PIN, сборка) и MedClock (точные напоминания, фото, PDF).

## Версии

`android/version.properties`: 1.0.0 → … → 1.0.9 → 1.1.0 (каждая цифра 0–9), versionCode = X·10000 + Y·100 + Z.

## Сборка

GitHub Actions собирает APK при каждом push в `main` (артефакт `mykids-apk-N`).
Тег `vX.Y.Z` публикует GitHub Release с APK.
Подписанный release-APK собирается, если в секретах репозитория заданы
`SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`;
без них собирается debug-APK.
