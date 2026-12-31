package com.launchermaster.control

import android.Manifest
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class ControlApp : Application() {
    val store by lazy { SessionStore(this) }
    val api by lazy { Api(store) }

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Recuperar cuentas", NotificationManager.IMPORTANCE_HIGH)
        )
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "revisar", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<CheckWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
        )
    }

    fun notifyRecovery(recovery: Recovery) {
        val allowed = android.os.Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!allowed) return
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        NotificationManagerCompat.from(this).notify(
            recovery.id.toInt(),
            NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Quieren recuperar una cuenta")
                .setContentText("${recovery.username} · ${recovery.device}")
                .setContentIntent(open)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
        )
    }

    private companion object {
        const val CHANNEL = "recuperar"
    }
}

/** Pregunta cada 15 minutos si hay solicitudes nuevas y avisa una vez por cada una */
class CheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as ControlApp
        if (app.api.session?.twoStep != true) return Result.success()
        return try {
            newRequests(app.api.recoveries(), app.store.lastNotified).forEach {
                app.notifyRecovery(it)
                app.store.lastNotified = maxOf(app.store.lastNotified, it.id)
            }
            Result.success()
        } catch (e: ApiError) {
            if (e.status >= 500) Result.retry() else Result.success()
        } catch (_: java.io.IOException) {
            Result.retry()
        }
    }
}

internal fun newRequests(all: List<Recovery>, lastId: Long): List<Recovery> =
    all.filter { it.status == "pending" && it.id > lastId }.sortedBy { it.id }
