package com.discgolf.ljubljana

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.discgolf.ljubljana.data.Screen
import com.discgolf.ljubljana.ui.components.*
import com.discgolf.ljubljana.ui.AppShell
import com.discgolf.ljubljana.ui.LocalAtTabRoot
import com.discgolf.ljubljana.ui.screens.crew.CrewScreen
import com.discgolf.ljubljana.ui.screens.stats.*
import com.discgolf.ljubljana.ui.screens.home.*
import com.discgolf.ljubljana.ui.screens.player.*
import com.discgolf.ljubljana.ui.screens.round.*
import com.discgolf.ljubljana.ui.screens.settings.*
import com.discgolf.ljubljana.ui.screens.setup.*
import com.discgolf.ljubljana.ui.screens.summary.*
import com.discgolf.ljubljana.ui.theme.*
import com.discgolf.ljubljana.util.*
import com.discgolf.ljubljana.viewmodel.Dest
import com.discgolf.ljubljana.viewmodel.GameViewModel
import com.discgolf.ljubljana.viewmodel.Tab
import com.discgolf.ljubljana.viewmodel.shellTakesBack
import com.discgolf.ljubljana.viewmodel.showsBottomBar
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val pendingOpen = mutableStateOf<String?>(null)

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(com.discgolf.ljubljana.widget.EXTRA_OPEN)?.let { pendingOpen.value = it }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // First: it swaps the launch theme (Theme.DiscGolf.Starting) for Theme.DiscGolf, which
        // must happen before anything creates the window decor, enableEdgeToEdge included.
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        pendingOpen.value = intent?.getStringExtra(com.discgolf.ljubljana.widget.EXTRA_OPEN)
        setContent {
            val vm: GameViewModel = viewModel()
            // A home-screen widget was tapped: go where it points, once.
            val open = pendingOpen.value
            LaunchedEffect(open) {
                if (open != null) { vm.openFromWidget(open); pendingOpen.value = null }
            }
            val themePref by vm.state.collectAsState()
            DiscGolfTheme(themePref.themePref) {
                DiscGolfApp(vm)
            }
        }
    }
}

@Composable
fun DiscGolfApp(vm: GameViewModel = viewModel()) {
    val state by vm.state.collectAsState()

    // Opportunistically pull the group's latest data whenever the app comes to foreground.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) vm.onAppForeground()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // System back follows the navigation rules (Navigation.kt: backFrom). Where the screen asks
    // first — undoing a hole mid-round — this handler is off, so the screen's own is the only one
    // listening; at Home's first screen it is off too, and Android closes the app.
    BackHandler(enabled = state.nav.shellTakesBack(state.currentHole)) { vm.back() }

    val nav = state.nav
    // Each back-stack entry keeps its own scroll positions and sub-state while other tabs are
    // in use, and drops them once the entry has left every stack.
    val saved = rememberSaveableStateHolder()
    val liveEntries = remember(nav) {
        nav.stacks.flatMap { (tab, stack) -> stack.mapIndexed { i, dest -> entryKey(tab, i, dest) } }.toSet()
    }
    val known = remember { mutableSetOf<String>() }
    LaunchedEffect(liveEntries) {
        (known - liveEntries).forEach { saved.removeState(it) }
        known.clear()
        known.addAll(liveEntries)
    }

    // A phone's first launch: who are you, your crew, your group — then the app.
    if (!state.onboarded) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).windowInsetsPadding(WindowInsets.safeDrawing)) {
            key(state.lang) { FirstRunRoute(vm) }
        }
        return
    }

    Box(Modifier.fillMaxSize()) {
        AppShell(selected = nav.tab, showBar = state.screen.showsBottomBar, onSelectTab = vm::selectTab) {
            // Strings come from the global S, which Compose can't observe: rebuild the screen
            // when the language changes (rare) instead of every screen reading state.lang. The
            // key sits outside the saved-state provider, so scroll positions survive it.
            key(state.lang) {
                saved.SaveableStateProvider(entryKey(nav.tab, nav.stack.lastIndex, nav.dest)) {
                    CompositionLocalProvider(LocalAtTabRoot provides nav.atTabRoot) {
                        ScreenContent(state.screen, vm)
                    }
                }
            }
        }

        // Strobe overlay
        if (state.strobeMode) {
            var strobeOn by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                while (true) {
                    strobeOn = !strobeOn
                    // 250 ms per phase = 2 flashes a second, under the WCAG limit of 3.
                    delay(250L)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (strobeOn) Color.White.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.85f))
            )
        }
    }
}

/** A back-stack entry's saved-state key: which tab, how deep, which screen showing what. */
private fun entryKey(tab: Tab, depth: Int, dest: Dest): String = "${tab.name}/$depth/${dest.screen.name}/${dest.args}"

/** Screens that scroll themselves (lists, pagers, the round); the rest get one scroll here. */
private val SelfScrolling = setOf(
    Screen.HOME, Screen.BANTER, Screen.HALL_OF_CHAMPIONS, Screen.GAME_DETAIL, Screen.PLAYER_DETAIL, Screen.LEADERBOARD,
    Screen.HEAD_TO_HEAD, Screen.SEASON_WRAPPED, Screen.CREW,
    Screen.SETTINGS, Screen.MANAGE_COURSES, Screen.EDIT_COURSE, Screen.MANAGE_PLAYERS, Screen.TRASH,
    Screen.NEW_ROUND, Screen.PLAY, Screen.ORDER, Screen.SUMMARY,
)

@Composable
private fun ScreenContent(screen: Screen, vm: GameViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (screen !in SelfScrolling) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(bottom = 16.dp)
    ) {
        when (screen) {
            Screen.HOME -> HomeRoute(vm)
            Screen.SETTINGS -> SettingsScreen(vm)
            Screen.MANAGE_COURSES -> ManageCoursesScreen(vm)
            Screen.EDIT_COURSE -> EditCourseScreen(vm)
            Screen.MANAGE_PLAYERS -> ManagePlayersScreen(vm)
            Screen.TRASH -> TrashScreen(vm)
            Screen.NEW_ROUND -> NewRoundRoute(vm)
            Screen.ORDER -> TeeOrderRoute(vm)
            Screen.PLAY -> HoleRoute(vm)
            Screen.SUMMARY -> MatchReportRoute(vm)
            Screen.BANTER -> BanterRoute(vm)
            Screen.HALL_OF_CHAMPIONS -> HallOfChampionsRoute(vm)
            Screen.GAME_DETAIL -> GameDetailRoute(vm)
            Screen.PLAYER_DETAIL -> ProfileRoute(vm)
            Screen.LEADERBOARD -> StatsRoute(vm)
            Screen.HEAD_TO_HEAD -> HeadToHeadRoute(vm)
            Screen.SEASON_WRAPPED -> com.discgolf.ljubljana.ui.screens.wrapped.WrappedRoute(vm)
            Screen.CREW -> CrewScreen(vm)
        }
    }
}
