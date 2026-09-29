package com.discgolf.ljubljana.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.discgolf.ljubljana.R
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Local, no-server reminders that gently pull the group back to the course:
 *  • "On this day" — surfaces a round played on today's date in a past year.
 *  • Inactivity nudge — when nobody has logged a round in a while.
 *
 * Pure history helpers ([onThisDay]/[daysSinceLastRound]) are shared with the ViewModel's
 * on-screen "on this day" card. Scheduling is a single daily WorkManager job; the worker
 * self-throttles so it never nags more than once every few days.
 */
object Reminders {
    const val CHANNEL_ID = "reminders"
    private const val WORK_NAME = "daily_reminder"
    private const val NOTIF_ID = 4201
    private const val INACTIVITY_DAYS = 14L
    private const val MIN_GAP_MS = 3L * 24 * 3600 * 1000 // don't nag more than once per 3 days
    private const val ON_THIS_DAY_MIN_AGE_MS = 20L * 24 * 3600 * 1000

    // ── Pure history helpers ────────────────────────────────────────────────
    /** A past round played on today's calendar day (at least ~3 weeks ago), newest first. */
    fun onThisDay(history: List<GameRecord>, now: Long): GameRecord? {
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val m = cal.get(Calendar.MONTH); val d = cal.get(Calendar.DAY_OF_MONTH)
        return history.filter {
            val c = Calendar.getInstance().apply { timeInMillis = it.id }
            c.get(Calendar.MONTH) == m && c.get(Calendar.DAY_OF_MONTH) == d &&
                (now - it.id) > ON_THIS_DAY_MIN_AGE_MS
        }.maxByOrNull { it.id }
    }

    /** Whole days since the most recent round, or null if there is no history. */
    fun daysSinceLastRound(history: List<GameRecord>, now: Long): Long? {
        val last = history.maxOfOrNull { it.id } ?: return null
        return ((now - last).coerceAtLeast(0L)) / (24L * 3600 * 1000)
    }

    // ── Scheduling ──────────────────────────────────────────────────────────
    fun createChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val name = if (S.lang == Lang.SI) "Opomniki" else "Reminders"
        val channel = NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_DEFAULT)
        mgr.createNotificationChannel(channel)
    }

    /** Schedule (or cancel) the daily check based on the stored preference. */
    fun scheduleIfEnabled(ctx: Context) {
        if (GameRepository.get(ctx).loadRemindersEnabled()) schedule(ctx) else cancel(ctx)
    }

    fun applyEnabled(ctx: Context, enabled: Boolean) {
        if (enabled) schedule(ctx) else cancel(ctx)
    }

    private fun schedule(ctx: Context) {
        val req = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(minutesUntilNext(hour = 10), TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(ctx)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    private fun cancel(ctx: Context) {
        WorkManager.getInstance(ctx).cancelUniqueWork(WORK_NAME)
    }

    /** Minutes from now until the next occurrence of [hour]:00 local time. */
    private fun minutesUntilNext(hour: Int): Long {
        val now = Calendar.getInstance()
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_MONTH, 1)
        }
        return ((next.timeInMillis - now.timeInMillis) / 60000L).coerceAtLeast(1L)
    }

    // ── Notification posting (called from the worker) ───────────────────────
    fun maybeNotify(ctx: Context) {
        val repo = GameRepository.get(ctx)
        if (!repo.loadRemindersEnabled()) return
        S.lang = repo.loadLang() // background process may not have gone through the ViewModel
        val now = System.currentTimeMillis()
        if (now - repo.loadLastReminderAt() < MIN_GAP_MS) return
        val history = repo.loadHistory()

        val otd = onThisDay(history, now)
        val days = daysSinceLastRound(history, now)
        val (title, text) = when {
            otd != null -> S.reminderOnThisDayTitle to S.reminderOnThisDayText(otd.courseName)
            days != null && days >= INACTIVITY_DAYS -> S.reminderInactiveTitle to S.reminderInactiveText
            else -> return
        }

        // Respect the runtime notification permission on Android 13+.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val launch = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)
        val pi = PendingIntent.getActivity(
            ctx, 0, launch,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notif = NotificationCompat.Builder(ctx, CHANNEL_ID)
            // The dragon-wing silhouette; the accent tints it (and the app name) fairway green.
            .setSmallIcon(R.drawable.ic_stat_dragon)
            .setColor(ContextCompat.getColor(ctx, R.color.dg_fairway))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        NotificationManagerCompat.from(ctx).notify(NOTIF_ID, notif)
        repo.saveLastReminderAt(now)
    }
}

/** Daily background check that posts an "on this day" or inactivity reminder when due. */
class ReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        return try {
            Reminders.maybeNotify(applicationContext)
            Result.success()
        } catch (e: Exception) {
            Result.success() // never let a reminder failure retry-storm the scheduler
        }
    }
}
