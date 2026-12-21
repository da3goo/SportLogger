package com.sporttracker.app

import android.app.Application
import com.sporttracker.app.core.notification.BirthdayNotificationScheduler
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class SportTrackerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        BirthdayNotificationScheduler.syncSchedule(this)
    }
}
