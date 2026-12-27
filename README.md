# cartman

offline android grocery price scanner. point the camera at a shelf price tag, lock the main retail price on-device, tap once to add to a running total, and check out without typing or signal.

## what it does

- opens with a 3-step first-run onboarding (aim & lock, one-handed controls, currency + optional budget setup) and launches straight into the camera on every trip after
- runs CameraX (`Preview` + `ImageAnalysis`) with tap-to-focus, a 65% dark scrim around a centered horizontal reticle, low-light Y-plane luma detection (`< 55` amber torch hint), and a torch toggle
- parses cluttered supermarket shelf tags offline via ML Kit Text Recognition v2 using a largest-font heuristic, `₱` / `Php` / `P` / `$` / `€` / `£` prefixes, superscript centavo pairing, digit-gated OCR cleanup, unit/promo/barcode filtering, and a 3-frame stabilizer with 1.5s stale unlock
- keeps every primary control inside the bottom 35% thumb zone with 48dp+ touch targets: punched-hole ivory price tag pill, pre-add quantity stepper, 60dp add CTA with 500ms tap debounce, and a 4-second floating `+1` / `Undo` toast
- saves a cropped `160×80` shelf-tag JPEG directly from the analysis bitmap (no third `ImageCapture` use case) and cleans up files when items or trips are deleted
- includes a manual numeric keypad sheet with optional item notes for blurry, glare-heavy, or missing tags
- stores trips and line items locally in Room SQLite using integer cents (`Long`) with indexed foreign keys, live `SUM(unitPriceCents * quantity)` totals, editable trip titles, optional budget caps (amber at 85%, red at 100%), swipe-to-delete with undo, and an archived trip history screen with monthly totals
- uses the Android 12+ Jetpack `SplashScreen` compat API with a Material 3 emphasized-decelerate exit transition and bundled offline `Plus Jakarta Sans` + `JetBrains Mono` fonts

## interface

obsidian `#0e1013` ground, `#181b21` elevated surfaces with 8% whisper rims, warm ivory `#f9f7f0` item cards, supermarket gold `#f5c518` primary actions, and emerald `#24c068` price-lock brackets.

## stack

kotlin `2.3.20` · jetpack compose (material 3) · camerax `1.5.2` · ml kit text recognition v2 `16.0.1` · room `2.8.5` (ksp) · core-splashscreen · manual `AppContainer`

## layout

```text
app/src/main/kotlin/com/cartman/scanner/
  CartmanApp.kt        manual AppContainer (Room DB, repository, preferences)
  MainActivity.kt      SplashScreen exit animation + edge-to-edge host
  ocr/                 PriceParser, FrameStabilizer, ReticleAnalyzer
  data/                Room entities, DAO, database, CartRepository, MoneyFormatter, PreferencesStore
  ui/
    theme/             Obsidian color tokens, bundled offline fonts, Material 3 theme
    OnboardingScreen.kt, ScannerScreen.kt, ActiveCartSheet.kt,
    ManualPriceSheet.kt, TripHistoryScreen.kt, Components.kt, CartmanViewModel.kt
```

## commands

requires jdk 17+ and android sdk 36 (`minSdk 26`, `targetSdk 35`).

```powershell
# jvm unit tests (price parser, frame stabilizer, money formatter)
.\gradlew.bat testDebugUnitTest

# build debug apk
.\gradlew.bat assembleDebug

# instrumented compose + room flow test (emulator or connected device)
.\gradlew.bat connectedDebugAndroidTest

# install to a connected phone over adb
adb install -r app\build\outputs\apk\debug\app-debug.apk
```
