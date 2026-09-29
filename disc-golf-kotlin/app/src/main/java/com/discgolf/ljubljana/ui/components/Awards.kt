package com.discgolf.ljubljana.ui.components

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
import com.discgolf.ljubljana.viewmodel.SyncResult
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random
import kotlinx.coroutines.delay

@Composable
fun AchievementRow(ea: EarnedAchievement) {
    val tc = tierColor(ea.def.tier)
    val unlocked = ea.unlocked
    val nameAlpha = if (unlocked) 1f else 0.6f
    OutlinedCard(Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (unlocked) tc.copy(alpha = 0.08f) else Color.Transparent)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape)
                .background(tc.copy(alpha = if (unlocked) 0.22f else 0.10f)),
                contentAlignment = Alignment.Center) {
                if (unlocked) Text(ea.def.emoji, fontSize = 22.sp)
                else Icon(AppIcons.Lock, S.locked, Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(ea.def.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = nameAlpha),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(6.dp))
                    TierTag(ea.def.tier)
                }
                Text(ea.def.desc, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = nameAlpha * 0.9f),
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (unlocked) {
                    IconLabel(AppIcons.Check, S.unlocked, Modifier.padding(top = 2.dp),
                        style = LocalTextStyle.current.copy(fontSize = 10.sp), color = tc, fontWeight = FontWeight.Bold,
                        iconSize = 12.dp, gap = 2.dp)
                } else if (ea.def.target > 1) {
                    Spacer(Modifier.height(5.dp))
                    LinearProgressIndicator(progress = ea.fraction,
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                        color = tc, trackColor = MaterialTheme.colorScheme.surfaceVariant)
                    Text("${ea.current} / ${ea.def.target}", fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
    }
}

@Composable
fun AchievementsSection(achievements: List<EarnedAchievement>) {
    if (achievements.isEmpty()) return
    var showAll by remember { mutableStateOf(false) }
    val unlockedCount = achievements.count { it.unlocked }
    val sorted = remember(achievements) {
        achievements.sortedWith(
            compareByDescending<EarnedAchievement> { it.unlocked }
                .thenByDescending { if (it.unlocked) it.def.tier.ordinal else -1 }
                .thenByDescending { it.fraction })
    }
    val visible = if (showAll) sorted else sorted.filter { it.unlocked || it.current > 0 }
    val hidden = sorted.size - visible.size

    Spacer(Modifier.height(16.dp))
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
        Text(S.achievements, style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text("$unlockedCount / ${achievements.size}", style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
    visible.forEach { ea ->
        AchievementRow(ea)
        Spacer(Modifier.height(6.dp))
    }
    if (hidden > 0 || showAll) {
        TextButton(onClick = { showAll = !showAll }, modifier = Modifier.fillMaxWidth()) {
            Text(if (showAll) S.showLess else "${S.showAll} ($hidden)")
        }
    }
}

@Composable
fun MatchAwardsSection(awards: Map<String, List<MatchAwardDef>>, orderedNames: List<String>) {
    if (awards.values.none { it.isNotEmpty() }) return
    Text(S.matchAwards, style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(S.matchAwardsDesc, style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier.padding(bottom = 8.dp))
    orderedNames.forEach { name ->
        val list = awards[name].orEmpty()
        if (list.isNotEmpty()) {
            Card(Modifier.fillMaxWidth().padding(bottom = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
                Column(Modifier.padding(12.dp)) {
                    Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    list.forEach { a ->
                        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                            Text(a.emoji, fontSize = 22.sp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(a.name, fontWeight = FontWeight.Bold,
                                    color = if (a.positive) ScoreBirdie else ScoreBogey)
                                Text(a.desc, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NewAchievementsCard(unlocks: Map<String, List<AchievementDef>>) {
    ElevatedCard(Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
        Column(Modifier.padding(16.dp)) {
            IconLabel(AppIcons.Celebrate, S.newAchievements, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer,
                iconSize = 22.dp, gap = 8.dp)
            Spacer(Modifier.height(10.dp))
            unlocks.forEach { (player, list) ->
                Text(player, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer)
                list.forEach { def ->
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(def.emoji, fontSize = 20.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(def.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onTertiaryContainer)
                        TierTag(def.tier)
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}
