package com.discgolf.ljubljana

import android.app.Application
import com.discgolf.ljubljana.data.GameRepository
import com.discgolf.ljubljana.data.Reminders
import com.discgolf.ljubljana.data.S

/**
 * Application entry point. Sets the saved language for any process-level work (e.g. the
 * reminder worker, which may run without the UI/ViewModel), creates the notification
 * channel, and (re)schedules reminders to match the stored preference on every cold start.
 */
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        S.lang = GameRepository.get(this).loadLang()
        Reminders.createChannel(this)
        Reminders.scheduleIfEnabled(this)
    }
}
