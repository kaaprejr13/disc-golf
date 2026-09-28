package com.discgolf.ljubljana.ui.screens.leaderboard

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Picture
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.discgolf.ljubljana.data.*
import com.discgolf.ljubljana.ui.charts.*
import com.discgolf.ljubljana.ui.components.*
import com.discgolf.ljubljana.ui.screens.course.*
import com.discgolf.ljubljana.ui.screens.history.*
import com.discgolf.ljubljana.ui.screens.home.*
import com.discgolf.ljubljana.ui.screens.player.*
import com.discgolf.ljubljana.ui.screens.round.*
import com.discgolf.ljubljana.ui.screens.settings.*
import com.discgolf.ljubljana.ui.screens.setup.*
import com.discgolf.ljubljana.ui.screens.summary.*
import com.discgolf.ljubljana.ui.theme.*
import com.discgolf.ljubljana.util.*
import com.discgolf.ljubljana.viewmodel.GameViewModel
import com.discgolf.ljubljana.viewmodel.SyncResult
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SeasonWrappedScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val slides = remember(state.gameHistory) { vm.getSeasonWrapped() }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(S.seasonRecap) },
            navigationIcon = { IconButton(onClick = { vm.navigateTo(Screen.LEADERBOARD) }) { Icon(Icons.Filled.ArrowBack, S.back) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        if (slides.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(S.noStatsYet, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            return@Column
        }
        val pagerState = rememberPagerState(pageCount = { slides.size })
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            val slide = slides[page]
            var show by remember(page) { mutableStateOf(false) }
            LaunchedEffect(page) { show = true }
            Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                AnimatedVisibility(visible = show, enter = fadeIn() + scaleIn(initialScale = 0.8f)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(slide.emoji, fontSize = 72.sp)
                        Spacer(Modifier.height(16.dp))
                        Text(slide.title.uppercase(), style = MaterialTheme.typography.labelLarge,
                            letterSpacing = 2.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Text(slide.headline, style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        if (slide.sub.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(slide.sub, style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.Center) {
            repeat(slides.size) { i ->
                val sel = pagerState.currentPage == i
                Box(Modifier.padding(horizontal = 3.dp).size(if (sel) 10.dp else 7.dp).clip(CircleShape)
                    .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant))
            }
        }
    }
}
