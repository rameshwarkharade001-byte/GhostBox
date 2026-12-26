# GhostBox v1.0 (Veltrix-Style Dark UI)

100% Offline WhatsApp Deleted Message + Instagram Unsent DM Recovery + Direct Chat App.

## How to Build APK (Zero PC Required!)
1. Extract this ZIP and upload the contents to a new GitHub repository.
2. Go to the **Actions** tab in your GitHub repo.
3. Click **Build GhostBox APK** -> **Run workflow**.
4. In 2 minutes, download `GhostBox-v1.0-debug.apk` directly to your phone!

## Adding Start.io Ads
1. Open `app/build.gradle` and uncomment `implementation 'com.startapp:inapp-sdk:5.0.2'`.
2. Open `MainActivity.java` and uncomment `StartAppSDK.init(this, "YOUR_STARTIO_APP_ID", true);` with your actual Start.io App ID.
