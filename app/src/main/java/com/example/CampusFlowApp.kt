package com.example

import android.app.Application
import androidx.work.Configuration
import com.example.di.AppContainer
import com.example.worker.SyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class CampusFlowApp : Application(), Configuration.Provider {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            val settings = container.preferencesRepository.userSettings.first()
            if (!settings.hasSeededDemo) {
                container.todoRepository.ensureInitialDemoData()
            }
            SyncWorker.schedule(
                context = this@CampusFlowApp,
                enabled = settings.autoSyncEnabled,
                intervalHours = settings.syncIntervalHours,
                wifiOnly = settings.syncOnWifiOnly
            )
        }
    }
}
