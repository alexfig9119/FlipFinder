# FlipFinder for Android (personal use)

Native Android app for your tablet — **no Play Store required**. Find vehicles and boats on Facebook Marketplace in your **$500–$1,500** budget and estimate flip profit after repairs.

## What it does

- **Scan for Good Deals** — ranks imported listings by projected profit
- **Profit calculator** — resale estimate minus purchase price minus repairs (+ buffer %)
- **Comparable matching** — year, make/model, **mileage** (cars) or **hours** (boats)
- **In-app Marketplace browser** — log into Facebook on your tablet, open listings, tap capture to import
- **Clipboard import** — paste listing text from anywhere
- **Share intent** — share text/URLs from other apps into FlipFinder

## Install on your tablet (no store)

You need to build an APK once, then install it directly.

### Option A — Android Studio (easiest if you have a PC)

1. Install [Android Studio](https://developer.android.com/studio) on any Windows/Linux/PC (not required to be a Mac).
2. Open the `FlipFinderAndroid` folder.
3. **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. APK path: `app/build/outputs/apk/debug/app-debug.apk`
5. Copy the APK to your tablet (USB, email, Google Drive, etc.).
6. On the tablet: open the APK file and allow **Install unknown apps** for your file manager if prompted.

### Option B — Command line

On a machine with Android SDK installed:

```bash
cd FlipFinderAndroid
./gradlew assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

### Option C — Build on tablet with Termux (advanced)

Possible but awkward; a PC or cloud build is easier.

## Daily workflow

1. Open FlipFinder on your tablet.
2. **Scan** → **Open Marketplace Browser** → log into Facebook.
3. Browse vehicles/boats in your price range.
4. On a listing page, tap the **download/capture** icon in the top bar to import it.
5. Add a few **comparable** listings (manual add → toggle “Comparable only”) from similar ads.
6. Tap **Scan for Good Deals**.
7. Check the **Deals** tab for ranked opportunities.
8. Open a deal → adjust **repair estimate** slider → see updated profit.

## Settings

- Budget min/max (default $500–$1,500)
- Minimum profit target
- Repair buffer percentage
- Vehicle categories (car, truck, boat, etc.)

## Facebook Marketplace note

Meta does not offer a public search API. This app:

- Opens Marketplace in a **WebView** (you browse normally while logged in)
- **Captures** visible page text when you tap import
- **Scores** listings locally on your device

Data stays on your tablet (DataStore). No backend, no account with us.

## Project structure

```
FlipFinderAndroid/
├── app/src/main/java/com/flipfinder/app/
│   ├── domain/          # Deal analyzer, parser, comparables
│   ├── data/            # Models + repository
│   └── ui/              # Compose screens + Marketplace browser
├── app/src/test/        # Unit tests
└── README.md
```

## Run tests

```bash
./gradlew test
```

## Requirements

- Android 8.0+ (API 26+)
- Tablet or phone
- Internet for Marketplace browser

## Disclaimer

Personal research tool only. Verify titles, liens, and local laws before buying to resell. Facebook login and data access are your responsibility.
