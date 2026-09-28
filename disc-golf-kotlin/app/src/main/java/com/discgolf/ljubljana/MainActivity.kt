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

    // Handle system back gesture / button
    BackHandler(enabled = state.screen != Screen.HOME) {
        val target = when (state.screen) {
            Screen.HOME -> null
            Screen.SETTINGS -> Screen.HOME
            Screen.MANAGE_COURSES -> Screen.SETTINGS
            Screen.EDIT_COURSE -> Screen.MANAGE_COURSES
            Screen.MANAGE_PLAYERS -> Screen.SETTINGS
            Screen.TRASH -> Screen.SETTINGS
            Screen.SELECT_COURSE -> Screen.HOME
            Screen.GAME_MODE -> Screen.SELECT_COURSE
            Screen.SETUP -> Screen.GAME_MODE
            Screen.ORDER -> Screen.SETUP
            // Between holes and mid-round, back is handled by the screen itself (it asks before
            // undoing a hole) — never a silent undo, and never a skip to the next hole.
            Screen.ORDER_NEXT -> null
            Screen.PLAY -> if (state.currentHole <= 1) Screen.ORDER else null
            Screen.SUMMARY -> Screen.HOME
            Screen.HISTORY -> Screen.HOME
            Screen.GAME_DETAIL -> Screen.HISTORY
            Screen.PLAYER_DETAIL -> Screen.HISTORY
            Screen.COURSE_STATS -> Screen.HISTORY
            Screen.LEADERBOARD -> Screen.HOME
            Screen.HEAD_TO_HEAD -> Screen.PLAYER_DETAIL
            Screen.SEASON_WRAPPED -> Screen.LEADERBOARD
        }
        if (target != null) vm.navigateTo(target)
    }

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
