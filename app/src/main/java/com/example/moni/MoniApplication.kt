package com.example.moni

import android.app.Application

class MoniApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemeHelper.init(this)
        ThemeHelper.registerTransitionCallback(this)
        FcmHelper.createNotificationChannel(this)
        NetworkMonitor.register(this) {
            SyncManager.syncIfOnline(this)
        }
    }
}
