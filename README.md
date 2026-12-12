# MarketBell

**Status: early prototype.** MarketBell is an Android shopping reminder experiment. Add a product at a place such as home and the app can ring when you leave that saved location.

> Nearby-shop detection is not implemented yet. The animated preview in `docs/nearby-shop-concept.svg` illustrates the intended future experience; it is not a screenshot of the current app.

## Current prototype

- Add and remove shopping items.
- Save the current location with each item.
- Start a persistent location-monitoring service.
- Ring with an alarm-style screen when leaving a saved location (about a 150 m radius).
- Keep items on the list until you remove them.
- Store data locally on the device. The current app does not request internet access.

This prototype has not yet been compiled or tested on a physical phone. Background location updates can be delayed by Android or manufacturer battery controls.

## Permissions

- Precise location to save a place and monitor it.
- Background location so monitoring can continue when the app is closed.
- Notifications for the monitoring status and shopping alert.
- Full-screen intent access for the alarm-style screen when Android allows it.

The app does not need phone-call or contacts permission. It plays a ringtone; it does not make a phone call.

## Build

Open this folder as an Android project in Android Studio or Code on the Go, sync Gradle, then build the `app` debug variant. The project uses Android Gradle Plugin 8.7.3, JDK 17, and Android SDK 35.

GitHub Actions builds a debug APK on pushes and pull requests and saves it as a workflow artifact. The APK is for evaluation; it is not a signed production release.

## Privacy

The prototype stores item names and saved coordinates in local app preferences. It has no account, analytics, ads, or internet permission. This will need a fresh privacy review if nearby-shop discovery later uses an online place database.

## License

No license has been selected yet. Until a license is added, do not assume the source is licensed for reuse or redistribution.
