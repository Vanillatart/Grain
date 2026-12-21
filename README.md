# Grain

A calm, offline expense tracker for Android. Allowance-style quick entry, a Buckwheat-style
dashboard, Material 3 design, and Excel export. Kotlin + Jetpack Compose.

## Features
- **Daily allowance**: set a monthly budget; Home shows what you can still spend *today*.
  Unspent money rolls forward, overspending shrinks tomorrow's allowance. Income you log adds to the month.
- **Fast entry**: tap Add, type the amount on the big keypad, tap a category, press Add. Note, date and
  income are optional. Your last-used category is pre-selected.
- **Dashboard**: last-7-days chart with allowance line, month view with daily bars, category breakdown,
  average per day, biggest expense. Browse any past month.
- **History**: grouped by day with daily totals. Tap an entry to edit; delete has Undo.
- **Export**: Excel (.xlsx with Transactions / Monthly / Categories sheets), CSV, and a JSON backup you can restore.
- **Themes**: 6 palettes (Wheat, Ocean, Forest, Berry, Sunset, Slate), light/dark/system,
  Material You wallpaper colours (Android 12+), and pure-black AMOLED mode.
- **Custom categories** and currency symbol (default ₹, Indian digit grouping).

## Privacy
- The manifest declares **no permissions**, so the app cannot reach the internet at all.
- Only dependencies: AndroidX + Jetpack Compose. No analytics, ads, crash reporters or network libraries.
- Data is stored in the app's private storage (`grain.json`). Android cloud backup is switched off.
- Exports go wherever you choose via the system file picker, so no storage permission is needed.

## Build
1. Install the latest stable Android Studio.
2. File > Open > select this `Grain` folder and let Gradle sync (it downloads Gradle 8.7 and dependencies once).
3. Run on an emulator or a USB-connected phone (Android 8.0 / API 26+).
4. APK: Build > Build Bundle(s) / APK(s) > Build APK(s).

## Layout
`app/src/main/java/com/grain/app/`
- `Models.kt`, `Repo.kt`, `AppViewModel.kt`: data, storage, state
- `Calc.kt`: allowance maths, money formatting, month stats
- `Exporter.kt`: dependency-free .xlsx / CSV writer
- `Theme.kt`: palette generator + Material You
- `EntrySheet.kt`, `HomeScreen.kt`, `InsightsScreen.kt`, `HistoryScreen.kt`, `SettingsScreen.kt`, `MainActivity.kt`: UI

## Get an APK without Android Studio
1. Create a free GitHub account and a new **private** repository.
2. Upload the contents of this folder to it (use "Add file > Upload files", and make sure the hidden
   `.github` folder is included; or use `git push`).
3. Open the **Actions** tab. The "Build APK" workflow starts by itself (takes about 5 minutes).
4. Open the finished run, download the **Grain-apk** artifact, unzip it, and copy `app-debug.apk`
   to your phone. Tap it to install (allow "install unknown apps" for your file manager when asked).
