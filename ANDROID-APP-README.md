# Bhaph Momo & Foods — Android app

This Android app is a lightweight native WebView shell around the existing live storefront at https://bhaphmomo.onrender.com/.

It reuses the current website and its existing menu, cart/checkout and Instagram DM ordering flow rather than creating a second ordering backend. The app requests location permission only when the website asks for browser geolocation. Instagram links open outside the app.

## Build an APK

A GitHub Actions workflow is included at Actions → Build Bhaph Momo Android APK. It also runs automatically when files under android/ change. Download the `Bhaph-Momo-Android-APK` artifact from a successful workflow run.

The generated debug APK is for installation/testing. A Play Store release requires a separately signed release build and store listing.

## Local build

Install JDK 17, Android SDK 35 and Gradle 8.9, then run:

```sh
cd android
gradle assembleDebug
```
