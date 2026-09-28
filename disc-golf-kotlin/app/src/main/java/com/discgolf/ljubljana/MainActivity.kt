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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.discgolf.ljubljana.data.Screen
import com.discgolf.ljubljana.ui.charts.*
import com.discgolf.ljubljana.ui.components.*
import com.discgolf.ljubljana.ui.screens.course.*
import com.discgolf.ljubljana.ui.screens.history.*
import com.discgolf.ljubljana.ui.screens.home.*
import com.discgolf.ljubljana.ui.screens.leaderboard.*
import com.discgolf.ljubljana.ui.screens.player.*
import com.discgolf.ljubljana.ui.screens.round.*
import com.discgolf.ljubljana.ui.screens.settings.*
import com.discgolf.ljubljana.ui.screens.setup.*
import com.discgolf.ljubljana.ui.screens.summary.*
import com.discgolf.ljubljana.ui.theme.*
import com.discgolf.ljubljana.util.*
import com.discgolf.ljubljana.viewmodel.GameViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // First: it swaps the launch theme (Theme.DiscGolf.Starting) for Theme.DiscGolf, which
        // must happen before anything creates the window decor, enableEdgeToEdge included.
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val vm: GameViewModel = viewModel()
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

    // System back pops the ViewModel's back stack (screens with their own rules — mid-round
    // Play and the between-holes order — register their own BackHandler, which wins).
    BackHandler(enabled = state.screen != Screen.HOME) { vm.back() }

    val selfScrolling = state.screen in listOf(
        Screen.HISTORY, Screen.GAME_DETAIL, Screen.PLAYER_DETAIL, Screen.COURSE_STATS, Screen.LEADERBOARD, Screen.HEAD_TO_HEAD, Screen.SEASON_WRAPPED,
        Screen.MANAGE_COURSES, Screen.EDIT_COURSE,
        Screen.MANAGE_PLAYERS, Screen.TRASH,
        Screen.GAME_MODE,
        Screen.PLAY, Screen.ORDER, Screen.ORDER_NEXT
    )

    Box(Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .then(
                        if (!selfScrolling) Modifier.verticalScroll(rememberScrollState())
                        else Modifier
                    )
                    .padding(bottom = 16.dp)
            ) {
                // Strings come from the global S, which Compose can't observe: rebuild the screen
                // when the language changes (rare) instead of every screen reading state.lang.
                key(state.lang) {
                    when (state.screen) {
                        Screen.HOME -> HomeScreen(vm)
                        Screen.SETTINGS -> SettingsScreen(vm)
                        Screen.MANAGE_COURSES -> ManageCoursesScreen(vm)
                        Screen.EDIT_COURSE -> EditCourseScreen(vm)
                        Screen.MANAGE_PLAYERS -> ManagePlayersScreen(vm)
                        Screen.TRASH -> TrashScreen(vm)
                        Screen.SELECT_COURSE -> SelectCourseScreen(vm)
                        Screen.GAME_MODE -> GameModeScreen(vm)
                        Screen.SETUP -> SetupScreen(vm)
                        Screen.ORDER -> OrderScreen(vm, isNext = false)
                        Screen.ORDER_NEXT -> OrderScreen(vm, isNext = true)
                        Screen.PLAY -> PlayScreen(vm)
                        Screen.SUMMARY -> SummaryScreen(vm)
                        Screen.HISTORY -> HistoryScreen(vm)
                        Screen.GAME_DETAIL -> GameDetailScreen(vm)
                        Screen.PLAYER_DETAIL -> PlayerDetailScreen(vm)
                        Screen.COURSE_STATS -> CourseStatsScreen(vm)
                        Screen.LEADERBOARD -> LeaderboardScreen(vm)
                        Screen.HEAD_TO_HEAD -> HeadToHeadScreen(vm)
                        Screen.SEASON_WRAPPED -> SeasonWrappedScreen(vm)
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
