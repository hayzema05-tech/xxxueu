# Xaviergram — тестовая сборка

Это подготовленная брендированная база ExteraGram: имя приложения Xaviergram, пакет `com.xaviergram.messenger`, версия `0.1.0-alpha01` и GitHub Actions для сборки Full ARM64 Debug APK.

## Важно про API

В workflow указаны заведомо фиктивные `APP_ID` и `APP_HASH`, только чтобы проверить компиляцию. Они НЕ являются рабочими ключами Telegram. APK может собраться и установиться, но вход в Telegram с этими значениями работать не будет. Не публикуйте такую сборку как рабочую.

Для реального входа замените значения в шаге `Create temporary compile-only API configuration` в `.github/workflows/build-apk.yml` на собственные данные, полученные через https://my.telegram.org/apps. Не используйте чужие ключи.

## Как получить APK

1. Создайте пустой репозиторий GitHub.
2. Загрузите содержимое этого проекта в ветку `main` (не загружайте ZIP как один файл — распакуйте его).
3. Откройте вкладку **Actions** и выберите **Build Xaviergram APK**.
4. Нажмите **Run workflow**.
5. После успешной сборки откройте запуск workflow, раздел **Artifacts**, скачайте `Xaviergram-0.1.0-alpha01-debug-arm64` и извлеките APK.

## Сборка локально

Нужны JDK 17, Android SDK 37, Build Tools 36.0.0, NDK 29.0.14206865, CMake 4.0.0, Python 3.11 и инициализированные git submodules. Команда:

```bash
./gradlew :TMessagesProj:assembleFullArm64Debug
```

APK появится в `TMessagesProj/build/outputs/apk/`.

## Основа и лицензия

Проект основан на ExteraGram. Сохраняйте LICENSE, ADDITIONAL_TERMS.md и все upstream-уведомления. Это тестовый форк, не официальный клиент Telegram.
