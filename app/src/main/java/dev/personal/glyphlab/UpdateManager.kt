package dev.personal.glyphlab

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.FileProvider
import androidx.core.content.edit
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class AvailableUpdate(
    val version: String,
    val notes: String?,
    val apkUrl: String,
)

internal enum class UpdateCheckStatus {
    Idle,
    Checking,
    UpToDate,
    UpdateAvailable,
    Failed,
}

/**
 * Owns the update flow outside the Activity: release checks, verified APK download progress and
 * install intent. State survives rotation and does not leak the old Activity.
 */
object UpdateManager {
    private const val TAG = "UpdateManager"
    private const val UPDATE_APK_PREFIX = "NothingLab-"
    private const val STALE_UPDATE_APK_MS = 60L * 60L * 1000L
    private const val CHECK_INTERVAL_MS = 30L * 60L * 1000L

    private val lock = Any()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _progress = MutableStateFlow(UpdateProgress())
    val progress: StateFlow<UpdateProgress> = _progress.asStateFlow()
    private val _availableUpdate = MutableStateFlow<AvailableUpdate?>(null)
    internal val availableUpdate: StateFlow<AvailableUpdate?> = _availableUpdate.asStateFlow()
    private val _checking = MutableStateFlow(false)
    val checking: StateFlow<Boolean> = _checking.asStateFlow()
    private val _checkStatus = MutableStateFlow(UpdateCheckStatus.Idle)
    internal val checkStatus: StateFlow<UpdateCheckStatus> = _checkStatus.asStateFlow()

    private var currentJobId = 0
    private var cancelRequested = false

    /** Fetches the latest GitHub release and publishes it when it is newer than the installed app. */
    fun check(context: Context, force: Boolean = false) {
        if (_checking.value) return
        val prefs = UpdateCheckWorker.prefs(context)
        val now = System.currentTimeMillis()
        val hasResult = _checkStatus.value == UpdateCheckStatus.UpToDate ||
            _checkStatus.value == UpdateCheckStatus.UpdateAvailable
        if (!force && hasResult && now - prefs.getLong(UpdateCheckWorker.KEY_LAST_CHECK, 0L) < CHECK_INTERVAL_MS) return
        prefs.edit { putLong(UpdateCheckWorker.KEY_LAST_CHECK, now) }
        _checking.value = true
        _checkStatus.value = UpdateCheckStatus.Checking
        val appContext = context.applicationContext
        scope.launch {
            try {
                val latest = fetchLatestRelease()
                val installed = try {
                    appContext.packageManager
                        .getPackageInfo(appContext.packageName, PackageManager.PackageInfoFlags.of(0))
                        .versionName.orEmpty()
                } catch (e: Exception) {
                    Log.w(TAG, "Could not read installed version", e)
                    ""
                }
                val hasUpdate = isVersionNewer(installed, latest.version)
                _availableUpdate.value = if (hasUpdate) {
                    AvailableUpdate(
                        version = latest.version,
                        notes = latest.notes.ifBlank { null },
                        apkUrl = latest.apkUrl,
                    )
                } else {
                    null
                }
                _checkStatus.value = if (hasUpdate) {
                    UpdateCheckStatus.UpdateAvailable
                } else {
                    UpdateCheckStatus.UpToDate
                }
            } catch (e: java.util.concurrent.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Could not check for updates", e)
                _availableUpdate.value = null
                _checkStatus.value = UpdateCheckStatus.Failed
            } finally {
                _checking.value = false
            }
        }
    }

    /** Starts downloading the available update; checks again when nothing is known yet. */
    fun install(context: Context) {
        val update = _availableUpdate.value
        if (update == null) {
            check(context)
            return
        }
        start(context, update.apkUrl, update.version)
    }

    fun start(context: Context, downloadUrl: String, version: String) {
        val jobId: Int
        synchronized(lock) {
            if (_progress.value.phase == UpdateProgress.Phase.Downloading) return
            cancelRequested = false
            currentJobId += 1
            jobId = currentJobId
            _progress.value = UpdateProgress(UpdateProgress.Phase.Downloading)
        }
        val appContext = context.applicationContext
        Thread(
            { download(jobId, appContext, downloadUrl, version) },
            "update-download",
        ).start()
    }

    fun cancel() {
        synchronized(lock) {
            if (_progress.value.phase != UpdateProgress.Phase.Downloading) return
            cancelRequested = true
            _progress.value = UpdateProgress(UpdateProgress.Phase.Cancelled)
        }
    }

    /** Deletes update APKs and partial downloads left behind by earlier sessions. */
    fun cleanStaleDownloads(context: Context) {
        deleteDownloads(context.applicationContext.cacheDir, STALE_UPDATE_APK_MS, includeParts = true)
    }

    private fun isCancelled(jobId: Int): Boolean = synchronized(lock) {
        jobId != currentJobId || cancelRequested
    }

    private fun publish(jobId: Int, progress: UpdateProgress) {
        synchronized(lock) {
            if (jobId == currentJobId) _progress.value = progress
        }
    }

    private fun download(
        jobId: Int,
        context: Context,
        downloadUrl: String,
        version: String,
    ) {
        var connection: HttpURLConnection? = null
        var partFile: File? = null
        try {
            val expectedSha256 = fetchExpectedSha256(downloadUrl)
            if (isCancelled(jobId)) throw CancellationException()
            connection = URL(downloadUrl).openConnection() as HttpURLConnection
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("APK download failed: ${connection.responseCode}")
            }
            val safeVersion = version.replace(Regex("[^A-Za-z0-9._-]"), "_")
            // Only ever keep the APK being installed now.
            deleteDownloads(context.cacheDir, olderThanMs = 0L)
            val apkFile = File(context.cacheDir, "$UPDATE_APK_PREFIX${safeVersion}.apk")
            val part = File(context.cacheDir, apkFile.name + ".part.$jobId").also { partFile = it }
            val total = connection.contentLengthLong
            var downloaded = 0L
            var lastShown = 0L
            val digest = MessageDigest.getInstance("SHA-256")
            connection.inputStream.use { input ->
                part.outputStream().use { output ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        if (isCancelled(jobId)) throw CancellationException()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastShown >= 150L) {
                            lastShown = now
                            publish(
                                jobId,
                                UpdateProgress(UpdateProgress.Phase.Downloading, downloaded, total),
                            )
                        }
                    }
                }
            }
            if (isCancelled(jobId)) throw CancellationException()
            if (total > 0 && downloaded != total) throw java.io.IOException("Download ended early")
            val actualSha256 = digest.digest().joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
            if (!MessageDigest.isEqual(expectedSha256.toByteArray(), actualSha256.toByteArray())) {
                throw IllegalStateException("Could not verify the update: file checksum does not match.")
            }
            if (!part.renameTo(apkFile)) throw java.io.IOException("Could not save the update")
            publish(jobId, UpdateProgress(UpdateProgress.Phase.Installing, downloaded, total))
            launchInstaller(jobId, context, apkFile)
        } catch (_: CancellationException) {
            partFile?.delete()
            publish(jobId, UpdateProgress(UpdateProgress.Phase.Cancelled))
        } catch (e: Exception) {
            partFile?.delete()
            if (isCancelled(jobId)) {
                publish(jobId, UpdateProgress(UpdateProgress.Phase.Cancelled))
            } else {
                Log.w(TAG, "Could not download update", e)
                val reason = when {
                    e is java.net.UnknownHostException ||
                        e is java.net.SocketTimeoutException ||
                        e is java.net.SocketException ->
                        "Connection lost. Check your internet and try again."
                    e.message?.startsWith("Could not verify the update") == true -> e.message.orEmpty()
                    else -> "Could not download the update. Try again."
                }
                publish(jobId, UpdateProgress(UpdateProgress.Phase.Failed, message = reason))
            }
        } finally {
            connection?.disconnect()
        }
    }

    /** Fetches the SHA-256 published next to the release APK by the release workflow. */
    private fun fetchExpectedSha256(apkUrl: String): String {
        val connection = URL("$apkUrl.sha256").openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException(
                    "Could not verify the update: checksum is unavailable (${connection.responseCode}).",
                )
            }
            val text = connection.inputStream.bufferedReader().use { it.readText() }
            return Regex("[a-fA-F0-9]{64}").find(text)?.value?.lowercase()
                ?: throw IllegalStateException("Could not verify the update: checksum is invalid.")
        } catch (e: IllegalStateException) {
            throw e
        } catch (e: Exception) {
            throw IllegalStateException("Could not verify the update: checksum could not be downloaded.", e)
        } finally {
            connection.disconnect()
        }
    }

    /** Deletes downloaded update APKs. [olderThanMs] keeps a just-downloaded APK the installer may read. */
    private fun deleteDownloads(dir: File, olderThanMs: Long, includeParts: Boolean = false) {
        val cutoff = System.currentTimeMillis() - olderThanMs
        dir.listFiles { file ->
            val isUpdate = file.name.startsWith(UPDATE_APK_PREFIX) &&
                (file.name.endsWith(".apk") || (includeParts && file.name.contains(".part.")))
            file.isFile && isUpdate && file.lastModified() <= cutoff
        }?.forEach { it.delete() }
    }

    private fun launchInstaller(jobId: Int, context: Context, apkFile: File) {
        mainHandler.post {
            try {
                val apkUri = FileProvider.getUriForFile(
                    context,
                    "dev.personal.glyphlab.fileprovider",
                    apkFile,
                )
                context.startActivity(
                    Intent(Intent.ACTION_VIEW)
                        .setDataAndType(apkUri, "application/vnd.android.package-archive")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            } catch (e: Exception) {
                Log.w(TAG, "Could not open APK installer", e)
                publish(
                    jobId,
                    UpdateProgress(
                        UpdateProgress.Phase.Failed,
                        message = "Could not open the installer. Try again.",
                    ),
                )
            }
        }
    }
}
