# Меню на бюджет

Android-приложение: меню на день, неделю или месяц под бюджет семьи и цены Рами Леви или Хаци Хинам, со списком покупок и рецептами. Работает на русском и иврите.

**Скачать APK (Android):** https://github.com/dejure-xvii/menu-budget/releases/latest/download/menu-budget.apk

**iPhone:** открыть https://dejure-xvii.github.io/menu-budget/ в Safari → «Поделиться» → «На экран „Домой“».

## Как устроено

- `web/index.html` — всё приложение: экраны, цены, рецепты.
- `android/` — оболочка Android (WebView), которая показывает `web/index.html`.
- `update.json` — что сейчас считается последней версией. Его читает кнопка «Проверить обновления».
- `.github/workflows/build.yml` — GitHub сам собирает APK при каждом изменении и выкладывает его в Releases.

## Как выпустить обновление

**Только цены, блюда или дизайн:** поменять `web/index.html` (поднять `APP.web` внутри него), потом в `update.json` поднять `web_version` до того же числа. Приложение подтянет это по кнопке, переустанавливать не нужно.

**Новая версия APK** (изменения в `android/`): поднять `versionCode` и `versionName` в `android/app/build.gradle`, затем в `update.json` поставить такие же `app_code` и `app_version`. Приложение предложит скачать новый APK.

Ключ подписи лежит в `android/keystore/` прямо в репозитории — так проще для семейного приложения. Для публикации в Google Play его нужно заменить и хранить в секретах GitHub.
