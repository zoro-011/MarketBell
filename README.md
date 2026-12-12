# MarketBell

**Status: experimental Android prototype.** MarketBell keeps a shopping list and can ring when you are close to a shop listed in OpenStreetMap.

## What it does

- Add and remove products from a local shopping list.
- When reminders are enabled, check the device location in the background.
- Query nearby mapped shops (within about 150 metres) using the OpenStreetMap Overpass API.
- Ring and show the shopping list when a nearby mapped shop is found, with a one-hour alert cooldown.
- Continue to show a background notification while location monitoring is active.

Shop matching depends on internet access, the public Overpass service, and shops being present in OpenStreetMap. It can miss unmapped stores, and Android battery controls can delay location updates. “Ring” means the app plays the phone’s alarm tone; it does not place a phone call. Full-screen alert display depends on Android notification and full-screen-intent settings.

## Privacy

Product names are stored locally on the device. While location reminders are enabled, MarketBell sends the current approximate coordinates to the public OpenStreetMap Overpass API to check for mapped shops. No account, ads, analytics, or location history is stored by this prototype. The public Overpass service may process requests according to its own policies.

## Permissions

The app requests location (including background location), notifications, and full-screen notification access for reminders. Internet access is used for shop lookup. It does not request phone-call or contacts permission.

## Build

Open this folder in Android Studio or Code on the Go, sync Gradle, and build the `app` debug variant. The project uses Android Gradle Plugin 8.7.3, JDK 17, and Android SDK 35.

GitHub Actions builds a debug APK on pushes and pull requests and stores it as the `marketbell-debug-apk` workflow artifact. Debug APKs are for evaluation and are not production-signed release packages.

## License

No license has been selected. Until one is added, do not assume the source is licensed for reuse or redistribution.