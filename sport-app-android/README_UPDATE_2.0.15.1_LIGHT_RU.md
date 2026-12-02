# Исправление сборки 2.0.15.1-light

В `ShopScreens.kt` вызовы Material 3 `FilterChip` использовали экспериментальный API.
Добавлен явный opt-in `@OptIn(ExperimentalMaterial3Api::class)` для `ShopScreen` и `ProductEditorDialog`.

Версия приложения обновлена до `2.0.15.1-light` (`versionCode = 44`).

Проверка: изменение устраняет именно две ошибки opt-in, показанные в логе `:app:compileDebugKotlin`. Полную сборку необходимо повторить в Android Studio на машине с Android SDK.
