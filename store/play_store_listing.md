# Cartman — Google Play Store Listing (Pre-Publish Pack)

Ready to paste into Google Play Console when you decide to publish. Not submitted yet.

## App Details

- **App name:** Cartman — Offline Price Scanner
- **Package ID:** `com.cartman.scanner`
- **Category:** Shopping (or Tools)
- **Short description (78 / 80 chars):**
  `Point at shelf price tags, lock the price offline, and track your live total.`

## Full Description

Cartman is an offline grocery price scanner built for one-handed supermarket trips. Point your phone at a shelf price tag, lock the retail price on-device, and tap once to add it to a live running total—no account, no ads, and no mobile signal required.

What it does:
- Live shelf-tag OCR: crops to the center reticle, picks the largest price on cluttered tags, ignores unit/promo text and barcodes, and stabilizes readings across frames.
- One-handed thumb controls: punched price-tag readout, pre-add quantity stepper, 500ms tap-debounced Add button, and a 4-second +1 / Undo toast for grabbing multiples fast.
- Visual cart without typing: saves a tiny cropped thumbnail of each scanned tag so you know what each line item is, plus optional notes and a manual keypad fallback for blurry or missing tags.
- Budget cap & trip history: set an optional spending limit (amber at 85%, red at 100%), rename trips, swipe to remove items, and archive completed trips locally.
- Works 100% offline: runs on-device ML Kit text recognition and stores trips in local Room SQLite with zero internet permission.

## Data Safety & Permissions

- **Collects or shares user data?** No.
- **Privacy Policy URL (once repo is public):** `https://github.com/ziankyle-mi/cartman/blob/main/PRIVACY.md`
- **Camera permission justification:** Used exclusively on-device to scan retail shelf price tags in real time via ML Kit Text Recognition. No images or data are transmitted off the device.

## Generated Store Graphics

- **App icon (512×512 PNG):** `store/ic_playstore_512.png`
- **Feature graphic (1024×500 PNG):** `store/feature_graphic_1024x500.png`
- **Phone screenshots:** Capture 2–4 real physical-phone screenshots during aisle testing (Phase 6) before submitting to Play Console.
