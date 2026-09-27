# Building & distributing the APK

The app is sideloaded (no Play Store). To hand it to friends and let them **update in place**
later, every APK you distribute must be signed with the **same key** and carry a **higher
`versionCode`** than the previous one.

## One-time: create a signing keystore

```powershell
& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v `
  -keystore discgolf-release.jks -keyalg RSA -keysize 2048 -validity 10000 `
  -alias discgolf
```

Keep `discgolf-release.jks` and its passwords safe and backed up — lose them and you can no
longer ship updates that install over existing copies. Then create `keystore.properties` in
the project root (next to `settings.gradle.kts`); it is read by `app/build.gradle.kts` and
should be kept out of version control:

```properties
storeFile=C:/path/to/discgolf-release.jks
storePassword=********
keyAlias=discgolf
keyPassword=********
```

## Build the release APK

No `gradlew` is committed — use the cached Gradle 8.5 + Android Studio's JBR:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
& "C:\Users\<you>\.gradle\wrapper\dists\gradle-8.5-bin\5t9huq95ubn472n8rpzujfbqh\gradle-8.5\bin\gradle.bat" `
  -p "C:\path\to\disc-golf-kotlin" `
  :app:assembleRelease --console=plain
```

The signed APK lands at `app/build/outputs/apk/release/app-release.apk`. Send that file to
your friends (any messaging app / shared drive).

## Each subsequent release

1. Bump `versionCode` (and ideally `versionName`) in `app/build.gradle.kts`.
2. `:app:assembleRelease` with the **same** keystore.
3. Friends open the new APK; it updates over the old one, keeping their local data.

## First switch from a debug build

If anyone already has a **debug-signed** build installed, the first **release-signed** APK
won't update over it (different signing key) — they must uninstall then install the new one.
That wipes only the local copy: once they reconnect Group Sync, their shared data merges back
from the server. After everyone is on release-signed builds, in-place updates work normally.

## Onboarding a friend

1. Install the APK.
2. Install **Tailscale** and accept your tailnet invite (one time).
3. Open **Settings → Group Sync → paste the group code** you send them, tap **Connect**.

You generate that code on your own device after setting up sync (Settings → Group Sync →
**Copy group code**), or build it from your server URL, group id and token. The server itself
is in [`server/`](server/README.md).
