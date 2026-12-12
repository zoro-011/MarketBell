# MarketBell

**Status: experimental Android prototype.** MarketBell keeps a shopping list and can ring when you are close to a shop listed in OpenStreetMap.

## What it does

- Set a permanent Home location from the phone’s current location while you are at home.
- Set Home manually by searching an address or entering latitude and longitude.
- Add and remove products from a local shopping list.
- Show an offline product illustration beside each item, with category matching for soap, toothpaste, milk, bread, rice, and detergent plus a generic grocery fallback.
- Ring and open a call-style full-screen reminder when you leave the saved Home area (about 150 metres).
- On the reminder, swipe right to mark an item bought, swipe up to remind again in five minutes, or swipe left to skip it for this trip.
- Keep a background notification while location monitoring is active.
- Check nearby mapped shops using OpenStreetMap as an additional reminder source.
- Preview the swipe screen safely or schedule a lock-screen test alert.

Shop matching depends on internet access, the public Overpass service, and shops being present in OpenStreetMap. It can miss unmapped stores, and Android battery controls can delay location updates or reminders. “Ring” means the app plays the phone’s alarm tone; it does not place a phone call. Full-screen alert display depends on Android notification and full-screen-intent settings. Five-minute reminders use an inexact fallback if Android restricts exact alarms.
## Privacy

Product names and the saved Home coordinates are stored locally on the device. While location reminders are enabled, MarketBell sends the current device coordinates to the public Overpass API to check for mapped shops. Searching for a Home address uses the device geocoding service. No account, ads, analytics, or location history is stored by this prototype. External geocoding and Overpass services may process requests according to their own policies.

## Permissions

The app requests location (including background location), notifications, and full-screen notification access for reminders. Internet access is used for shop lookup. It does not request phone-call or contacts permission.

## Build

Open this folder in Android Studio or Code on the Go, sync Gradle, and build the `app` debug variant. The project uses Android Gradle Plugin 8.7.3, JDK 17, and Android SDK 35.

GitHub Actions builds a debug APK on pushes and pull requests and stores it as the `marketbell-debug-apk` workflow artifact. Debug APKs are for evaluation and are not production-signed release packages.

## License

No license has been selected. Until one is added, do not assume the source is licensed for reuse or redistribution.
