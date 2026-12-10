# Disc Golf Ljubljana — Android app (Kotlin + Jetpack Compose)

A scoring and stats app for a friend group playing the par-58 Disc Golf Ljubljana course:
one-tap-per-hole scoring, an HLTV-style DGR rating, seasons and a fair table, rivalries and
belts, the beer ledger, funny match awards, achievements and Season Wrapped. Everything is
stored on the phone; the app has no internet permission.

## Project layout

```
disc-golf-kotlin/
├── app/src/main/java/com/discgolf/ljubljana/
│   ├── MainActivity.kt          # entry point: theme, back handling, screen switch
│   ├── App.kt                   # process start: language, reminder schedule
│   ├── data/                    # models, storage, and every rule that isn't UI
│   │   ├── Models.kt            # persisted classes (constant defaults, @Keep), RatingCalculator
│   │   ├── GameRepository.kt    # SharedPreferences + Gson store; quarantines unreadable data
│   │   ├── Persist.kt           # post-parse null-safety for stored and imported data
│   │   ├── Merge.kt             # round identity and a commutative/idempotent merge of two data sets
│   │   ├── Stats.kt             # isCounted — the one rule for which rounds count
│   │   ├── Achievements.kt      # achievement catalog + match awards (scoped per round kind)
│   │   ├── Strings.kt           # EN / SI strings
│   │   └── stats/               # the pure stats engine (JVM-tested, no Android)
│   │       ├── StatsEngine.kt   # leaderboard, player/course stats, rivalries, belts, beers…
│   │       ├── Seasons.kt       # calendar seasons, fair season table, Hall of Champions
│   │       ├── Consequences.kt  # "what changed" after a round, since-last-seen feed
│   │       └── FunExtras.kt     # hole intel & kings, banter lines, ace pot, monthly challenge
│   ├── viewmodel/
│   │   ├── GameViewModel.kt     # app state and the live round; delegates stats to StatsEngine
│   │   └── Navigation.kt        # back stack and per-tab stack rules (pure, tested)
│   ├── ui/
│   │   ├── theme/               # colours (Daylight / Neon pitch / Sun), fonts, shapes, spacing
│   │   ├── components/          # shared composables (ds/ = the redesign's component library)
│   │   ├── charts/              # Canvas charts
│   │   └── screens/<feature>/   # home, setup, round, summary, history, player, course, …
│   └── util/                    # share-image helpers
├── app/src/test/                # JVM tests (merge laws, stats golden tests, engines, nav, …)
├── app/src/main/res/font/       # bundled fonts (OFL; licences in /licenses)
├── gradle/libs.versions.toml    # dependency versions
└── RELEASE.md                   # signing, versioning and the data-format rollout rule
```

## Build

The Gradle wrapper is committed (Gradle 9.4.1, AGP 9.2.1, compileSdk 37, targetSdk 36,
minSdk 26). Point `JAVA_HOME` at Android Studio's bundled JDK:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/`. For signed releases and how to hand them to
friends, see [RELEASE.md](RELEASE.md). Opening the folder in Android Studio works too.

## Your data

Everything (rounds, players, courses, settings) is saved on the phone and the app works
fully offline. To move it to another phone, use Settings → Backup & restore: export a file
on the old phone and import it on the new one. A rolling automatic backup is also kept in
the app's own storage folder.

## Design

The redesign follows the hybrid style signed off on the Claude Design canvas: Daylight field
card by day, Neon pitch by night, a black Sun theme for glare, broadcast tables for stats,
straight stickers for awards, and Wrapped posters for recaps. Tokens live in `ui/theme/`.
