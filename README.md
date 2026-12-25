# DrugScan for Android

DrugScan is a native Android app that lets you search for a medicine by name or scan its printed label. Scanning uses on-device ML Kit text recognition; the app shows recognized text lines so you can pick the medicine name before searching.

## Download and install from GitHub

1. Open the [Actions](../../actions) tab in this repository.
2. Open the newest successful **Build Android APK** run.
3. In **Artifacts**, download **DrugScan-debug-apk** and unzip it.
4. Install `app-debug.apk` on your Android device. Android may ask you to allow installation from your browser or file manager.

Every push to `master` builds a fresh APK. You can also start a build from Actions → **Build Android APK** → **Run workflow**. Artifacts are kept for 30 days.

The app queries the public openFDA drug labeling API over HTTPS. An internet connection is required. FDA label data is US labeling and can be incomplete or out of date; the app is an information lookup, not a diagnosis or a source of personal dosing advice. Confirm medicine instructions with its package and a pharmacist or clinician.
