# DrugScan for Android

DrugScan is a native Android app that lets you search for a medicine by name or scan its printed label. Scanning uses on-device ML Kit text recognition; the app shows recognized text lines so you can pick the medicine name before searching.

## Open and run

1. Open this folder in Android Studio (Giraffe or newer).
2. Let Gradle sync and install Android SDK 35 if prompted.
3. Run the `app` configuration on an Android 6.0+ device or emulator. Camera scanning needs camera permission and a working camera.

The app queries the public openFDA drug labeling API over HTTPS. An internet connection is required. FDA label data is US labeling and can be incomplete or out of date; the app is an information lookup, not a diagnosis or a source of personal dosing advice. Confirm medicine instructions with its package and a pharmacist or clinician.
