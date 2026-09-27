# Disc Golf Ljubljana — Native Android App (Kotlin + Jetpack Compose)

## Project Structure

```
disc-golf-kotlin/
├── build.gradle.kts              # Root build config
├── settings.gradle.kts           # Project settings
├── gradle.properties             # Gradle properties
├── app/
│   ├── build.gradle.kts          # App build config + dependencies
│   ├── proguard-rules.pro        # Proguard for release builds
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── res/values/themes.xml
│       └── java/com/discgolf/ljubljana/
│           ├── MainActivity.kt           # Entry point + root Compose layout
│           ├── data/
│           │   ├── Models.kt             # Course, GameRecord, PlayerStats, Screen enum
│           │   └── GameRepository.kt     # SharedPreferences + Gson persistence
│           ├── viewmodel/
│           │   └── GameViewModel.kt      # All game logic & state
│           └── ui/
│               ├── Theme.kt              # Colors, gradients, helper functions
│               ├── Components.kt         # Reusable composables (buttons, cards, badges)
│               └── Screens.kt            # All screens (Home, Setup, Play, Summary, History)
```

## How to Build

### Option 1: Open in Android Studio (Recommended)

1. Install **Android Studio Hedgehog (2023.1.1)** or newer
2. Open Android Studio → **File → Open** → select the `disc-golf-kotlin` folder
3. Wait for Gradle sync to complete (may take a few minutes the first time)
4. Click the green **Run ▶** button (or Shift+F10)
5. Select your phone or emulator

### Option 2: Build APK from Command Line

```bash
cd disc-golf-kotlin

# Make sure ANDROID_HOME is set (Android SDK location)
# On Mac: export ANDROID_HOME=~/Library/Android/sdk
# On Windows: set ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk
# On Linux: export ANDROID_HOME=~/Android/Sdk

# Build debug APK
./gradlew assembleDebug

# APK will be at:
# app/build/outputs/apk/debug/app-debug.apk
```

### Install on Phone

- **USB**: `adb install app/build/outputs/apk/debug/app-debug.apk`
- **File transfer**: Copy the APK to your phone and tap to install
  (enable "Install from unknown sources" in Settings first)

## Features

- 🥏 Full 18-hole Disc Golf Ljubljana course with par & distance for every hole
- 🎲 Random starting order
- 📊 Automatic throw order based on previous hole scores
- ➕➖ Easy score entry with +/- vs par display
- 🏆 Podium + full scorecard at end of round
- 📈 Persistent game history with per-player statistics
- 🎨 Dark theme designed for outdoor visibility

## Requirements

- Android 8.0 (API 26) or higher
- Android Studio Hedgehog+ for development
- JDK 17
