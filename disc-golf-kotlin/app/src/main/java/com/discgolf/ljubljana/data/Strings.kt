package com.discgolf.ljubljana.data

import kotlin.math.abs

enum class Lang { EN, SI }

object S {
    var lang: Lang = Lang.EN

    // ── Home ─────────────────────────────────────────────────────────────
    val discGolf get() = tr("Disc Golf", "Disc Golf")
    val courses get() = tr("courses", "igrišč")
    val players get() = tr("players", "igralcev")
    val newGame get() = tr("New Game", "Nova igra")
    val gameHistory get() = tr("Game History", "Zgodovina iger")
    val settings get() = tr("Settings", "Nastavitve")

    // ── Settings ─────────────────────────────────────────────────────────
    val manageCourses get() = tr("Manage Courses", "Upravljaj igrišča")
    val managePlayers get() = tr("Manage Players", "Upravljaj igralce")
    val trash get() = tr("Trash", "Koš")
    val trashEmpty get() = tr("Empty", "Prazen")
    val items get() = tr("items", "elementov")
    val language get() = tr("Language", "Jezik")
    val english get() = tr("English", "Angleščina")
    val slovenian get() = tr("Slovenian", "Slovenščina")
    val theme get() = tr("Theme", "Tema")
    val themeDesc get() = tr("Choose light, dark, or a high-contrast look for bright sunlight", "Izberi svetlo, temno ali visok kontrast za močno sonce")
    val themeSystem get() = tr("System", "Sistem")
    val themeLight get() = tr("Light", "Svetla")
    val themeDark get() = tr("Dark", "Temna")
    val themeSun get() = tr("Sun", "Sonce")
    val themeTrail get() = tr("Trail", "Gozd")
    val themeDynamic get() = tr("Dynamic", "Dinamična")

    // ── Home dashboard & primary player ──────────────────────────────────
    val dashSeason get() = tr("This Season", "Ta sezona")
    val dashLeader get() = tr("Leader", "Vodilni")
    val dashWinStreak get() = tr("Win streak", "Niz zmag")
    val dashWeeksActive get() = tr("Weeks active", "Aktivni tedni")
    val dashNextMilestone get() = tr("Next milestone", "Naslednji mejnik")
    val dashPickPlayer get() = tr("Pick your player", "Izberi svojega igralca")
    val primaryPlayer get() = tr("Your player", "Tvoj igralec")
    val primaryPlayerDesc get() = tr("Show your form, streaks and goals on Home", "Prikaži formo, nize in cilje na domačem zaslonu")
    val noneLabel get() = tr("None", "Nihče")

    // ── Season goal ──────────────────────────────────────────────────────
    val seasonGoal get() = tr("Season goal", "Cilj sezone")
    val seasonGoalDesc get() = tr("Rounds to play this season", "Krogov v tej sezoni")
    val setGoal get() = tr("Set a goal", "Postavi cilj")
    val editGoal get() = tr("Edit goal", "Uredi cilj")
    val clearGoal get() = tr("Clear", "Počisti")
    val goalRoundsTarget get() = tr("Rounds this season", "Krogov v sezoni")
    val goalReached get() = tr("Goal reached! 🎉", "Cilj dosežen! 🎉")
    /** "3 of 10 rounds" / "3 od 10 krogov": the noun follows the target, genitive after "od". */
    fun goalProgress(current: Int, target: Int) =
        "$current ${tr("of", "od")} $target ${plural(target, "round", "rounds", "kroga", "krogov", "krogov", "krogov")}"

    // ── Reminders ────────────────────────────────────────────────────────
    val reminders get() = tr("Reminders", "Opomniki")
    val remindersDesc get() = tr("Nudge me about 'on this day' and long breaks", "Opomni me na 'na današnji dan' in daljše premore")
    val reminderOnThisDayTitle get() = tr("On this day 🥏", "Na današnji dan 🥏")
    fun reminderOnThisDayText(course: String) = tr(
        "You played $course on this day. Fancy another round?",
        "Na današnji dan si igral $course. Pa še en krog?"
    )
    val reminderInactiveTitle get() = tr("Miss the discs? 🥏", "Pogrešaš diske? 🥏")
    val reminderInactiveText get() = tr(
        "It's been a while since your last round. Round up the crew!",
        "Že nekaj časa ni bilo kroga. Zberi ekipo!"
    )
    val strobeMode get() = tr("Strobe Mode", "Stroboskopski način")
    val strobeModeDesc get() = tr("Prank mode — flashing background", "Način za šalo — utripajoče ozadje")
    val handicaps get() = tr("Handicaps", "Hendikepi")
    val handicapsDesc get() = tr(
        "Net scoring — subtracts each player's personal handicap so mixed-skill rounds stay competitive",
        "Neto rezultat — odšteje osebni hendikep vsakega igralca, da ostanejo krogi z različno močnimi igralci izenačeni"
    )
    val netResults get() = tr("Net Results", "Neto rezultati")
    val net get() = tr("Net", "Neto")
    val handicapShort get() = tr("HCP", "HCP")
    val provisional get() = tr("provisional", "začasno")

    // ── Backup & Restore ─────────────────────────────────────────────────
    val backupRestore get() = tr("Backup & Restore", "Varnostna kopija")
    val backupDesc get() = tr("Save all data to a file, or restore from one", "Shrani vse podatke v datoteko ali jih obnovi")
    val exportData get() = tr("Export", "Izvozi")
    val importData get() = tr("Import", "Uvozi")
    val shareData get() = tr("Share", "Deli")
    val exportDone get() = tr("Backup saved", "Varnostna kopija shranjena")
    val importDone get() = tr("Data restored", "Podatki obnovljeni")
    val importFailed get() = tr("Not a valid backup", "Neveljavna varnostna kopija")
    val importConfirmTitle get() = tr("Import backup?", "Uvozi kopijo?")
    val importConfirmBody get() = tr(
        "This will replace all current data — courses, players, games, and trash — with the contents of the backup file.",
        "To bo nadomestilo vse trenutne podatke — igrišča, igralce, igre in koš — z vsebino varnostne kopije."
    )
    val cancel get() = tr("Cancel", "Prekliči")

    // ── Group Sync ───────────────────────────────────────────────────────
    val groupSync get() = tr("Group Sync", "Skupinska sinhronizacija")
    val groupSyncDesc get() = tr(
        "Share games, players and courses with your group across phones",
        "Deli igre, igralce in igrišča s skupino med telefoni"
    )
    val syncNowAction get() = tr("Sync now", "Sinhroniziraj")
    val syncConnect get() = tr("Connect", "Poveži")
    val syncDisconnect get() = tr("Disconnect", "Prekini")
    val syncPasteHint get() = tr("Paste group code", "Prilepi skupinsko kodo")
    val syncManualSetup get() = tr("Set up manually", "Ročna nastavitev")
    val syncServerUrl get() = tr("Server URL", "Naslov strežnika")
    val syncGroupId get() = tr("Group", "Skupina")
    val syncToken get() = tr("Token", "Žeton")
    val syncConnected get() = tr("Connected", "Povezano")
    val syncNotConnected get() = tr("Not connected", "Ni povezave")
    val syncCopyCode get() = tr("Copy group code", "Kopiraj kodo skupine")
    val syncCodeCopied get() = tr("Group code copied", "Koda skupine kopirana")
    val syncOk get() = tr("Synced", "Sinhronizirano")
    val syncFailedMsg get() = tr("Sync failed — check connection", "Sinhronizacija ni uspela — preveri povezavo")
    val syncBusy get() = tr("Already syncing…", "Sinhronizacija že poteka …")
    val syncOutdated get() = tr(
        "Your group uses a newer app version — update the app to sync",
        "Skupina uporablja novejšo različico aplikacije — posodobi aplikacijo za sinhronizacijo"
    )
    val syncConnectFailed get() = tr(
        "Couldn't reach the group server — is Tailscale on?",
        "Strežnika skupine ni mogoče doseči — je Tailscale vklopljen?"
    )
    val syncBadCode get() = tr("Invalid group code", "Neveljavna koda skupine")
    val syncInsecureUrl get() = tr(
        "That server address isn't safe for the group token — use https or a Tailscale address",
        "Ta naslov strežnika ni varen za žeton skupine — uporabi https ali naslov Tailscale"
    )
    val syncNever get() = tr("never synced yet", "še ni sinhronizirano")
    val syncJustNow get() = tr("just now", "pravkar")
    fun syncMinutesAgo(n: Int) = minutesAgo(n.toLong())
    fun syncHoursAgo(n: Int) = hoursAgo(n.toLong())
    fun syncDaysAgo(n: Int) = daysAgo(n.toLong())
    fun syncLastLine(rel: String) = tr("last synced $rel", "nazadnje sinhronizirano $rel")
    val clearHistoryConfirm get() = tr(
        "Delete all saved games on this device? They move to Trash and can be restored.",
        "Izbrišem vse shranjene igre na tej napravi? Premaknejo se v koš in jih je mogoče obnoviti."
    )
    val clearHistoryConfirmSynced get() = tr(
        "Delete all saved games? With Group Sync on, this also removes them for everyone in your group.",
        "Izbrišem vse shranjene igre? Z vključeno sinhronizacijo se odstranijo tudi vsem v skupini."
    )

    // ── Game Mode ──────────────────────────────────────────────────────
    val gameMode get() = tr("Game Mode", "Način igre")
    val normalGame get() = tr("Normal Game", "Normalna igra")
    val normalGameDesc get() = tr("Standard rules, counts toward stats", "Standardna pravila, šteje v statistiko")
    val challengerGame get() = tr("Challenger Game", "Izzivalska igra")
    val challengerGameDesc get() = tr("Random special rules, excluded from stats", "Naključna posebna pravila, izključeno iz statistike")
    val rollingChallenge get() = tr("Rolling challenge…", "Žrebanje izziva…")
    val yourChallenge get() = tr("Your Challenge", "Vaš izziv")
    val luckyNormal get() = tr("Lucky! Normal round this time", "Srečni! Tokrat normalen krog")
    val continueText get() = tr("Continue", "Naprej")
    val reroll get() = tr("Reroll", "Ponovno žrebanje")
    val challengerLabel get() = tr("Challenger", "Izziv")
    val excludedFromStats get() = tr("Excluded from stats", "Izključeno iz statistike")
    val fullRound get() = tr("Full Round", "Cel krog")
    val firstHalf get() = tr("First Half", "Prva polovica")
    val secondHalf get() = tr("Second Half", "Druga polovica")
    fun holesRange(from: Int, to: Int) = tr("Holes $from–$to", "Luknje $from–$to")

    fun challengerName(id: String) = when (id) {
        "normal" -> tr("Normal Round", "Normalen krog")
        "putters_only" -> tr("Putters Only", "Samo putterji")
        "off_hand" -> tr("Off-Hand Throws", "Met z nedominantno roko")
        "best_disc" -> tr("Best Disc (Pairs)", "Najboljši disk (pari)")
        "worst_disc" -> tr("Worst Disc (Pairs)", "Najslabši disk (pari)")
        "alternating" -> tr("Alternating Shots", "Izmenjujoči meti")
        "one_disc" -> tr("One Disc Only", "Samo en disk")
        "doubles_or_nothing" -> tr("Doubles or Nothing", "Dvojno ali nič")
        "joker_holes" -> tr("Joker Holes", "Joker luknje")
        "reverse_nine" -> tr("Back Nine First", "Najprej zadnjih 9")
        "upside_down" -> tr("The Upside Downer", "Obrnjeni disk")
        "hype_man" -> tr("The Hype Man", "Navijač")
        "blind_lead" -> tr("The Blind Lead", "Slepi vodja")
        "baseball_start" -> tr("The Baseball Start", "Bejzbol začetek")
        "flamingo" -> tr("The Flamingo", "Flamingo")
        "three_sixty" -> tr("The 360 Drive", "360 met")
        else -> id
    }

    fun challengerDesc(id: String) = when (id) {
        "normal" -> tr("No special rules — just play!", "Brez posebnih pravil — samo igraj!")
        "putters_only" -> tr("Every throw must be with a putter. No drivers, no midranges!", "Vsak met mora biti s putterjem. Brez driverjev, brez midrangeov!")
        "off_hand" -> tr("Throw with your non-dominant hand for the entire round.", "Met z nedominantno roko cel krog.")
        "best_disc" -> tr("Play in pairs. Both throw each shot, then play from the best lie.", "Igrajte v parih. Oba vržeta, nato igrata od najboljšega položaja.")
        "worst_disc" -> tr("Play in pairs. Both throw each shot, then play from the WORST lie. Chaos!", "Igrajte v parih. Oba vržeta, nato igrata od NAJSLABŠEGA položaja. Kaos!")
        "alternating" -> tr("Play in pairs. Alternate who throws: Player A tees off, Player B throws second, etc.", "Igrajte v parih. Izmenjujta, kdo meče: Igralec A odmeče, Igralec B vrže drugega, itd.")
        "one_disc" -> tr("Pick ONE disc before the round. That's all you get for 18 holes!", "Izberi EN disk pred krogom. To je vse, kar dobiš za 18 lukenj!")
        "doubles_or_nothing" -> tr("Birdies count as -2, bogeys as +2. Pars stay at 0. High risk, high reward!", "Birdieji štejejo kot -2, bogeyji kot +2. Pari ostanejo 0. Visoko tveganje, visoka nagrada!")
        "joker_holes" -> tr("3 random holes are JOKER holes — scores on those count DOUBLE!", "3 naključne luknje so JOKER luknje — rezultati na teh štejejo DVOJNO!")
        "reverse_nine" -> tr("Play holes 10–18 first, then 1–9. The course in reverse!", "Igraj luknje 10–18 najprej, nato 1–9. Igrišče v obratnem vrstnem redu!")
        "upside_down" -> tr("Every throw must be made with the disc held upside down. Grip it, flip it, rip it!", "Vsak met mora biti z diskom obrnjenim navzdol. Drži, obrni, vrzi!")
        "hype_man" -> tr("The group must loudly narrate and hype up each player's throw in real time to distract them. Go wild!", "Skupina mora glasno komentirati in navijati ob vsakem metu, da zmoti igralca. Dajte vse od sebe!")
        "blind_lead" -> tr("The player with the lowest score from the previous hole must throw their next tee shot blindfolded (eyes closed)!", "Igralec z najnižjim rezultatom prejšnje luknje mora naslednji začetni met vreči z zaprtimi očmi!")
        "baseball_start" -> tr("The first throw on every hole must be a baseball-style overhand throw. After that, play normal.", "Prvi met na vsaki luknji mora biti bejzbol met čez ramo. Potem igraš normalno.")
        "flamingo" -> tr("Every throw must be made while standing on one leg — flamingo style! Foot touches ground = +1 penalty.", "Vsak met mora biti izveden stoje na eni nogi — flamingo stil! Dotik tal z nogo = +1 kazen.")
        "three_sixty" -> tr("Every drive (first throw on each hole) must include a full 360° spin before releasing the disc.", "Vsak drive (prvi met na luknji) mora vključevati poln obrat za 360° pred izpustitvijo diska.")
        else -> ""
    }

    fun challengerEmoji(id: String) = when (id) {
        "normal" -> "🎯"; "putters_only" -> "🥏"; "off_hand" -> "🤚"; "best_disc" -> "🤝"
        "worst_disc" -> "😈"; "alternating" -> "🔄"; "one_disc" -> "☝️"
        "doubles_or_nothing" -> "🎲"; "joker_holes" -> "🃏"; "reverse_nine" -> "🔀"
        "upside_down" -> "🙃"; "hype_man" -> "📣"; "blind_lead" -> "🫣"
        "baseball_start" -> "⚾"; "flamingo" -> "🦩"; "three_sixty" -> "💫"; else -> "❓"
    }

    // ── Courses ──────────────────────────────────────────────────────────
    val coursesTitle get() = tr("Courses", "Igrišča")
    val createNewCourse get() = tr("Create New Course", "Ustvari novo igrišče")
    val newCourse get() = tr("New Course", "Novo igrišče")
    val courseName get() = tr("Course Name", "Ime igrišča")
    val courseNameHint get() = tr("e.g. Disc Golf Ljubljana", "npr. Disc Golf Ljubljana")
    val numberOfHoles get() = tr("Number of Holes", "Število lukenj")
    val currentlyHoles get() = tr("Currently", "Trenutno")
    val holes get() = tr("holes", "lukenj")
    val par get() = tr("Par", "Par")
    val hole get() = tr("Hole", "Luknja")
    val holesUpper get() = tr("HOLES", "LUKNJE")
    val save get() = tr("Save", "Shrani")
    val saveCourse get() = tr("Save Course", "Shrani igrišče")
    val distance get() = tr("Distance", "Razdalja")
    val distanceM get() = tr("Distance (m)", "Razdalja (m)")
    val difficulty get() = tr("Difficulty", "Težavnost")
    val noCourses get() = tr("No courses yet", "Še ni igrišč")
    val goToSettings get() = tr("Go to Settings", "Pojdi v nastavitve")
    val games get() = tr("games", "iger")

    // ── Players ──────────────────────────────────────────────────────────
    val playersTitle get() = tr("Players", "Igralci")
    val newPlayerName get() = tr("New player name", "Ime novega igralca")
    val playerName get() = tr("Player name", "Ime igralca")
    val noPlayersYet get() = tr("No players added yet", "Še ni dodanih igralcev")
    val addAtLeast2 get() = tr("Add at least 2 players", "Dodaj vsaj 2 igralca")
    val quickAdd get() = tr("Quick add", "Hitro dodaj")

    // ── Trash ────────────────────────────────────────────────────────────
    val trashIsEmpty get() = tr("Trash is empty", "Koš je prazen")
    val trashDescription get() = tr(
        "Deleted players, games, and courses\nwill appear here",
        "Izbrisani igralci, igre in igrišča\nse bodo prikazali tukaj"
    )
    val itemsInTrash get() = tr("items in trash", "elementov v košu")
    val restore get() = tr("Restore", "Obnovi")
    val delete get() = tr("Delete", "Izbriši")
    val permanentlyDeleteAll get() = tr("Permanently Delete All", "Trajno izbriši vse")
    val player get() = tr("Player", "Igralec")
    val game get() = tr("Game", "Igra")
    val course get() = tr("Course", "Igrišče")
    val justNow get() = tr("Just now", "Pravkar")
    fun mAgo(m: Long) = minutesAgo(m)
    fun hAgo(h: Long) = hoursAgo(h)
    fun dAgo(d: Long) = daysAgo(d)
    fun moAgo(mo: Long) = monthsAgo(mo)

    // ── Select Course ────────────────────────────────────────────────────
    val chooseCourse get() = tr("Choose a course", "Izberi igrišče")

    // ── Setup ────────────────────────────────────────────────────────────
    val randomizeOrder get() = tr("Randomize Starting Order", "Naključni vrstni red")
    val makePairs get() = tr("Draw Pairs & Order", "Žrebaj pare in vrstni red")
    val pairsHint get() = tr("Players are randomly drawn into pairs", "Igralci so naključno razvrščeni v pare")

    // ── Order ────────────────────────────────────────────────────────────
    val startingOrder get() = tr("Starting Order", "Začetni vrstni red")
    val tee get() = tr("Tee", "Tee")
    val startGame get() = tr("Start Game", "Začni igro")

    // ── Play ─────────────────────────────────────────────────────────────
    fun holeOf(h: Int, total: Int) = tr("Hole $h of $total", "Luknja $h od $total")
    val total get() = tr("Total", "Skupno")
    val last get() = tr("Last", "Zadnja")

    // ── Summary ──────────────────────────────────────────────────────────
    val results get() = tr("Results", "Rezultati")
    val throws get() = tr("throws", "metov")
    val history get() = tr("History", "Zgodovina")
    val scorecard get() = tr("Scorecard", "Rezultatna kartica")

    // ── History ──────────────────────────────────────────────────────────
    val historyStats get() = tr("History & Stats", "Zgodovina in statistika")
    val playerStatistics get() = tr("Player Statistics", "Statistika igralcev")
    val pastGames get() = tr("Past Games", "Pretekle igre")
    val noGamesYet get() = tr("No games played yet", "Še ni odigranih iger")
    val clearAllHistory get() = tr("Clear All History", "Izbriši vso zgodovino")
    val avg get() = tr("Avg", "Povp.")
    val best get() = tr("Best", "Najboljši")
    val bestDgr get() = tr("Best DGR", "Najboljši DGR")

    // ── Player Detail ────────────────────────────────────────────────────
    val playerDetail get() = tr("Player Stats", "Statistika igralca")
    val overview get() = tr("Overview", "Pregled")
    val rounds get() = tr("Rounds", "Krogi")
    val roundsPlayed get() = tr("Rounds played", "Odigranih krogov")
    val avgDgr get() = tr("Avg DGR", "Povp. DGR")
    val worstDgr get() = tr("Worst DGR", "Najslabši DGR")
    val avgScore get() = tr("Avg Score", "Povp. rezultat")
    val avgVsPar get() = tr("Avg vs Par", "Povp. proti par")
    val worstRound get() = tr("Worst Round", "Najslabši krog")
    val dgrTrend get() = tr("DGR Trend", "Trend DGR")
    val swipeHint get() = tr("swipe", "podrsaj")
    val scoreBreakdown get() = tr("Score Breakdown", "Razčlenitev rezultatov")
    val roundHistory get() = tr("Round History", "Zgodovina krogov")
    val holePerformance get() = tr("Hole Performance", "Uspešnost po luknjah")
    val bestHole get() = tr("Best hole", "Najboljša luknja")
    val toughestHole get() = tr("Toughest hole", "Najtežja luknja")
    val noStatsYet get() = tr("Play a normal round to see stats", "Odigraj normalen krog za statistiko")
    val normalGamesOnly get() = tr("Normal games only", "Samo normalne igre")
    val tapForDetails get() = tr("Tap a player for details", "Pritisni igralca za podrobnosti")
    val rivalries get() = tr("Rivalries", "Rivalstva")
    val nemesis get() = tr("Nemesis", "Glavni tekmec")
    val favouriteVictim get() = tr("Favourite victim", "Najljubša žrtev")
    val recentMeetings get() = tr("Recent meetings", "Zadnji obračuni")
    val streakLabel get() = tr("Streak", "Niz")
    fun vsName(b: String) = tr("vs $b", "proti $b")
    val showAll get() = tr("Show all", "Pokaži vse")
    val showLess get() = tr("Show less", "Pokaži manj")
    val newAchievements get() = tr("New Achievements!", "Novi dosežki!")
    val shareImage get() = tr("Share Image", "Deli sliko")
    val matchAwards get() = tr("Match Awards", "Nagrade tekme")
    val matchAwardsDesc get() = tr("Cards handed out for this round", "Kartice za ta krog")
    val leaderboard get() = tr("Leaderboard", "Lestvica")
    val thisYear get() = tr("This Year", "Letos")
    val last90 get() = tr("90 Days", "90 dni")
    val allTime get() = tr("All Time", "Vse")
    val points get() = tr("Points", "Točke")
    val wins get() = tr("Wins", "Zmage")

    // ── Course / Hole Stats ──────────────────────────────────────────────
    val courseStats get() = tr("Course Stats", "Statistika igrišča")
    val recLowestRound get() = tr("Lowest round", "Najnižji krog")
    val recBestDgr get() = tr("Best DGR round", "Najboljši DGR krog")
    val recMostBirdies get() = tr("Most birdies", "Največ birdiejev")
    val recLongestStreak get() = tr("Longest par streak", "Najdaljši niz parov")
    val recFirstAce get() = tr("First ace", "Prvi as")
    val recBiggestWin get() = tr("Biggest win", "Največja zmaga")
    val holeStats get() = tr("Hole Stats", "Statistika lukenj")
    val avgToPar get() = tr("Avg to par", "Povp. proti par")
    val birdieRate get() = tr("Birdie %", "Birdie %")
    val parRate get() = tr("Par %", "Par %")
    val bogeyRate get() = tr("Bogey+ %", "Bogey+ %")
    val bestScoreLabel get() = tr("Best", "Najboljši")
    val ratedDifficulty get() = tr("Rated", "Ocenjena")
    val actualDifficulty get() = tr("Plays to", "Dejansko")
    val acesLabel get() = tr("Aces", "Asi")
    fun overParRounds(n: Int) =
        "${tr("from", "iz")} $n ${plural(n, "round", "rounds", "kroga", "krogov", "krogov", "krogov")}"

    // ── Score names ──────────────────────────────────────────────────────
    val albatross get() = tr("Albatross!", "Albatros!")
    val eagle get() = tr("Eagle!", "Eagle!")
    val birdie get() = tr("Birdie", "Birdie")
    val parName get() = tr("Par", "Par")
    val bogey get() = tr("Bogey", "Bogey")
    val dblBogey get() = tr("Dbl Bogey", "Dbl Bogey")

    // ── Rating ───────────────────────────────────────────────────────────
    val efficiency get() = tr("Efficiency", "Učinkovitost")
    val clutch get() = tr("Clutch", "Clutch")
    val effDesc get() = tr("60% · Weighted by difficulty", "60\u00A0% · Uteženo po težavnosti")
    val clutchDesc get() = tr("30% · Hard holes (★★★★+)", "30\u00A0% · Težke luknje (★★★★+)")
    val consDesc get() = tr("10% · Low variance bonus", "10\u00A0% · Bonus za doslednost")
    val ratingExplain get() = tr("1.00 = average round · Higher = better", "1,00 = povprečen krog · Višje = boljše")
    val form get() = tr("Form", "Forma")

    // ── Reliability & QoL (Wave 2) ─────────────────────────────────────────
    val resumeRound get() = tr("Resume round?", "Nadaljuj krog?")
    val resumeAction get() = tr("Resume", "Nadaljuj")
    val discardAction get() = tr("Discard", "Zavrzi")
    fun resumeAt(hole: Int, total: Int) = tr("Hole $hole of $total in progress", "Luknja $hole od $total v teku")
    val selectScore get() = tr("Select score", "Izberi rezultat")
    val standings get() = tr("Standings", "Razvrstitev")
    val editScores get() = tr("Edit scores", "Uredi rezultate")
    val doneEditing get() = tr("Done", "Končano")
    val tapToEdit get() = tr("Tap a score to edit it", "Pritisni rezultat za urejanje")

    // ── Coaching & deeper analytics (Wave 2) ───────────────────────────────
    val scoutingReport get() = tr("Scouting Report", "Poročilo o igralcu")
    val consistencyTitle get() = tr("Consistency", "Doslednost")
    val volatileTag get() = tr("Volatile", "Nestanoviten")
    val steadyTag get() = tr("Steady", "Stanoviten")
    val front9 get() = tr("Front 9", "Prvih 9")
    val back9 get() = tr("Back 9", "Zadnjih 9")
    val typicalRange get() = tr("Typical range", "Običajen razpon")
    val holeHeatmap get() = tr("Hole Heatmap", "Toplotni zemljevid")
    val scoringLeaks get() = tr("Where you score", "Kje dosegaš")
    val dreamRoundDesc get() = tr("Your best on every hole, stitched together", "Tvoj najboljši na vsaki luknji, sešteto")
    val gapToDream get() = tr("Gap to ceiling", "Razlika do stropa")
    val strategyCard get() = tr("Hole Targets", "Cilji po luknjah")
    val targetLabel get() = tr("Target", "Cilj")
    val whatIfLabel get() = tr("Cost you the round", "Stalo te kroga")
    fun parGroupLabel(par: Int) = tr("Par $par", "Par $par")

    fun coachOverall(dgr: Float): String {
        val w = when {
            dgr >= 1.08f -> tr("comfortably above", "udobno nad")
            dgr >= 1.0f  -> tr("around", "okoli")
            dgr >= 0.95f -> tr("just below", "tik pod")
            else -> tr("below", "pod")
        }
        val r = Fmt.dgr(dgr)
        return tr("Rated $r — $w the group average.", "Ocena $r — $w skupinskega povprečja.")
    }
    fun coachBestHole(n: Int, vsPar: Float): String {
        val v = Fmt.signed(vsPar, 1)
        return tr("Hole $n is your playground ($v vs par).", "Luknja $n je tvoje igrišče ($v proti par).")
    }
    fun coachWorstHole(n: Int, vsPar: Float): String {
        val v = Fmt.signed(vsPar, 1)
        return tr("Hole $n is your kryptonite — about $v a round.", "Luknja $n je tvoj kriptonit — okoli $v na krog.")
    }
    fun coachParWeak(par: Int, vsPar: Float): String {
        val v = Fmt.signed(vsPar, 1)
        return tr("You bleed most on the par-$par holes ($v avg).", "Največ izgubiš na par-$par luknjah ($v povp.).")
    }
    fun coachFade(frontAvg: Float, backAvg: Float): String {
        val b = Fmt.signed(backAvg, 1); val f = Fmt.signed(frontAvg, 1)
        return tr("You fade late — back 9 $b vs front 9 $f.", "Pešaš proti koncu — zadnjih 9 $b proti prvih 9 $f.")
    }
    fun coachCharge(frontAvg: Float, backAvg: Float): String {
        val b = Fmt.signed(backAvg, 1); val f = Fmt.signed(frontAvg, 1)
        return tr("Strong finisher — back 9 $b vs front 9 $f.", "Močan zaključek — zadnjih 9 $b proti prvih 9 $f.")
    }
    fun coachFormUp() = tr("Trending up — recent rounds beat your average.", "V vzponu — zadnji krogi nad povprečjem.")
    fun coachFormDown() = tr("In a slump — recent rounds below your average.", "V krizi — zadnji krogi pod povprečjem.")
    fun coachVolatile() = tr("Streaky — big swings between rounds.", "Nihajoč — velika nihanja med krogi.")
    fun coachSteady() = tr("Mr. Reliable — very consistent round to round.", "Gospod Zanesljivi — zelo dosleden.")

    // ── Social & rivalry (Wave 2) ──────────────────────────────────────────
    val predictionsTitle get() = tr("Podium Predictions", "Napovedi")
    val predictionsHint get() = tr("Optional — call the winner & the chump", "Izbirno — napovej zmagovalca in zadnjega")
    val predictWinner get() = tr("Wins", "Zmaga")
    val predictLoser get() = tr("Last", "Zadnji")
    val oracleTitle get() = tr("The Oracle", "Prerok")
    val titleBelts get() = tr("Title Belts", "Prvaški pasovi")
    val voteMvp get() = tr("Vote MVP", "Glasuj MVP")
    val seasonMvp get() = tr("Season MVP", "MVP sezone")
    val votesLabel get() = tr("votes", "glasov")
    val onThisDay get() = tr("On this day", "Na ta dan")
    val tapToVote get() = tr("Tap a player to cast an MVP vote", "Pritisni igralca za glas MVP")
    fun defensesText(n: Int) = tr("$n straight", "$n zapored")
    /** "Bert owes Aleks 8 beers" / "Bert dolguje Aleks 8 piv": the count says its unit in words. */
    fun owesBeers(d: String, c: String, n: Int) = tr("$d owes $c ", "$d dolguje $c ") + beers(n)

    // ── Celebration & recap (Wave 2) ───────────────────────────────────────
    val seasonRecap get() = tr("Season Recap", "Pregled sezone")
    val shareSeasonCard get() = tr("Share season card", "Deli sezonsko kartico")
    val aceBanner get() = tr("AN ACE!", "AS!")
    val pbBanner get() = tr("Personal best!", "Osebni rekord!")
    fun pbBannerFor(names: String) = tr("Personal best: $names", "Osebni rekord: $names")

    // ── Safety confirmations (v1.2) ──────────────────────────────────────
    val deleteForever get() = tr("Delete forever", "Izbriši za vedno")
    val confirmDeleteForeverTitle get() = tr("Delete forever?", "Izbrišem za vedno?")
    fun confirmDeleteForeverBody(label: String) = tr(
        "“$label” will be gone for good. This can't be undone.",
        "„$label“ bo trajno izbrisan. Tega ni mogoče razveljaviti."
    )
    val confirmEmptyTrashTitle get() = tr("Empty the trash?", "Izpraznim koš?")
    fun confirmEmptyTrashBody(n: Int) = tr(
        "Items deleted for good: $n. This can't be undone.",
        "Trajno izbrisanih elementov: $n. Tega ni mogoče razveljaviti."
    )
    val strobeWarningTitle get() = tr("Flashing lights", "Utripajoča svetloba")
    val strobeWarningBody get() = tr(
        "Strobe mode flashes the whole screen. Don't turn it on around anyone who is sensitive to flashing lights (photosensitive epilepsy).",
        "Stroboskopski način utripa po celem zaslonu. Ne vklapljaj ga v bližini ljudi, ki so občutljivi na utripajočo svetlobo (fotosenzitivna epilepsija)."
    )
    val turnOn get() = tr("Turn on", "Vklopi")
    val dataProblemTitle get() = tr("Some saved data couldn't be read", "Nekaterih shranjenih podatkov ni bilo mogoče prebrati")
    val dataProblemBody get() = tr(
        "A copy was kept safe. Group sync and automatic backups are paused so nothing gets overwritten. Send the copy to whoever set up your group, then resume.",
        "Kopija je varno shranjena. Skupinska sinhronizacija in samodejne kopije so ustavljene, da se nič ne prepiše. Kopijo pošlji tistemu, ki je nastavil skupino, nato nadaljuj."
    )
    val shareCopy get() = tr("Share the copy", "Deli kopijo")
    val resumeSync get() = tr("Resume sync", "Nadaljuj sinhronizacijo")
    fun appVersionLine(v: String) = tr("Version $v", "Različica $v")
    val tapToContinue get() = tr("Tap to continue →", "Pritisni za naprej →")
    val wrapMostActive get() = tr("Most active", "Najbolj aktiven")
    val wrapChampion get() = tr("Top of the table", "Vrh lestvice")
    val wrapMvp get() = tr("Crowd favourite", "Ljubljenec množic")
    val wrapOutro get() = tr("See you next round!", "Se vidimo naslednjič!")
    val wrapIntro get() = tr("Your Season", "Tvoja sezona")
    fun wrapThrows(n: Int) = tr(
        "$n ${enForm(n, "throw", "throws")} flung in total",
        "skupno $n ${slForm(n, "vržen met", "vržena meta", "vrženi meti", "vrženih metov")}"
    )
    /** "across 3 rounds": Slovene uses the locative, which only differs for the singular. */
    fun wrapRoundsSub(n: Int) = tr(
        "across $n ${enForm(n, "round", "rounds")}",
        "v $n ${slForm(n, "krogu", "krogih", "krogih", "krogih")}"
    )
    fun roundsValue(n: Int) = rounds(n)

    // ── Misc ─────────────────────────────────────────────────────────────
    val back get() = tr("Back", "Nazaj")
    val add get() = tr("Add", "Dodaj")

    // ── Icon-only controls (TalkBack labels) ─────────────────────────────
    val edit get() = tr("Edit", "Uredi")
    val remove get() = tr("Remove", "Odstrani")
    val oneLess get() = tr("One less", "Eno manj")
    val oneMore get() = tr("One more", "Eno več")
    val locked get() = tr("Locked", "Zaklenjeno")
    val winner get() = tr("Winner", "Zmagovalec")
    val attackHole get() = tr("Go for birdie", "Pojdi na birdie")
    val correct get() = tr("Correct", "Pravilno")
    val wrong get() = tr("Wrong", "Napačno")

    // ── Counts ───────────────────────────────────────────────────────────
    // A number is never glued to one fixed word: English has 1 / many, Slovene has four forms
    // (1 krog, 2 kroga, 3 krogi, 5 krogov). The bare nouns above (courses, players, holes...)
    // stay for labels; anything that sits next to a count goes through these.
    fun courses(n: Int) = count(n, "course", "courses", "igrišče", "igrišči", "igrišča", "igrišč")
    fun players(n: Int) = count(n, "player", "players", "igralec", "igralca", "igralci", "igralcev")
    fun items(n: Int) = count(n, "item", "items", "element", "elementa", "elementi", "elementov")
    fun itemsInTrash(n: Int) = "${items(n)} ${tr("in trash", "v košu")}"
    fun holes(n: Int) = count(n, "hole", "holes", "luknja", "luknji", "luknje", "lukenj")
    /** The word alone, for a count shown large above its unit. */
    fun holesNoun(n: Int) = plural(n, "hole", "holes", "luknja", "luknji", "luknje", "lukenj")
    fun games(n: Int) = count(n, "game", "games", "igra", "igri", "igre", "iger")
    fun rounds(n: Int) = count(n, "round", "rounds", "krog", "kroga", "krogi", "krogov")
    fun throws(n: Int) = count(n, "throw", "throws", "met", "meta", "meti", "metov")
    fun wins(n: Int) = count(n, "win", "wins", "zmaga", "zmagi", "zmage", "zmag")
    fun points(n: Int) = count(n, "point", "points", "točka", "točki", "točke", "točk")
    fun votes(n: Int) = count(n, "vote", "votes", "glas", "glasova", "glasovi", "glasov")
    fun beers(n: Int) = count(n, "beer", "beers", "pivo", "piva", "piva", "piv")
    fun playersCount(n: Int) = count(n, "player", "players", "igralec", "igralca", "igralci", "igralcev")

    // ── Hole screen ──────────────────────────────────────────────────────
    /** "Ljubljana · round": the header under which a round is played. */
    fun roundHeader(course: String) = tr("$course · round", "$course · krog")
    val exitRound get() = tr("Exit round", "Zapusti krog")
    val sunMode get() = tr("Sun mode", "Sončni način")
    fun parDistance(par: Int, meters: Int) = if (meters > 0) "Par $par · $meters m" else "Par $par"
    /** Difficulty 1–5 in a word: Easy, Easy, Medium, Hard, Brutal. */
    fun difficultyWord(d: Int) = when {
        d <= 2 -> tr("Easy", "Lahka")
        d == 3 -> tr("Medium", "Srednja")
        d == 4 -> tr("Hard", "Težka")
        else -> tr("Brutal", "Brutalna")
    }
    fun difficultySpoken(d: Int) = tr("Difficulty: ${difficultyWord(d)}, $d of 5", "Težavnost: ${difficultyWord(d).lowercase()}, $d od 5")
    val onTheTee get() = tr("On the tee", "Na vrsti")
    fun totalCaption(total: Int, relPar: String) = tr("Total $total · $relPar", "Skupaj $total · $relPar")
    fun saveHoleNext(hole: Int) = tr("Save hole $hole · next", "Shrani luknjo $hole · naprej")
    val finishRoundCta get() = tr("Finish round", "Zaključi krog")
    fun holeSaved(hole: Int) = tr("Hole $hole saved", "Luknja $hole shranjena")
    val undo get() = tr("Undo", "Razveljavi")
    val jokerHole get() = tr("Joker hole — counts double", "Joker luknja — šteje dvojno")
    val leader get() = tr("leader", "vodi")
    /** "Hole 3 of 9" by position, for rounds that don't start on the course's hole 1. */
    fun positionOf(position: Int, total: Int) = tr("$position of $total", "$position od $total")
    val stateOn get() = tr("On", "Vklopljeno")
    val stateOff get() = tr("Off", "Izklopljeno")
    /** Asked before a blow-up score is kept, so a slip of the thumb doesn't wreck a total. */
    fun unusualScoreTitle(score: Int) = tr("$score on one hole?", "$score na eni luknji?")
    fun unusualScoreBody(name: String, hole: Int, par: Int) = tr(
        "That's a lot for $name on hole $hole (par $par). Keep it?",
        "To je veliko za $name na luknji $hole (par $par). Obdržim?"
    )
    val keepScore get() = tr("Keep it", "Obdrži")
    val fixScoreAction get() = tr("Fix it", "Popravi")

    // Leave the round (the exit sheet)
    val leaveTitle get() = tr("Leave the round?", "Zapustiš krog?")
    fun leaveBody(hole: Int, total: Int) = tr(
        "Your progress is saved. Resume from Home any time — hole $hole of $total.",
        "Napredek je shranjen. Nadaljuješ lahko kadar koli z začetnega zaslona — luknja $hole od $total."
    )
    fun holesSaved(n: Int) = tr("${holes(n)} saved", "Shranjeno: ${holes(n)}")
    fun resumeAtHole(hole: Int) = tr("Resume at hole $hole", "Nadaljuj na luknji $hole")
    val keepPlaying get() = tr("Keep playing", "Igraj naprej")
    val leaveResumeLater get() = tr("Leave — resume later", "Zapusti — nadaljuj kasneje")
    val discardRoundAction get() = tr("Discard round", "Zavrzi krog")
    val cantBeUndone get() = tr("Can't be undone", "Tega ni mogoče razveljaviti")
    val discardTitle get() = tr("Discard this round?", "Zavržem ta krog?")
    val discardBody get() = tr(
        "Every score in it is thrown away, on this phone and for the group. This can't be undone.",
        "Vsi rezultati v njem bodo zavrženi, na tem telefonu in za skupino. Tega ni mogoče razveljaviti."
    )

    // Fixing a saved hole (the scorecard sheet)
    /** "after 8 holes" / "po 8 luknjah" (locative: po 1 luknji, po 2+ luknjah). */
    fun afterHoles(n: Int) = tr("after ${holes(n)}", if (Math.floorMod(n, 100) == 1) "po $n luknji" else "po $n luknjah")
    val closeScorecard get() = tr("Close scorecard", "Zapri kartico")
    fun fixTitle(name: String, hole: Int) = tr("$name · hole $hole", "$name · luknja $hole")
    val saveFix get() = tr("Save fix", "Shrani popravek")
    val fixNote get() = tr("Fixing a hole never touches the others.", "Popravek ene luknje ne spremeni drugih.")
    val tapToFix get() = tr("Tap a saved hole to fix it.", "Tapni shranjeno luknjo, da jo popraviš.")

    // Finish review
    val finishTitle get() = tr("Finish the round?", "Zaključiš krog?")
    fun playedOf(played: Int, total: Int) = tr("$played of $total played", "odigranih $played od $total")
    val courseRecordChip get() = tr("Record", "Rekord")
    fun lastHoleLine(hole: Int, par: Int) = tr("Last hole · $hole · par $par", "Zadnja luknja · $hole · par $par")
    val savingShares get() = tr("Saving shares the round with your group.", "Ob shranjevanju se krog deli s skupino.")
    val saveRound get() = tr("Save round", "Shrani krog")
    fun backToHole(hole: Int) = tr("Back to hole $hole", "Nazaj na luknjo $hole")
    val fullScorecard get() = tr("Full scorecard", "Celotna kartica")

    // Ace confirmation
    fun aceTitle(name: String) = tr("Ace for $name?", "As za $name?")
    fun aceBody(hole: Int, meters: Int) = tr(
        "Hole $hole${if (meters > 0) " · $meters m" else ""}. Confirm and it goes in the book — and the ace pot.",
        "Luknja $hole${if (meters > 0) " · $meters m" else ""}. Potrdi in zapiše se v zgodovino — in v blagajno za as."
    )
    val aceYes get() = tr("Yes — ace!", "Ja — as!")
    val aceOops get() = tr("Oops, fix it", "Ups, popravi")

    // ── New round (Play setup) ──────────────────────────────────────────
    val newRound get() = tr("New round", "Nov krog")
    val changeCourse get() = tr("Change course", "Zamenjaj igrišče")
    val noCoursesBody get() = tr("Add the course you play and its holes, and rounds can start.", "Dodaj igrišče, kjer igrate, in njegove luknje — potem lahko začnete krog.")
    val addCourse get() = tr("Add a course", "Dodaj igrišče")
    val newPlayerTitle get() = tr("New player", "Nov igralec")
    fun courseLine(name: String, holes: Int, par: Int) = "$name · ${holes(holes)} · par $par"
    val rematchTitle get() = tr("Same as last time", "Kot zadnjič")
    val rematch get() = tr("Rematch", "Revanša")
    val format get() = tr("Format", "Format")
    fun formatFull(n: Int) = tr("Full $n", "Vseh $n")
    fun formatFront(n: Int) = tr("Front $n", "Prvih $n")
    fun formatBack(n: Int) = tr("Back $n", "Zadnjih $n")
    val formatReverse get() = tr("Reverse", "Obratno")
    fun parShort(par: Int) = "par $par"
    val notCountedNote get() = tr("Half and reverse rounds don't count toward stats.", "Polovični in obratni krogi se ne štejejo v statistiko.")
    val challengerNote get() = tr("Challenger rounds don't count toward stats.", "Izzivalni krogi se ne štejejo v statistiko.")
    val challenger get() = tr("Challenger", "Izziv")
    val optional get() = tr("Optional", "Izbirno")
    val playWithChallenger get() = tr("Play with a challenger", "Igraj z izzivom")
    val rerollChallenger get() = tr("Reroll challenger", "Izžrebaj drug izziv")
    fun playingCount(n: Int) = tr("$n playing", "Igra: $n")
    val nextTeeOrder get() = tr("Next: tee order", "Naprej: vrstni red")
    fun needPlayers(min: Int) = if (min >= 2) tr("Pick at least 2 players — this rule plays in pairs.", "Izberi vsaj 2 igralca — ta izziv se igra v parih.")
        else tr("Pick who's playing.", "Izberi, kdo igra.")
    val selected get() = tr("selected", "izbran")
    val notSelected get() = tr("not selected", "ni izbran")

    // Tee order & predictions
    val teeOrderTitle get() = tr("Tee order & predictions", "Vrstni red in napovedi")
    val teeOrderOnly get() = tr("Tee order", "Vrstni red")
    val shuffleAgain get() = tr("Shuffle again", "Premešaj znova")
    val teesOffFirst get() = tr("Tees off first", "Začne prvi")
    val predictions get() = tr("Predictions", "Napovedi")
    fun isPicking(name: String) = tr("$name is picking", "Napoveduje: $name")
    fun picksOf(name: String) = tr("$name's picks", "Napovedi: $name")
    val whoWins get() = tr("Who wins?", "Kdo zmaga?")
    val whoLast get() = tr("Who finishes last?", "Kdo bo zadnji?")
    val revealedOnReport get() = tr("Revealed on the match report.", "Razkrito ob koncu kroga.")
    val teeOff get() = tr("Tee off", "Začni")
    fun predictionsDone(done: Int, total: Int) = tr("$done of $total picked", "Napovedi: $done od $total")

    // ── Home ─────────────────────────────────────────────────────────────
    fun hi(name: String) = tr("Hi $name", "Živjo, $name")
    val welcomeCrew get() = tr("Welcome to the crew", "Dobrodošel v ekipi")
    val hello get() = tr("Hello", "Živjo")
    val startRound get() = tr("Start round", "Začni krog")
    fun resumeHole(hole: Int, total: Int) = tr("Hole $hole of $total · resume", "Luknja $hole od $total · nadaljuj")
    val seasonAvg get() = tr("season avg", "povprečje sezone")
    fun formLine(delta: String) = tr("$delta form", "$delta forma")
    fun lastRounds(n: Int) = tr("Last $n rounds", "Zadnjih $n krogov")
    val winStreakLabel get() = tr("Win streak", "Zmage zapored")
    fun winsInRow(n: Int) = tr(if (n == 1) "win in a row" else "wins in a row", "zapored")
    fun versus(name: String) = tr("vs $name", "proti $name")
    val beltHolder get() = tr("Belt holder", "Nosilec pasu")
    fun beltWith(name: String) = tr("Belt: $name", "Pas: $name")
    val courseRecordLabel get() = tr("Course record", "Rekord igrišča")
    val beersOwedLabel get() = tr("Beers owed", "Dolžna piva")
    fun owesYou(name: String) = tr("$name owes you", "$name ti dolguje")
    fun youOwe(name: String) = tr("You owe $name", "Dolguješ: $name")
    val allSquare get() = tr("All square", "Poravnano")
    fun roundsOfGoal(current: Int, target: Int) = tr("$current of $target rounds", "$current od $target krogov")
    fun monthChallenge(month: String) = tr("$month challenge", "Izziv meseca: $month")
    fun groupHasRounds(n: Int) = tr(
        "Your group has ${rounds(n)} already. Tell us which player you are to see your form, streaks and rivals.",
        "Tvoja skupina ima že ${rounds(n)}. Povej, kateri igralec si, in videl boš svojo formo, nize in tekmece."
    )
    val whichIsYou get() = tr("Which one is you?", "Kdo od teh si ti?")
    val thisIsMe get() = tr("This is me…", "To sem jaz …")
    val orStartRound get() = tr("Or start a round", "Ali začni krog")
    val noRounds get() = tr("No rounds yet", "Še ni krogov")
    val noRoundsYet get() = tr("No rounds yet on this phone — finish one and it appears here.", "Na tem telefonu še ni krogov — zaključi enega in pojavil se bo tukaj.")
    val more get() = tr("more", "več")
    val openProfile get() = tr("Open profile", "Odpri profil")

    // First run
    fun stepOf(step: Int, total: Int) = tr("$step of $total", "$step od $total")
    val whoAreYou get() = tr("Who are you?", "Kdo si?")
    val whoAreYouBody get() = tr("Pick yourself so Home can show your form, streaks and rivals.", "Izberi sebe, da ti začetni zaslon pokaže formo, nize in tekmece.")
    val imNew get() = tr("I'm new — add me", "Nov sem — dodaj me")
    val yourCrew get() = tr("Your crew", "Tvoja ekipa")
    val yourCrewBody get() = tr("Who do you usually play with? You can change this any time.", "S kom običajno igraš? To lahko kadar koli spremeniš.")
    val inYourCrew get() = tr("In your crew", "V tvoji ekipi")
    val namesSync get() = tr("Names sync to your group's phones.", "Imena se sinhronizirajo na telefone skupine.")
    val skip get() = tr("Skip", "Preskoči")
    val joinGroup get() = tr("Join your group", "Pridruži se skupini")
    val joinGroupBody get() = tr(
        "Paste the group code a friend shared to sync rounds, players and courses across phones. Needs Tailscale on.",
        "Prilepi kodo skupine, ki ti jo je poslal prijatelj, da se krogi, igralci in igrišča sinhronizirajo med telefoni. Potreben je vklopljen Tailscale."
    )
    val groupCodeLabel get() = tr("Group code", "Koda skupine")
    val paste get() = tr("Paste", "Prilepi")
    val offlineLater get() = tr("Rounds you finish offline sync later.", "Krogi brez povezave se sinhronizirajo kasneje.")
    val connectFinish get() = tr("Connect and finish", "Poveži in končaj")
    val playSolo get() = tr("Not now — play solo", "Ne zdaj — igraj sam")
    val codeNotRecognised get() = tr("That code doesn't look right — check it and paste again.", "Koda ni videti prava — preveri jo in prilepi znova.")

    // ── Match report ─────────────────────────────────────────────────────
    val matchReport get() = tr("Match report", "Poročilo tekme")
    fun winsBy(name: String, strokes: Int) = tr(
        "$name wins by $strokes",
        "$name zmaga za ${S.plural(strokes, "", "", "met", "meta", "mete", "metov").let { "$strokes $it" }}"
    )
    fun sharedWin(names: String) = tr("$names share the win", "Zmago si delijo: $names")
    fun soloRound(name: String) = tr("$name's round", "Krog: $name")
    fun reportSub(players: Int, par: Int, dgr: String) = "${playersCount(players)} · par $par · DGR $dgr"
    val inARow get() = tr("in a row", "zapored")
    val youChip get() = tr("You", "Ti")
    val pbChip get() = tr("PB", "OR")
    val finalHeader get() = tr("FINAL", "KONČNO")
    val whatChanged get() = tr("What changed", "Kaj se je spremenilo")
    fun updates(n: Int) = plural(n, "update", "updates", "sprememba", "spremembi", "spremembe", "sprememb").let { "$n $it" }
    val awardsTitle get() = tr("Awards", "Nagrade")
    fun awardsOf(name: String, n: Int) = "$name · " + plural(n, "award", "awards", "nagrada", "nagradi", "nagrade", "nagrad").let { "$n $it" }
    val withHandicaps get() = tr("With handicaps", "S hendikepi")
    fun winsNet(name: String) = tr("$name wins net", "$name zmaga neto")
    fun netCalc(gross: Int, hcp: Int, net: Int) = tr("$gross gross − $hcp hcp = $net", "$gross bruto − $hcp hcp = $net")
    val calledBeforeTeeOff get() = tr("Called before tee-off", "Napovedano pred začetkom")
    fun hitsOf(hits: Int, calls: Int) = tr("$hits of $calls", "$hits od $calls")
    val toWin get() = tr("To win", "Zmaga")
    val lastPlace get() = tr("Last place", "Zadnji")
    val hit get() = tr("Hit", "Zadetek")
    val miss get() = tr("Miss", "Zgrešeno")
    fun actualPodium(winner: String, last: String) = tr("$winner won. $last took last.", "Zmagal je $winner. Zadnji je bil $last.")
    val crewMvp get() = tr("Crew MVP vote", "Glasovanje za MVP")
    val youVoted get() = tr("You voted", "Glasoval si")
    val tapToVoteMvp get() = tr("Tap who carried the round", "Tapni, kdo je nosil krog")
    fun votesIn(n: Int, players: Int) = tr(
        "$n of $players votes in · tap another name to change yours.",
        "Glasov: $n od $players · tapni drugo ime, da ga spremeniš."
    )
    val shareCard get() = tr("Share card", "Deli kartico")
    val notCountedRound get() = tr("This round doesn't count toward stats.", "Ta krog se ne šteje v statistiko.")
    val newBadges get() = tr("New badges", "Nove značke")

    // ── Stats ────────────────────────────────────────────────────────────
    val stats get() = tr("Stats", "Statistika")
    fun statsLine(season: String, rounds: Int, course: String?) = listOfNotNull(season, rounds(rounds), course).joinToString(" · ")
    val tabTable get() = tr("Table", "Lestvica")
    val tabRounds get() = tr("Rounds", "Krogi")
    val tabCourses get() = tr("Courses", "Igrišča")
    val metricPoints get() = tr("Points", "Točke")
    val metricDgr get() = "DGR"
    val metricWins get() = tr("Wins", "Zmage")
    fun arrowsAfter(date: String) = tr("Arrows · after $date", "Puščice · po $date")
    val colPlayer get() = tr("PLAYER", "IGRALEC")
    val colPts get() = tr("PTS", "TOČ")
    val colRds get() = tr("RDS", "KR")
    val colW get() = tr("W", "Z")
    val colMove get() = tr("MOVE", "PREMIK")
    fun bestRel(rel: String) = tr("Best $rel", "Najboljši $rel")
    fun needsRounds(n: Int) = tr("Needs $n rounds to qualify", "Za uvrstitev potrebuje $n kroge")
    fun roundsOfMin(have: Int, min: Int) = tr("$have of $min rounds", "$have od $min krogov")
    val tableRules get() = tr(
        "Win an n-player round for n pts, last gets 1; shared places split exactly. Level on points? Higher avg DGR ranks first.",
        "Zmaga v krogu z n igralci prinese n točk, zadnji dobi 1; deljena mesta se razdelijo natančno. Enako točk? Višji povprečni DGR je višje."
    )
    fun movedUp(n: Int) = tr("up $n", "gor $n")
    fun movedDown(n: Int) = tr("down $n", "dol $n")
    val noMove get() = tr("no change", "brez spremembe")
    val banterTitle get() = tr("Banter", "Zbadanje")
    fun acePotAt(n: Int) = tr("Ace pot at $n", "Blagajna za as: $n")
    val championsTitle get() = tr("Champions", "Prvaki")
    val inProgress get() = tr("In progress", "V teku")
    fun crownedOn(date: String) = tr("Crowned $date", "Prvak bo znan $date")
    val wrappedSoFar get() = tr("Season Wrapped · so far", "Sezona v številkah · do zdaj")
    fun yourSeason(year: Int) = tr("Your $year season", "Tvoja sezona $year")
    val noTableYet get() = tr("No scoring rounds this season yet.", "Ta sezona še nima krogov za lestvico.")
    fun newSince(n: Int) = tr("$n new since you last looked", "Novo od zadnjič: $n")
    fun syncedFrom(names: String) = tr("Synced from $names", "Sinhronizirano od: $names")
    val markSeen get() = tr("Mark seen", "Označi kot videno")
    val winnersCard get() = tr("Winner's card", "Zmagovalčeva kartica")
    val newChip get() = tr("New", "Novo")
    val recordChip get() = tr("Record", "Rekord")
    val noRoundsSeason get() = tr("No rounds in this season.", "V tej sezoni ni krogov.")
    val homeCourse get() = tr("Home course", "Domače igrišče")
    val cards get() = tr("Cards", "Kartice")
    val averageCard get() = tr("Average card", "Povprečna kartica")
    val acesLabel2 get() = tr("Aces", "Asi")
    val courseRecords get() = tr("Course records", "Rekordi igrišča")
    val colBest get() = tr("BEST", "NAJBOLJŠE")
    val colHeldBy get() = tr("HELD BY", "IMETNIK")
    val holeByHole get() = tr("Hole by hole", "Luknja za luknjo")
    val hardest get() = tr("Hardest", "Najtežje")
    val easiest get() = tr("Easiest", "Najlažje")
    val byNumber get() = tr("In order", "Po vrsti")
    val groupAvgVsPar get() = tr("Group avg vs par", "Povprečje skupine glede na par")
    val colAvg get() = tr("AVG", "POVP")
    val colBirdie get() = tr("BIRDIE", "BIRDIE")
    val colKing get() = tr("KING", "KRALJ")
    val holeIntelOnTee get() = tr("Hole intel · shown on the tee", "Podatki o luknji · prikazani na tee-ju")
    val noCourseStats get() = tr("No counted rounds on this course yet.", "Na tem igrišču še ni štetih krogov.")
    fun holeSpoken(n: Int, par: Int, avg: String, vsPar: String, birdie: String, king: String?) = tr(
        "Hole $n, par $par, average $avg, $vsPar, birdies $birdie" + (king?.let { ", king $it" } ?: ""),
        "Luknja $n, par $par, povprečje $avg, $vsPar, birdieji $birdie" + (king?.let { ", kralj $it" } ?: "")
    )

    // Banter
    val banterSub get() = tr("belts, beers and the pot", "pasovi, piva in blagajna")
    fun daysLeft(n: Int) = tr(if (n == 1) "1 day left" else "$n days left", "še $n ${plural(n, "", "", "dan", "dneva", "dnevi", "dni")}")
    fun nextMonthChallenge(month: String, title: String) = "$month: $title"
    val acePot get() = tr("Ace pot", "Blagajna za as")
    val acePotRules get() = tr("One in the pot per card played. The first ace takes the lot.", "Za vsako odigrano kartico ena v blagajno. Prvi as pobere vse.")
    fun whosIn(n: Int) = tr("Who's in · ${playersCount(n)}", "Kdo je noter · ${playersCount(n)}")
    val rivalryBelts get() = tr("Rivalry belts", "Pasovi rivalstva")
    val mostDefended get() = tr("Most defended", "Največ obramb")
    fun beltVs(name: String) = tr("vs $name", "proti $name")
    val straight get() = tr("straight", "zapored")
    val beerLedger get() = tr("Beer ledger", "Pivska knjiga")
    val biggestTabs get() = tr("Biggest tabs", "Največji dolgovi")
    val owes get() = tr("owes", "dolguje")
    val oracle get() = tr("Oracle", "Orakelj")
    val noPredictionsYet get() = tr("No predictions yet this season.", "Ta sezona še nima napovedi.")
    val mvpTally get() = tr("MVP tally", "MVP glasovi")
    val noVotesYet get() = tr("No votes yet. Opens after the next round.", "Še ni glasov. Glasuje se po naslednjem krogu.")
    fun callsRight(correct: Int, calls: Int) = tr("$correct of $calls right", "$correct od $calls pravilnih")

    val deleteRoundTitle get() = tr("Delete this round?", "Izbrišem ta krog?")
    val deleteRoundBody get() = tr("It moves to the trash in Settings, where you can restore it.", "Premakne se v koš v nastavitvah, kjer ga lahko obnoviš.")

    // Hall of Champions
    val hallOfChampions get() = tr("Hall of Champions", "Dvorana prvakov")
    fun seasonLeader(season: String) = tr("$season · leader", "$season · vodilni")
    fun leadBy(points: String, names: String) = tr("+$points on $names", "+$points pred: $names")
    fun daysLeftSeason(n: Int) = tr("$n days left", "še $n dni")
    fun endsOn(date: String) = tr("Ends $date", "Konča se $date")
    val theShelf get() = tr("The shelf", "Polica")
    fun titles(n: Int) = plural(n, "title", "titles", "naslov", "naslova", "naslovi", "naslovov").let { "$n $it" }
    fun firstChampionOn(date: String) = tr("No name on it yet. The first champion is crowned $date.", "Še brez imena. Prvi prvak bo znan $date.")
    val howDecided get() = tr("How it's decided", "Kako se odloči")
    val rule1Title get() = tr("Most points on 31 Dec takes it", "Največ točk 31. decembra zmaga")
    val rule1Body get() = tr("Win an n-player round for n points, last gets 1. Shared places split exactly.", "Zmaga v krogu z n igralci prinese n točk, zadnji dobi 1. Deljena mesta se razdelijo natančno.")
    val rule2Title get() = tr("Qualified players only", "Samo uvrščeni igralci")
    fun rule2Body(min: Int) = tr("$min+ rounds needed.", "Potrebnih je vsaj $min krogov.")
    val rule3Title get() = tr("Level on points? Higher DGR wins", "Enako točk? Zmaga višji DGR")
    val rule3Body get() = tr("Average DGR over the season breaks a tie.", "Povprečni DGR sezone odloči izenačenje.")
    fun runnerUp(name: String) = tr("Runner-up $name", "Drugi $name")

    // ── Crew profile ─────────────────────────────────────────────────────
    val playerKicker get() = tr("Player", "Igralec")
    val crewKicker get() = tr("Crew", "Ekipa")
    fun handicapRounds(hcp: Int?, rounds: Int) = listOfNotNull(hcp?.let { tr("Handicap $it", "Hendikep $it") }, rounds(rounds)).joinToString(" · ")
    fun tablePos(rank: Int, pts: String) = tr("Table #$rank · $pts pts", "Lestvica #$rank · $pts toč.")
    val tabOverview get() = tr("Overview", "Pregled")
    val tabHoles get() = tr("Holes", "Luknje")
    val tabRivals get() = tr("Rivals", "Tekmeci")
    val tabTrophies get() = tr("Trophies", "Trofeje")
    val thisIsMeAction get() = tr("This is me", "To sem jaz")
    fun bestRoundDgr(dgr: String) = tr("Best round $dgr", "Najboljši krog $dgr")
    fun allRoundsOf(n: Int, year: Int) = tr("All ${rounds(n)} of $year", "Vseh ${rounds(n)} v $year")
    val bestRound get() = tr("Best round", "Najboljši krog")
    val average get() = tr("Average", "Povprečje")
    val perRound get() = tr("per round", "na krog")
    val consistency get() = tr("Consistency", "Doslednost")
    fun rangeOf(best: String, worst: String) = tr("Range $best to $worst", "Razpon $best do $worst")
    val frontVsBack get() = tr("Front 9 vs back 9", "Prvih 9 proti zadnjim 9")
    val frontNine get() = tr("Front", "Prvih 9")
    val backNine get() = tr("Back", "Zadnjih 9")
    val coachReport get() = tr("Coach report", "Poročilo trenerja")
    fun fromRounds(n: Int) = tr("From ${rounds(n)}", "Iz ${rounds(n)}")
    val strokesGained get() = tr("Strokes gained", "Pridobljeni meti")
    val perRoundVsGroup get() = tr("Per round vs group avg", "Na krog glede na povprečje skupine")
    val leastGained get() = tr("Least gained", "Najmanj pridobljeno")
    fun parMeters(par: Int, m: Int) = if (m > 0) "par $par · $m m" else "par $par"
    fun roundsSoFar(n: Int, year: Int) = tr("${rounds(n)} so far in $year.", "Do zdaj ${rounds(n)} v $year.")
    val noTarget get() = tr("No target yet.", "Še brez cilja.")
    val holeMap get() = tr("Hole map", "Zemljevid lukenj")
    fun avgVsParAll(n: Int) = tr("Average vs par · all ${rounds(n)}", "Povprečje glede na par · vseh ${rounds(n)}")
    val better get() = tr("Better", "Bolje")
    val worse get() = tr("Worse", "Slabše")
    fun aRound(v: String) = tr("$v a round", "$v na krog")
    val yourAvg get() = tr("Your avg", "Tvoje povp.")
    val groupAvg get() = tr("Group avg", "Povp. skupine")
    val yourBest get() = tr("Your best", "Tvoj najboljši")
    fun kingOf(name: String) = tr("King of the hole: $name", "Kralj luknje: $name")
    val holeKings get() = tr("Hole kings", "Kralji lukenj")
    fun kingCount(n: Int) = holes(n)
    val dreamRound get() = tr("Dream round", "Sanjski krog")
    val dreamRoundSub get() = tr("Your best on every hole, added up", "Tvoj najboljši rezultat na vsaki luknji, sešteto")
    fun betterThanReal(n: Int, real: Int) = tr("$n better than your real $real", "$n bolje od tvojih pravih $real")
    val targetsNext get() = tr("Targets for next round", "Cilji za naslednji krog")
    val attack get() = tr("Attack", "Napad")
    val kryptonite get() = tr("Your kryptonite", "Tvoj kriptonit")
    val recordLabel get() = tr("Record", "Izkupiček")
    val beltsHeld get() = tr("Belts held", "Pasovi")
    val owedToYou get() = tr("Owed to you", "Dolgujejo ti")
    fun closestCall(date: String) = tr("Closest call · $date", "Najtesneje · $date")
    fun lostBy(n: Int) = tr("lost by $n", "izgubil za $n")
    fun wonBy(n: Int) = tr("won by $n", "zmagal za $n")
    val headToHead get() = tr("Head-to-head", "Dvoboj")
    val mostPlayedFirst get() = tr("Most played first · W–L", "Največ odigranih najprej · Z–P")
    fun closestBy(n: Int) = tr("closest by $n", "najtesneje za $n")
    fun beltN(n: Int) = tr("Belt · $n", "Pas · $n")
    fun owesYouN(n: Int) = tr("Owes you $n", "Dolguje ti $n")
    fun youOweN(n: Int) = tr("You owe $n", "Dolguješ $n")
    val rivalsFootnote get() = tr(
        "Belt number = defenses in a row. One beer per head-to-head win; a belt changes hands the moment its holder loses.",
        "Številka pasu = obrambe zapored. Eno pivo na zmago v dvoboju; pas zamenja lastnika, ko nosilec izgubi."
    )
    val achievements get() = tr("Achievements", "Dosežki")
    fun ofN(n: Int) = tr("of $n", "od $n")
    val unlocked get() = tr("Unlocked", "Odklenjeno")
    fun rarestFirst(n: Int) = tr("$n · rarest first", "$n · najredkejši najprej")
    val stillToGet get() = tr("Still to get", "Še za osvojiti")
    fun closestFirst(n: Int) = tr("$n · closest first", "$n · najbližji najprej")
    val noRivalsYet get() = tr("No head-to-heads yet.", "Še ni dvobojev.")
    val playerRounds get() = tr("Rounds", "Krogi")
    fun placeOf(place: Int, of: Int) = tr("$place of $of", "$place. od $of")

    val tierBronze get() = tr("Bronze", "Bron")
    val tierSilver get() = tr("Silver", "Srebro")
    val tierGold get() = tr("Gold", "Zlato")
    val tierPlatinum get() = tr("Platinum", "Platina")

    // Head-to-head page
    fun meetingsCount(n: Int) = plural(n, "meeting", "meetings", "srečanje", "srečanji", "srečanja", "srečanj").let { "$n $it" }
    val streakWord get() = tr("Streak", "Niz")
    fun beltOf(name: String) = tr("$name's belt", "Pas: $name")
    fun defenses(n: Int) = plural(n, "defense", "defenses", "obramba", "obrambi", "obrambe", "obramb").let { "$n $it" }
    fun owesName(debtor: String) = tr("$debtor owes", "$debtor dolguje")
    val taleOfTape get() = tr("Tale of the tape", "Primerjava")
    val avgInMeetings get() = tr("Avg in meetings", "Povp. v dvobojih")
    fun holesWonHalved(n: Int) = tr("Holes won · $n halved", "Dobljene luknje · $n izenačenih")
    val birdiesLabel get() = tr("Birdies", "Birdieji")
    val doublesOrWorse get() = tr("Doubles or worse", "Dvojni ali slabše")
    val seasonDgr get() = tr("Season DGR", "DGR sezone")
    val meetingsTitle get() = tr("Meetings", "Srečanja")
    fun avgMargin(v: String) = tr("Avg margin $v", "Povp. razlika $v")
    val colDate get() = tr("DATE", "DATUM")
    val colHoles get() = tr("HOLES", "LUKNJE")
    val colBy get() = tr("BY", "RAZLIKA")
    val closestTag get() = tr("Closest", "Najtesneje")
    fun closestMatch(date: String) = tr("Closest match · $date", "Najtesnejši dvoboj · $date")
    fun byN(n: Int) = tr("By $n", "Za $n")
    fun ledAtTurn(name: String, n: Int) = tr("$name led by $n at the turn", "$name je na polovici vodil za $n")
    val levelAtTurn get() = tr("Level at the turn", "Na polovici izenačeno")
    val outLabel get() = tr("Out", "Prva")
    val inLabel get() = tr("In", "Druga")

    // ── Wrapped & share posters ──────────────────────────────────────────
    fun seasonWrappedKicker(year: Int) = tr("Season Wrapped · $year", "Sezona v številkah · $year")
    fun yourSeasonTitle(year: Int) = tr("Your $year season", "Tvoja sezona $year")
    val roundsWord get() = tr("rounds", "krogov")
    fun playersCards(players: Int, cards: Int) = tr("$players players · $cards scorecards", "${playersCount(players)} · $cards kartic")
    val throwsFlung get() = tr("Throws flung in total", "Vseh metov skupaj")
    fun aboutPerCard(n: Int) = tr("About $n a scorecard", "Približno $n na kartico")
    val lowestRound get() = tr("Lowest round", "Najnižji krog")
    val mostBirdies get() = tr("Birdie machine", "Stroj za birdieje")
    fun birdiesThisSeason(n: Int) = tr("$n birdies this season", "$n birdiejev v sezoni")
    val topOfTable get() = tr("Top of the table", "Vrh lestvice")
    val soFarRunning get() = tr("So far · season still running", "Do zdaj · sezona še teče")
    val finalStandings get() = tr("Final standings", "Končna lestvica")
    fun winsFromRounds(w: Int, r: Int) = tr("${wins(w)} from ${rounds(r)}", "${wins(w)} iz ${rounds(r)}")
    val chasingPack get() = tr("The chasing pack", "Zasledovalci")
    fun pointsBack(p: String) = tr("$p points back", "$p točk zaostanka")
    fun firstChampionWhen(year: Int) = tr("The first champion is crowned when $year ends.", "Prvi prvak bo znan ob koncu leta $year.")
    val yourNumbers get() = tr("Your numbers", "Tvoje številke")
    fun avgDgrLine(v: String) = tr("Average DGR $v", "Povprečni DGR $v")
    val seeYouNext get() = tr("See you next round", "Se vidimo naslednjič")
    val share get() = tr("Share", "Deli")
    val closeWrapped get() = tr("Close Wrapped", "Zapri")
    val nextStory get() = tr("Next", "Naprej")
    val previousStory get() = tr("Previous", "Nazaj")
    fun storyOf(i: Int, n: Int) = tr("Story $i of $n", "Zgodba $i od $n")
    val tapForNext get() = tr("Tap right for next", "Tapni desno za naprej")
    fun matchReportKicker(date: String) = tr("Match report · $date", "Poročilo tekme · $date")
    fun winsByShort(n: Int) = tr("Wins by $n", "Zmaga za $n")
    val award get() = tr("Award", "Nagrada")
    val postSquare get() = tr("Post 1:1", "Objava 1:1")
    val postPortrait get() = tr("Portrait 4:5", "Pokončno 4:5")
    val postStory get() = tr("Story 9:16", "Zgodba 9:16")
    val chooseFormat get() = tr("Share as", "Deli kot")
    val noSeasonYet get() = tr("No rounds this season yet — come back after your first one.", "Ta sezona še nima krogov — vrni se po prvem.")

    // ── Settings (sections) ──────────────────────────────────────────────
    val appearance get() = tr("Appearance", "Videz")
    val gameSection get() = tr("Game", "Igra")
    val peopleCourses get() = tr("People & courses", "Ljudje in igrišča")
    val dataSection get() = tr("Data", "Podatki")
    val aboutSection get() = tr("About", "O aplikaciji")
    val themeSunNote get() = tr("Sun: extra contrast for bright sunlight. Trail: forest green and sunset orange, made for evening rounds.", "Sonce: dodaten kontrast za močno sonce. Gozd: gozdno zelena in sončni zahod, za večerne runde.")
    val strobeTitle get() = tr("Strobe mode", "Stroboskopski način")
    val strobeSub get() = tr("Prank mode: flashing background", "Za šalo: utripajoče ozadje")
    val strobeCaution get() = tr("Flashing lights. Keep it off around anyone who is photosensitive.", "Utripajoča svetloba. Ne vklapljaj v bližini fotosenzitivnih ljudi.")
    fun netScoresHcp(h: Int?) = if (h == null) tr("Net scores on the match report", "Neto rezultati v poročilu tekme") else tr("Net scores · your hcp $h", "Neto rezultati · tvoj hcp $h")
    val remindersSub get() = tr("'On this day' and long breaks", "'Na ta dan' in daljši premori")
    val playersTitle2 get() = tr("Players", "Igralci")
    fun playersSub(n: Int) = tr("Add, rename, remove · $n", "Dodaj, preimenuj, odstrani · $n")
    val thisIsMeRow get() = tr("This is me", "To sem jaz")
    val statsFollowYou get() = tr("Stats follow you", "Statistika sledi tebi")
    val backupTitle get() = tr("Backup & restore", "Varnostna kopija in obnova")
    val backupSub get() = tr("Save to a file, or restore one", "Shrani v datoteko ali obnovi iz nje")
    val trashSub get() = tr("Deleted players, games and courses", "Izbrisani igralci, igre in igrišča")
    val clearAllTitle get() = tr("Clear all history", "Izbriši vso zgodovino")
    val clearAllSub get() = tr("Moves all games to Trash, group-wide", "Vse igre premakne v koš, za vso skupino")
    val clearAllConfirmTitle get() = tr("Clear all history?", "Izbrišem vso zgodovino?")
    val groupSyncTitle get() = tr("Group sync", "Skupinska sinhronizacija")
    val groupSyncSub get() = tr("Rounds, players and courses on every phone", "Krogi, igralci in igrišča na vseh telefonih")
    val disconnectSub get() = tr("Your rounds stay on this phone", "Tvoji krogi ostanejo na tem telefonu")
    val licences get() = tr("Fonts & icons licences", "Licence pisav in ikon")
    val licencesSub get() = tr("Manrope, Barlow, Anton · SIL OFL · Material Symbols · Apache 2.0", "Manrope, Barlow, Anton · SIL OFL · Material Symbols · Apache 2.0")
    val appName get() = "Disc Golf Ljubljana"
    val deleteCourseTitle get() = tr("Delete this course?", "Izbrišem to igrišče?")
    fun deletePlayerTitle(name: String) = tr("Delete $name?", "Izbrišem: $name?")

    // A new round while one is unfinished
    val unfinishedTitle get() = tr("Unfinished round", "Nedokončan krog")
    fun unfinishedBody(course: String, hole: Int, total: Int) = tr(
        "$course, hole $hole of $total is still open. Starting a new round throws it away.",
        "$course, luknja $hole od $total, še ni končan. Z novim krogom ga zavržeš."
    )
    val resumeInstead get() = tr("Resume that round", "Nadaljuj ta krog")
    val discardAndStart get() = tr("Discard and start new", "Zavrzi in začni novega")

    // ── Crew tab ─────────────────────────────────────────────────────────
    val crew get() = tr("Crew", "Ekipa")
    val you get() = tr("You", "Ti")
    val addPlayer get() = tr("Add player", "Dodaj igralca")
    val sortBy get() = tr("Sort by", "Razvrsti po")
    val sortDgr get() = "DGR"
    val sortForm get() = tr("Form", "Forma")
    val sortRounds get() = tr("Rounds", "Krogi")
    /** "7 players · 8 rounds" under the Crew title. */
    fun crewSummary(playerCount: Int, roundCount: Int) = "${playersCount(playerCount)} · ${rounds(roundCount)}"
    /** "hcp 22", never split across lines (a non-breaking space). */
    fun handicapShort(n: Int) = "hcp $n"
    val notRatedYet get() = tr("No rated round yet", "Še brez ocenjene igre")
    val formUp get() = tr("Form up", "Forma navzgor")
    val formDown get() = tr("Form down", "Forma navzdol")
    val formSteady get() = tr("Form steady", "Forma enaka")
    val crewEmptyTitle get() = tr("Your crew lands here", "Tu bo tvoja ekipa")
    val crewEmptyBody get() = tr(
        "Add the people you play with and they show up here with their ratings and form.",
        "Dodaj ljudi, s katerimi igraš, in tukaj se pokažejo z ocenami in formo."
    )

    /** A finishing place as TalkBack says it: "1st place" / "1. mesto". */
    fun place(n: Int): String = tr("${n}${enOrdinalSuffix(n)} place", "$n. mesto")

    private fun enOrdinalSuffix(n: Int): String = when {
        abs(n) % 100 in 11..13 -> "th"
        abs(n) % 10 == 1 -> "st"
        abs(n) % 10 == 2 -> "nd"
        abs(n) % 10 == 3 -> "rd"
        else -> "th"
    }

    // ── Relative time ────────────────────────────────────────────────────
    // Slovene "pred" takes the instrumental: pred 1 dnem, pred 2 dnevoma, pred 3 / 5 dnevi.
    // Minutes and hours stay abbreviated ("pred 5 min", "pred 2 h"), which never decline.
    fun minutesAgo(n: Long) = ago(n, "min")
    fun hoursAgo(n: Long) = ago(n, "h")
    fun daysAgo(n: Long) = ago(n, plural(n, "day", "days", "dnem", "dnevoma", "dnevi", "dnevi"))
    fun monthsAgo(n: Long) = ago(n, plural(n, "month", "months", "mesecem", "mesecema", "meseci", "meseci"))
    fun yearsAgo(n: Long) = ago(n, plural(n, "year", "years", "letom", "letoma", "leti", "leti"))
    private fun ago(n: Long, word: String) = tr("$n $word ago", "pred $n $word")

    /**
     * The word form for a count of [n] in the app language, without the number, so the caller
     * places it ("pred 3 dnevi", "3 od 10 krogov"). English: [en1] for exactly one, else [enN].
     * Slovene by n mod 100: 1 → [si1] (1, 101), 2 → [si2], 3–4 → [si34], anything else
     * (0, 5–100, 111) → [siN].
     */
    fun plural(n: Int, en1: String, enN: String, si1: String, si2: String, si34: String, siN: String): String =
        plural(n.toLong(), en1, enN, si1, si2, si34, siN)

    fun plural(n: Long, en1: String, enN: String, si1: String, si2: String, si34: String, siN: String): String =
        when (lang) {
            Lang.EN -> enForm(n, en1, enN)
            Lang.SI -> slForm(n, si1, si2, si34, siN)
        }

    private fun count(n: Int, en1: String, enN: String, si1: String, si2: String, si34: String, siN: String) =
        "$n ${plural(n, en1, enN, si1, si2, si34, siN)}"

    private fun enForm(n: Long, one: String, many: String) = if (n == 1L) one else many
    private fun enForm(n: Int, one: String, many: String) = enForm(n.toLong(), one, many)

    private fun slForm(n: Long, one: String, two: String, few: String, other: String) =
        when (abs(n) % 100L) {
            1L -> one
            2L -> two
            3L, 4L -> few
            else -> other
        }
    private fun slForm(n: Int, one: String, two: String, few: String, other: String) =
        slForm(n.toLong(), one, two, few, other)

    private fun tr(en: String, si: String): String = when (lang) {
        Lang.EN -> en
        Lang.SI -> si
    }
}
