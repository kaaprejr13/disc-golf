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

The Gradle wrapper is committed (Gradle 9.4.1, AGP 9.2.1). Set `JAVA_HOME` to Android Studio's JBR:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:testDebugUnitTest :app:assembleRelease --console=plain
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
Uninstalling deletes the app's data, so have them export a backup first (Settings → Backup &
restore → Export) and import it after installing. After everyone is on release-signed builds,
in-place updates work normally.

## Changing the data format (BACKUP_SCHEMA)

A build refuses to import a backup file whose `schema` is newer than its own, so after
bumping `BACKUP_SCHEMA` make sure anyone you swap backup files with updates too.
