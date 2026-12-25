package com.directradioinfo.bitmanipulators.app

import android.app.Application

class DirectRadioInfoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        UpdateNotifier.ensureNotificationChannel(this)
        UpdateCheckScheduler.schedulePeriodic(this)
    }
}
