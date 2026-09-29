package com.discgolf.ljubljana.data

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
    fun goalProgress(current: Int, target: Int) = tr("$current of $target rounds", "$current od $target krogov")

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
    fun syncMinutesAgo(n: Int) = tr("${n}m ago", "pred ${n} min")
    fun syncHoursAgo(n: Int) = tr("${n}h ago", "pred ${n} h")
    fun syncDaysAgo(n: Int) = tr("${n}d ago", "pred ${n} dnevi")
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
    fun mAgo(m: Long) = tr("${m}m ago", "pred ${m}m")
    fun hAgo(h: Long) = tr("${h}h ago", "pred ${h}h")
    fun dAgo(d: Long) = tr("${d}d ago", "pred ${d}d")
    fun moAgo(mo: Long) = tr("${mo}mo ago", "pred ${mo}mes")

    // ── Select Course ────────────────────────────────────────────────────
    val chooseCourse get() = tr("Choose a Course", "Izberi igrišče")

    // ── Setup ────────────────────────────────────────────────────────────
    val randomizeOrder get() = tr("Randomize Starting Order", "Naključni vrstni red")
    val makePairs get() = tr("Draw Pairs & Order", "Žrebaj pare in vrstni red")
    val pairsHint get() = tr("Players are randomly drawn into pairs", "Igralci so naključno razvrščeni v pare")

    // ── Order ────────────────────────────────────────────────────────────
    val throwOrder get() = tr("Throw Order", "Vrstni red metanja")
    val startingOrder get() = tr("Starting Order", "Začetni vrstni red")
    fun basedOnHole(h: Int) = tr("Based on Hole $h scores", "Na podlagi rezultatov luknje $h")
    val tee get() = tr("Tee", "Tee")
    fun standingsAfter(h: Int) = tr("Standings after Hole $h", "Razvrstitev po luknjo $h")
    fun playHole(h: Int) = tr("Play Hole $h", "Igraj luknjo $h")
    val startGame get() = tr("Start Game", "Začni igro")

    // ── Play ─────────────────────────────────────────────────────────────
    fun holeOf(h: Int, total: Int) = tr("Hole $h of $total", "Luknja $h od $total")
    val total get() = tr("Total", "Skupno")
    val nextHole get() = tr("Next Hole", "Naslednja luknja")
    val finishRound get() = tr("Finish Round", "Zaključi krog")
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
    val bestRound get() = tr("Best Round", "Najboljši krog")
    val worstRound get() = tr("Worst Round", "Najslabši krog")
    val dgrTrend get() = tr("DGR Trend", "Trend DGR")
    val swipeHint get() = tr("swipe", "podrsaj")
    val scoreBreakdown get() = tr("Score Breakdown", "Razčlenitev rezultatov")
    val roundHistory get() = tr("Round History", "Zgodovina krogov")
    val holePerformance get() = tr("Hole Performance", "Uspešnost po luknjah")
    val strokesGained get() = tr("Strokes Gained vs Field", "Pridobljeni meti proti skupini")
    val perRound get() = tr("per round vs group", "na krog proti skupini")
    val bestHole get() = tr("Best hole", "Najboljša luknja")
    val toughestHole get() = tr("Toughest hole", "Najtežja luknja")
    val noStatsYet get() = tr("Play a normal round to see stats", "Odigraj normalen krog za statistiko")
    val normalGamesOnly get() = tr("Normal games only", "Samo normalne igre")
    val tapForDetails get() = tr("Tap a player for details", "Pritisni igralca za podrobnosti")
    val achievements get() = tr("Achievements", "Dosežki")
    val rivalries get() = tr("Rivalries", "Rivalstva")
    val nemesis get() = tr("Nemesis", "Glavni tekmec")
    val favouriteVictim get() = tr("Favourite victim", "Najljubša žrtev")
    val recentMeetings get() = tr("Recent meetings", "Zadnji obračuni")
    val streakLabel get() = tr("Streak", "Niz")
    fun vsName(b: String) = tr("vs $b", "proti $b")
    val unlocked get() = tr("Unlocked", "Odklenjeno")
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
    val courseRecords get() = tr("Course Records", "Rekordi igrišča")
    val recLowestRound get() = tr("Lowest round", "Najnižji krog")
    val recBestDgr get() = tr("Best DGR round", "Najboljši DGR krog")
    val recMostBirdies get() = tr("Most birdies", "Največ birdiejev")
    val recLongestStreak get() = tr("Longest par streak", "Najdaljši niz parov")
    val recFirstAce get() = tr("First ace", "Prvi as")
    val recBiggestWin get() = tr("Biggest win", "Največja zmaga")
    val holeStats get() = tr("Hole Stats", "Statistika lukenj")
    val holeByHole get() = tr("Hole by Hole", "Luknja za luknjo")
    val avgToPar get() = tr("Avg to par", "Povp. proti par")
    val birdieRate get() = tr("Birdie %", "Birdie %")
    val parRate get() = tr("Par %", "Par %")
    val bogeyRate get() = tr("Bogey+ %", "Bogey+ %")
    val bestScoreLabel get() = tr("Best", "Najboljši")
    val hardest get() = tr("Hardest", "Najtežja")
    val easiest get() = tr("Easiest", "Najlažja")
    val ratedDifficulty get() = tr("Rated", "Ocenjena")
    val actualDifficulty get() = tr("Plays to", "Dejansko")
    val acesLabel get() = tr("Aces", "Asi")
    fun overParRounds(n: Int) = tr("from $n rounds", "iz $n krogov")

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
    val consistency get() = tr("Consistency", "Doslednost")
    val effDesc get() = tr("60% · Weighted by difficulty", "60% · Uteženo po težavnosti")
    val clutchDesc get() = tr("30% · Hard holes (★★★★+)", "30% · Težke luknje (★★★★+)")
    val consDesc get() = tr("10% · Low variance bonus", "10% · Bonus za doslednost")
    val ratingExplain get() = tr("1.00 = average round · Higher = better", "1.00 = povprečen krog · Višje = boljše")
    val form get() = tr("Form", "Forma")

    // ── Reliability & QoL (Wave 2) ─────────────────────────────────────────
    val resumeRound get() = tr("Resume round?", "Nadaljuj krog?")
    val resumeAction get() = tr("Resume", "Nadaljuj")
    val discardAction get() = tr("Discard", "Zavrzi")
    fun resumeAt(hole: Int, total: Int) = tr("Hole $hole of $total in progress", "Luknja $hole od $total v teku")
    val selectScore get() = tr("Select score", "Izberi rezultat")
    val undoLastHole get() = tr("Undo last hole", "Razveljavi zadnjo luknjo")
    val standings get() = tr("Standings", "Razvrstitev")
    val projected get() = tr("Projected", "Napoved")
    val unusualScoreTitle get() = tr("Unusual score", "Nenavaden rezultat")
    val unusualScoreBody get() = tr(
        "One or more scores look unusual — an ace or a blow-up. Submit anyway?",
        "En ali več rezultatov je nenavadnih — as ali polom. Vseeno potrdim?"
    )
    val submitAnyway get() = tr("Submit", "Potrdi")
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
    val dreamRound get() = tr("Dream Round", "Sanjski krog")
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
        return tr("Rated %.2f — %s the group average.".format(dgr, w),
                  "Ocena %.2f — %s skupinskega povprečja.".format(dgr, w))
    }
    fun coachBestHole(n: Int, vsPar: Float) =
        tr("Hole %d is your playground (%.1f vs par).".format(n, vsPar),
           "Luknja %d je tvoje igrišče (%.1f proti par).".format(n, vsPar))
    fun coachWorstHole(n: Int, vsPar: Float) =
        tr("Hole %d is your kryptonite — about %+.1f a round.".format(n, vsPar),
           "Luknja %d je tvoj kriptonit — okoli %+.1f na krog.".format(n, vsPar))
    fun coachParWeak(par: Int, vsPar: Float) =
        tr("You bleed most on the par-%d holes (%+.1f avg).".format(par, vsPar),
           "Največ izgubiš na par-%d luknjah (%+.1f povp.).".format(par, vsPar))
    fun coachFade(frontAvg: Float, backAvg: Float) =
        tr("You fade late — back 9 %+.1f vs front 9 %+.1f.".format(backAvg, frontAvg),
           "Pešaš proti koncu — zadnjih 9 %+.1f proti prvih 9 %+.1f.".format(backAvg, frontAvg))
    fun coachCharge(frontAvg: Float, backAvg: Float) =
        tr("Strong finisher — back 9 %+.1f vs front 9 %+.1f.".format(backAvg, frontAvg),
           "Močan zaključek — zadnjih 9 %+.1f proti prvih 9 %+.1f.".format(backAvg, frontAvg))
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
    val beerLedger get() = tr("Beer Ledger", "Pivski račun")
    val voteMvp get() = tr("Vote MVP", "Glasuj MVP")
    val seasonMvp get() = tr("Season MVP", "MVP sezone")
    val votesLabel get() = tr("votes", "glasov")
    val onThisDay get() = tr("On this day", "Na ta dan")
    val tapToVote get() = tr("Tap a player to cast an MVP vote", "Pritisni igralca za glas MVP")
    fun defensesText(n: Int) = tr("$n straight", "$n zapored")
    fun owesBeers(d: String, c: String, n: Int) = tr("$d owes $c $n 🍺", "$d dolguje $c $n 🍺")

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
    fun backToHoleTitle(n: Int) = tr("Back to hole $n?", "Nazaj na luknjo $n?")
    fun backToHoleBody(prev: Int, next: Int) = tr(
        "You'll edit hole $prev's scores again. Anything already entered for hole $next is cleared.",
        "Rezultate luknje $prev boš lahko spet urejal. Kar je že vneseno za luknjo $next, se izbriše."
    )
    val goBack get() = tr("Go back", "Nazaj")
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
    val ghostRecord get() = tr("vs record pace", "proti rekordu")
    fun wrapThrows(n: Int) = tr("$n throws flung in total", "skupno $n vrženih metov")
    fun wrapRoundsSub(n: Int) = tr("across $n rounds", "v $n krogih")
    fun roundsValue(n: Int) = tr("$n rounds", "$n krogov")

    // ── Misc ─────────────────────────────────────────────────────────────
    val back get() = tr("Back", "Nazaj")
    val add get() = tr("Add", "Dodaj")

    // ── Icon-only controls (TalkBack labels) ─────────────────────────────
    val edit get() = tr("Edit", "Uredi")
    val remove get() = tr("Remove", "Odstrani")
    val oneLess get() = tr("One less", "Eno manj")
    val oneMore get() = tr("One more", "Eno več")
    fun decreaseScoreFor(p: String) = tr("Decrease score for $p", "Zmanjšaj rezultat za $p")
    fun increaseScoreFor(p: String) = tr("Increase score for $p", "Povečaj rezultat za $p")
    val locked get() = tr("Locked", "Zaklenjeno")
    val winner get() = tr("Winner", "Zmagovalec")
    val attackHole get() = tr("Go for birdie", "Pojdi na birdie")
    val correct get() = tr("Correct", "Pravilno")
    val wrong get() = tr("Wrong", "Napačno")

    private fun tr(en: String, si: String): String = when (lang) {
        Lang.EN -> en
        Lang.SI -> si
    }
}
