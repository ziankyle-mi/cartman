# Cartman Privacy Policy

Effective date: December 28, 2026

Cartman is an offline Android grocery price scanner. It does not collect, transmit, or sell personal data.

## Camera permission

Cartman requests access to your device camera (`android.permission.CAMERA`) solely to read shelf price tags in real time.

- All text recognition runs locally on your phone through on-device Google ML Kit Text Recognition.
- No camera frames, photos, or extracted text ever leave your device.
- When you tap **Add to cart**, Cartman optionally saves a small cropped `160×80` JPEG of the price tag inside the app's private local storage (`filesDir/thumbs/`) so you can recognize items in your cart. Deleting an item or trip deletes its saved thumbnail.

## Data stored on your device

Cartman stores your shopping trips, item prices, quantities, optional notes, currency preference, and onboarding state locally on your phone using SQLite (Room) and SharedPreferences. Android cloud backup is disabled (`android:allowBackup="false"`). Uninstalling the app removes all local data permanently.

## Network access and third parties

Cartman declares no internet permission (`android.permission.INTERNET` is not requested), includes no analytics or crash-reporting SDKs, shows no ads, and requires no account.

## Contact

Questions or issues: open an issue at https://github.com/ziankyle-mi/cartman/issues.
