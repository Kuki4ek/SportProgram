# Исправление ошибок сборки: состояния диалогов тренировки

В `MainAppScreens.kt` состояния `progressDialogOpen` и `cancelWorkoutDialogOpen` использовались в `AlertDialog` после завершения основного `Column`, но были объявлены внутри этого `Column`. В Kotlin локальные переменные из лямбды `Column { ... }` недоступны снаружи неё.

Исправление: обе переменные `remember(activeWorkoutTitle)` перенесены в область функции `HomeDashboardScreen`, перед `Column`. Логика отображения диалогов и их сброс при смене активной тренировки не изменена.

## Применение патча

Из корня `sport-app-android`:

```powershell
git apply .\SPORTAKUS_COMPOSE_SCOPE_FIX.patch
git diff --check
.\gradlew.bat :app:assembleDebug
```

Если применяешь файл патча из другой папки, укажи полный путь к нему.
