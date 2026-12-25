package com.example

import android.app.Application
import com.example.data.sync.SyncWorker

class GlassEdgeApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        SyncWorker.schedulePeriodic(this)
    }
}
