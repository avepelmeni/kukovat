# Куковать — счётчик дней контракта

Kotlin + Jetpack Compose. minSdk 26.

## Сборка APK без Android Studio
1. Создай репозиторий на GitHub и залей туда содержимое этой папки.
2. Вкладка Actions → Build APK → Run workflow (или просто push в main).
3. Скачай артефакт `kukovat-debug-apk`, внутри `app-debug.apk`.

## Свои мемы и звуки
По умолчанию вместо картинок показываются эмодзи, а звуки синтезируются кодом.
Чтобы подставить свои, положи файлы с ТОЧНЫМИ именами:

Картинки (png/jpg) в `app/src/main/res/drawable/`:
- `meme_home` — «Я буду дома вовремя»
- `meme_cat_laugh` — ржущий кот
- `meme_nonono` — «No no no, mister fish...»
- `meme_fox` — лиса в баре «Соболезную»
- `meme_win` — «Поздравляю, вы прошли игру»

Звуки (mp3/ogg/wav) в `app/src/main/res/raw/` (папку создай):
- `snd_win` — мемный звук поздравления
- `snd_laugh` — издевательский смех
