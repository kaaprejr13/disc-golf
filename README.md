# Disc Golf

An Android scorekeeper and stats app for a group of friends who play disc golf together.
Score a round with one tap per player per hole. The app then keeps the season table, ratings,
rivalries and bragging rights up to date.

Everything is stored on the phone. The app has no internet permission, no accounts and no
servers.

<table>
  <tr>
    <td><img src="disc-golf-kotlin/app/src/screenshotTestDebug/reference/com/discgolf/ljubljana/ui/screens/home/HomeScreenshotsKt/HomeDaylight_Default_c20b42c9_0.png" width="200" alt="Home screen"></td>
    <td><img src="disc-golf-kotlin/app/src/screenshotTestDebug/reference/com/discgolf/ljubljana/ui/screens/round/HoleScreenshotsKt/HoleNeon_Default_c20b42c9_0.png" width="200" alt="Scoring a hole"></td>
    <td><img src="disc-golf-kotlin/app/src/screenshotTestDebug/reference/com/discgolf/ljubljana/ui/screens/stats/StatsScreenshotsKt/StatsTableDaylight_Default_c20b42c9_0.png" width="200" alt="Season table"></td>
    <td><img src="disc-golf-kotlin/app/src/screenshotTestDebug/reference/com/discgolf/ljubljana/ui/screens/wrapped/WrappedScreenshotsKt/WrappedChampion_Default_c20b42c9_0.png" width="200" alt="Season Wrapped"></td>
  </tr>
  <tr>
    <td align="center">Home</td>
    <td align="center">Scoring a hole</td>
    <td align="center">Season table</td>
    <td align="center">Season Wrapped</td>
  </tr>
</table>

## Download and install

1. On your Android phone (8.0 or newer), open the
   [latest release](https://github.com/kaaprejr13/disc-golf/releases/latest) and download
   the `.apk` file under **Assets**.
2. Open the downloaded file. If Android asks, allow your browser or file manager to
   **install unknown apps**, then tap **Install**.
3. To update later, download the new `.apk` from the same page and install it over the old
   one. Your rounds and settings are kept.

If Play Protect warns that the app is unknown, tap **More details → Install anyway**. The app
isn't on the Play Store, so Google hasn't scanned it.

## Features

- **Fast scoring.** Tee order, one tap per player per hole, live standings, and a scorecard
  you can fix afterwards. An unfinished round survives the app being closed.
- **DGR rating.** A per-round performance rating (1.00 is a solid round) with form and
  trends over time.
- **Seasons.** A calendar-year table with points for every round, a Hall of Champions and a
  shareable Season Wrapped recap.
- **Rivalries.** Head-to-head records, rivalry belts that change hands, and the beer ledger
  of who owes whom.
- **Match report.** Podium, ratings and funny awards after every round, plus achievements
  over time.
- **Courses and handicaps.** Custom courses with par and distance per hole, and optional
  handicaps for net scores.
- **Home-screen widgets** for the season, the round in progress and the top 3.
- **Themes and languages.** Daylight, Neon pitch, a high-contrast Sun theme for bright
  sunlight, and Trail at dusk. English and Slovenian.

## Your data

Rounds, players, courses and settings live only in the app's storage on your phone. To move
them to a new phone, open **Settings → Backup & restore**, export a file, and import it on
the other phone. The app also keeps a rolling automatic backup in its own storage folder.

## Building

To build it yourself, use Android Studio or the Gradle wrapper:

```powershell
cd disc-golf-kotlin
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

The debug APK lands in `disc-golf-kotlin/app/build/outputs/apk/debug/`. On macOS or Linux,
use `./gradlew` and point `JAVA_HOME` at a JDK 17+.

For signed release builds and versioning, see
[disc-golf-kotlin/RELEASE.md](disc-golf-kotlin/RELEASE.md). For the project layout, see
[disc-golf-kotlin/README.md](disc-golf-kotlin/README.md).

## Tech

Kotlin, Jetpack Compose with Material 3, Glance for the widgets, and Gson over
SharedPreferences for storage. The stats engine is plain Kotlin covered by JVM unit tests,
and the screens are checked with Compose preview screenshot tests.

## Third-party assets

The bundled fonts (Anton, Barlow Condensed, Barlow Semi Condensed and Manrope) are under the
SIL Open Font License, and the Material Symbols icons are under the Apache License 2.0. Their
licence texts are in [disc-golf-kotlin/licenses](disc-golf-kotlin/licenses).
