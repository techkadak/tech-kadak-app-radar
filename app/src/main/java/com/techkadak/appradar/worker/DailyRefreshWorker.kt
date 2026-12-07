package com.techkadak.appradar.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.techkadak.appradar.AppRadarApplication
import com.techkadak.appradar.R
import com.techkadak.appradar.data.update.AppUpdateChecker
import com.techkadak.appradar.data.update.AppUpdateState
import kotlinx.coroutines.flow.first

class DailyRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? AppRadarApplication ?: return Result.success()
        val repo = app.repository
        repo.ensureSeedCatalogLoaded()
        val syncResult = repo.syncFromBackendIfConfigured()
        val notifPrefs = repo.prefs.notificationPrefs.first()
        val info = syncResult.getOrNull()
        if (info != null && info.hasUpdate && notifPrefs.catalogUpdatesEnabled) {
            postNotification(
                channelId = CHANNEL_CATALOG,
                title = "TechKadak Catalog Updated",
                body = info.summary
            )
        }

        // In-app update check: notify even when the app is closed.
        runCatching {
            val updater = AppUpdateChecker(applicationContext)
            updater.checkForUpdate()
            val st = updater.state.value
            if (st is AppUpdateState.Available && notifPrefs.catalogUpdatesEnabled) {
                postNotification(
                    channelId = CHANNEL_CATALOG,
                    title = "TechKadak Update Available",
                    body = "v${st.latestVersion} is ready — open the app to download & install."
                )
            }
        }
        return Result.success()
    }

    private fun postNotification(channelId: String, title: String, body: String) {
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(channelId.hashCode(), notif) }
    }

    companion object {
        const val CHANNEL_DAILY10 = "tk_daily10"
        const val CHANNEL_CATALOG = "tk_catalog"

        fun createChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_DAILY10, "Daily 10 Apps", NotificationManager.IMPORTANCE_DEFAULT)
                )
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_CATALOG, "Catalog & Release Updates", NotificationManager.IMPORTANCE_LOW)
                )
            }
        }
    }
}
