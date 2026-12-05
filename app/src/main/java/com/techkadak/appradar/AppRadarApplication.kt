package com.techkadak.appradar

import android.app.Application
import androidx.work.*
import com.techkadak.appradar.data.download.DownloadManagerEngine
import com.techkadak.appradar.data.local.AppRadarDatabase
import com.techkadak.appradar.data.local.PreferencesStore
import com.techkadak.appradar.data.remote.FirebaseBridge
import com.techkadak.appradar.data.repository.AppRadarRepository
import com.techkadak.appradar.worker.DailyRefreshWorker
import java.util.concurrent.TimeUnit

class AppRadarApplication : Application() {

    lateinit var repository: AppRadarRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppRadarDatabase.getInstance(this)
        val prefs = PreferencesStore(this)
        val firebase = FirebaseBridge(this)
        val downloader = DownloadManagerEngine(this, db.downloadDao())
        repository = AppRadarRepository(this, db, prefs, firebase, downloader)

        DailyRefreshWorker.createChannels(this)
        scheduleDailySync()
    }

    private fun scheduleDailySync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<DailyRefreshWorker>(12, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "techkadak_daily_refresh",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
