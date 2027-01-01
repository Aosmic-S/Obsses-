package com.example

import android.app.Application
import com.example.blocking.ScreenTimeProvider
import com.example.data.cloud.CloudBackupRepository
import com.example.data.local.ObsessDatabase
import com.example.data.local.ObsessRepository
import com.example.data.local.PreferencesStore
import com.example.notifications.ReminderScheduler

class AppContainer(app: Application) {
    val database: ObsessDatabase by lazy { ObsessDatabase.getInstance(app) }
    val preferencesStore: PreferencesStore by lazy { PreferencesStore(app) }
    val repository: ObsessRepository by lazy { ObsessRepository(app, database, preferencesStore) }
    val screenTimeProvider: ScreenTimeProvider by lazy { ScreenTimeProvider(app) }
    val cloudBackupRepository: CloudBackupRepository by lazy {
        CloudBackupRepository(app, repository)
    }
}

class ObsessApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderScheduler.ensureChannels(this)
    }
}
