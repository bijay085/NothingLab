package dev.personal.glyphlab

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.edit
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.phoenix.nothingwidget.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit
import org.json.JSONObject

internal const val RELEASE_URL = "https://api.github.com/repos/bijay085/NothingLab/releases/latest"

/** The newest published release that has an APK attached. */
internal data class LatestRelease(
    val version: String,
    val notes: String,
    val apkUrl: String,
)

/** Blocking GitHub API call; run on a background dispatcher. Throws on failure or when no APK exists. */
internal fun fetchLatestRelease(): LatestRelease {
    val connection = URL(RELEASE_URL).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        if (connection.responseCode !in 200..299) error("Release check failed: ${connection.responseCode}")
        val release = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        val version = release.getString("tag_name").removePrefix("v")
        val notes = release.optString("body", "")
        val assets = release.getJSONArray("assets")
        val apk = (0 until assets.length())
            .map { assets.getJSONObject(it) }
            .firstOrNull { asset ->
                val name = asset.getString("name")
                name.startsWith("NothingLab-") && name.endsWith(".apk")
            }
            ?: error("Release APK is not available")
        return LatestRelease(
            version = version,
            notes = notes,
            apkUrl = apk.getString("browser_download_url"),
        )
    } finally {
        connection.disconnect()
    }
}

/** True when [latest] (e.g. "0.5.1") is a higher version than [current]. */
internal fun isVersionNewer(current: String, latest: String): Boolean {
    val currentParts = current.split(".").map { it.toIntOrNull() ?: 0 }
    val latestParts = latest.split(".").map { it.toIntOrNull() ?: 0 }
    for (index in 0 until maxOf(currentParts.size, latestParts.size)) {
        val currentPart = currentParts.getOrElse(index) { 0 }
        val latestPart = latestParts.getOrElse(index) { 0 }
        if (latestPart != currentPart) return latestPart > currentPart
    }
    return false
}

/** What the in-app update download is doing right now; the settings dialog shows it. */
data class UpdateProgress(
    val phase: Phase = Phase.Idle,
    val downloaded: Long = 0L,
    val total: Long = -1L,
    val message: String? = null,
) {
    enum class Phase { Idle, Downloading, Installing, Failed, Cancelled }

    /** 0f..1f, or null while the size is not known yet. */
    val fraction: Float? get() = if (total > 0) (downloaded.toFloat() / total).coerceIn(0f, 1f) else null
}

/**
 * Every few hours, while online, checks the latest GitHub release and shows one notification per new
 * version. Tapping it opens the app, where the update can be downloaded and installed.
 */
class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val latest = try {
            withContext(Dispatchers.IO) { fetchLatestRelease() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return Result.retry()
        }

        val installed = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            .versionName.orEmpty()
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (isVersionNewer(installed, latest.version) && prefs.getString(KEY_NOTIFIED, null) != latest.version) {
            // Only remember the version once the notification really went out, so a missing
            // notification permission does not swallow it.
            if (notify(context, latest.version)) prefs.edit { putString(KEY_NOTIFIED, latest.version) }
        }
        return Result.success()
    }

    /** Returns true when the notification was posted. */
    private fun notify(context: Context, version: String): Boolean {
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return false
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "App updates", NotificationManager.IMPORTANCE_DEFAULT),
        )
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return false
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle("Nothing Lab $version is available")
            .setContentText("Open the app to download and install the update.")
            .setContentIntent(
                PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
        return true
    }

    companion object {
        private const val UNIQUE = "update_check"
        private const val CHANNEL_ID = "app_updates"
        private const val NOTIFICATION_ID = 4001
        private const val PREFS = "update_check"
        private const val KEY_NOTIFIED = "notified_version"
        const val KEY_LAST_CHECK = "last_check_ms"
        const val KEY_ASKED_PERMISSION = "asked_notification_permission"

        fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        /** Safe to call on every app start: an already scheduled check is kept as it is. */
        fun schedule(context: Context) {
            // shortcut: Android has no instant push without a server; polling every 3 h is the
            // fastest sensible rate (the system may delay it further in Doze).
            val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(3, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            // UPDATE (not KEEP) so installs that still have the old 12 h schedule switch to this one.
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(UNIQUE, ExistingPeriodicWorkPolicy.UPDATE, request)
        }
    }
}
