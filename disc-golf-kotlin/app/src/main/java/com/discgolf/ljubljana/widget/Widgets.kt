package com.discgolf.ljubljana.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.LocalContext
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.currentState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider as GlanceColor
import com.discgolf.ljubljana.MainActivity
import com.discgolf.ljubljana.data.Fmt
import com.discgolf.ljubljana.data.Lang
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.WidgetSnapshot
import com.google.gson.Gson

// Home-screen widgets (canvas: Widget): 2×2 season card, 4×2 resume round, 4×1 top 3. They read
// the snapshot the app saves (WidgetStore) and follow the phone's light/dark theme. System font
// on purpose: widgets can't load the app's bundled fonts.

/** Where the snapshot lives: this phone's prefs, never backed up or synced. */
object WidgetStore {
    private const val PREFS = "device_local"
    private const val KEY = "widget_snapshot"

    fun load(context: Context): WidgetSnapshot = try {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?.let { Gson().fromJson(it, WidgetSnapshot::class.java) } ?: WidgetSnapshot()
    } catch (e: Exception) { WidgetSnapshot() }

    fun save(context: Context, snapshot: WidgetSnapshot) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, Gson().toJson(snapshot)).apply()
    }

    /**
     * Redraw every placed widget. The snapshot goes into each widget's Glance state: a running
     * widget session only recomposes on update, it doesn't call provideGlance again, so state
     * is the only way new data reaches it.
     */
    suspend fun updateAll(context: Context) {
        val json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return
        val manager = GlanceAppWidgetManager(context)
        listOf(SeasonWidget(), RoundWidget(), TopWidget()).forEach { widget ->
            manager.getGlanceIds(widget.javaClass).forEach { id ->
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, id) { prefs ->
                    prefs.toMutablePreferences().apply { this[SnapshotKey] = json }
                }
                widget.update(context, id)
            }
        }
    }

    /** The snapshot a widget was last given, or the saved one on its first draw. */
    @Composable
    internal fun current(): WidgetSnapshot {
        val json = currentState(SnapshotKey)
        return json?.let { runCatching { Gson().fromJson(it, WidgetSnapshot::class.java) }.getOrNull() }
            ?: load(LocalContext.current)
    }
}

internal val SnapshotKey = stringPreferencesKey("snapshot")

/** The intent extra MainActivity reads to open the right place. */
const val EXTRA_OPEN = "open"
val OpenKey = ActionParameters.Key<String>(EXTRA_OPEN)

private object W {
    val bg = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF141A16))
    val ink = ColorProvider(day = Color(0xFF121512), night = Color(0xFFF2F5F0))
    val soft = ColorProvider(day = Color(0xFF404842), night = Color(0xFFB4BDB5))
    val accent = ColorProvider(day = Color(0xFFCC4409), night = Color(0xFFD4FF3A))
    val onAccent = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF0B0E0C))
    val pill = ColorProvider(day = Color(0xFF1B7F3A), night = Color(0xFF5CF08A))
    val onPill = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF0B0E0C))
    val chip = ColorProvider(day = Color(0xFFEDEEE8), night = Color(0xFF1C241F))
}

private fun label(size: Int = 12, color: GlanceColor = W.soft, bold: Boolean = true) =
    TextStyle(color = color, fontSize = size.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)

private fun open(target: String) = actionStartActivity<MainActivity>(actionParametersOf(OpenKey to target))

private fun useLanguage(s: WidgetSnapshot) {
    runCatching { S.lang = Lang.valueOf(s.lang) }
}

// ── 2×2 Season card ─────────────────────────────────────────────────────────

class SeasonWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val s = WidgetStore.current()
            useLanguage(s)
            SeasonCard(s)
        }
    }
}

class SeasonWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SeasonWidget()
}

@Composable
private fun SeasonCard(s: WidgetSnapshot) {
    Column(
        GlanceModifier.fillMaxSize().background(W.bg).cornerRadius(20.dp).padding(14.dp).clickable(open("stats")),
    ) {
        Text(if (s.season > 0) com.discgolf.ljubljana.data.stats.SeasonStrings.seasonLabel(s.season) else S.appName, style = label())
        Spacer(GlanceModifier.height(4.dp))
        Row(verticalAlignment = Alignment.Vertical.Bottom) {
            Text(s.rank?.let { "#$it" } ?: "–", style = TextStyle(color = W.ink, fontSize = 34.sp, fontWeight = FontWeight.Bold))
            Spacer(GlanceModifier.width(6.dp))
            s.points?.let { Text("$it ${S.colPts.lowercase()}", style = label(13)) }
        }
        Spacer(GlanceModifier.defaultWeight())
        Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
            Text("DGR", style = label())
            Spacer(GlanceModifier.width(6.dp))
            Box(GlanceModifier.background(W.pill).cornerRadius(6.dp).padding(horizontal = 6.dp, vertical = 1.dp)) {
                Text(s.dgr?.let { Fmt.dgr(it) } ?: "–", style = TextStyle(color = W.onPill, fontSize = 14.sp, fontWeight = FontWeight.Bold))
            }
        }
        s.form?.let { Text("${S.formLine(Fmt.signed(it, 2))}", style = label(12, W.soft, bold = false)) }
    }
}

// ── 4×2 Resume round ────────────────────────────────────────────────────────

class RoundWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val s = WidgetStore.current()
            useLanguage(s)
            RoundCard(s)
        }
    }
}

class RoundWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RoundWidget()
}

@Composable
private fun RoundCard(s: WidgetSnapshot) {
    val r = s.round
    Column(GlanceModifier.fillMaxSize().background(W.bg).cornerRadius(20.dp).padding(14.dp).clickable(open(if (r != null) "resume" else "play"))) {
        Text(if (r != null) S.resumeRound else S.appName, style = label())
        Spacer(GlanceModifier.height(4.dp))
        if (r != null) {
            Row(verticalAlignment = Alignment.Vertical.Bottom) {
                Text("${S.hole} ${r.hole}", style = TextStyle(color = W.ink, fontSize = 28.sp, fontWeight = FontWeight.Bold))
                Spacer(GlanceModifier.width(6.dp))
                Text(if (r.hole == r.position) S.ofN(r.total) else S.positionOf(r.position, r.total), style = label(13))
            }
            Text("${r.course} · ${S.parDistance(r.par, r.meters)}", style = label(13, W.soft, bold = false), maxLines = 1)
            r.intel?.let { Text(it, style = label(12, W.soft, bold = false), maxLines = 1) }
        } else {
            Text(S.startRound, style = TextStyle(color = W.ink, fontSize = 24.sp, fontWeight = FontWeight.Bold))
        }
        Spacer(GlanceModifier.defaultWeight())
        Box(GlanceModifier.fillMaxWidth().height(40.dp).background(W.accent).cornerRadius(12.dp), contentAlignment = Alignment.Center) {
            Text(if (r != null) S.resumeAction else S.startRound, style = TextStyle(color = W.onAccent, fontSize = 15.sp, fontWeight = FontWeight.Bold))
        }
    }
}

// ── 4×1 Top 3 ───────────────────────────────────────────────────────────────

class TopWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val s = WidgetStore.current()
            useLanguage(s)
            TopCard(s)
        }
    }
}

class TopWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TopWidget()
}

@Composable
private fun TopCard(s: WidgetSnapshot) {
    Row(
        GlanceModifier.fillMaxSize().background(W.bg).cornerRadius(20.dp).padding(horizontal = 12.dp, vertical = 8.dp).clickable(open("stats")),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        if (s.top.isEmpty()) {
            Text(S.noTableYet, style = label(13, W.soft, bold = false))
        } else {
            s.top.forEach { t ->
                Row(GlanceModifier.defaultWeight(), verticalAlignment = Alignment.Vertical.CenterVertically) {
                    Box(GlanceModifier.background(if (t.rank == 1) W.accent else W.chip).cornerRadius(6.dp).padding(horizontal = 6.dp, vertical = 1.dp)) {
                        Text("${t.rank}", style = TextStyle(color = if (t.rank == 1) W.onAccent else W.ink, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                    Spacer(GlanceModifier.width(4.dp))
                    Column {
                        Text(t.name, style = TextStyle(color = W.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                        Text(t.points + (t.move?.takeIf { it != 0 }?.let { if (it > 0) " ▲$it" else " ▼${-it}" } ?: ""), style = label(11, W.soft, bold = false))
                    }
                }
            }
        }
    }
}
