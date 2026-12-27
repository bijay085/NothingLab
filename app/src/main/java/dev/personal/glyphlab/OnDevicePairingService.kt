package dev.personal.glyphlab

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.phoenix.nothingwidget.R
import io.github.muntashirakon.adb.android.AdbMdns
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class OnDevicePairingStage {
    IDLE,
    WAITING,
    READY,
    PAIRING,
    CONNECTING,
    APPLYING,
    SUCCESS,
    FAILED,
    CANCELLED,
}

internal object OnDevicePairingSession {
    private val _stage = MutableStateFlow(OnDevicePairingStage.IDLE)
    val stage = _stage.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private val _requiresCode = MutableStateFlow(true)
    val requiresCode = _requiresCode.asStateFlow()

    internal fun update(
        stage: OnDevicePairingStage,
        message: String? = null,
        requiresCode: Boolean? = null,
    ) {
        _stage.value = stage
        _message.value = message
        if (requiresCode != null) _requiresCode.value = requiresCode
    }

    internal fun reset(requiresCode: Boolean = true) {
        _requiresCode.value = requiresCode
        update(OnDevicePairingStage.IDLE, null)
    }
}

/**
 * Keeps a pairing prompt in the notification shade while the user stays in Settings,
 * then pairs, finds the Wireless debugging port, and updates the Nothing OS key apps.
 */
class OnDevicePairingService : Service() {
    companion object {
        private const val TAG = "OnDevicePairing"
        private const val CHANNEL_ID = "essential_key_pairing"
        private const val NOTIFICATION_ID = 4302
        private const val KEY_REPLY_CODE = "pairing_code"
        private const val EXTRA_OPERATION = "operation"
        private const val EXTRA_PAIRING_PORT = "pairing_port"
        private const val ACTION_START = "dev.personal.glyphlab.action.START_KEY_PAIRING"
        private const val ACTION_REPLY = "dev.personal.glyphlab.action.KEY_PAIRING_REPLY"
        private const val ACTION_CANCEL = "dev.personal.glyphlab.action.CANCEL_KEY_PAIRING"
        private const val REQUEST_OPEN = 4303
        private const val REQUEST_REPLY = 4304
        private const val REQUEST_CANCEL = 4305
        private const val CONNECT_TIMEOUT_MS = 20_000L
        private const val IDLE_TIMEOUT_MS = 5 * 60_000L

        internal fun start(context: Context, operation: StockKeyAppOperation) {
            val intent = Intent(context, OnDevicePairingService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_OPERATION, operation.name)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        internal fun stop(context: Context) {
            try {
                context.stopService(Intent(context, OnDevicePairingService::class.java))
            } catch (_: RuntimeException) {
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())
    private val notificationManager by lazy { getSystemService(NotificationManager::class.java) }
    private val prefs by lazy { OnDeviceAdbPrefs(this) }

    private var operation = StockKeyAppOperation.DISABLE
    private var active = false
    private var completed = false
    private var pairingInProgress = false
    private var paired = false
    private var applying = false
    private var pairingPort: Int? = null
    private var connectPort: Int? = null
    private var pairingDiscovery: AdbMdns? = null
    private var connectDiscovery: AdbMdns? = null
    private var connectTimeout: Job? = null

    private val idleTimeout = Runnable {
        if (!completed && !pairingInProgress && !applying) {
            fail("Pairing timed out. Open Nothing Lab and try again.")
        }
    }

    override fun onCreate() {
        super.onCreate()
        notificationManager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Essential Key pairing",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Shows the pairing prompt and setup result"
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            },
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> handleStart(intent)
            ACTION_REPLY -> handleReply(intent)
            ACTION_CANCEL -> cancelAndStop()
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        connectTimeout?.cancel()
        stopDiscoveryInternal()
        scope.cancel()
        if (!completed && active) {
            OnDevicePairingSession.update(OnDevicePairingStage.CANCELLED, null)
            if (canNotify()) notificationManager.cancel(NOTIFICATION_ID)
        }
        active = false
        super.onDestroy()
    }

    private fun handleStart(intent: Intent?) {
        val requested = parseOperation(intent)
        if (active && !completed && requested == operation) return
        if (active || completed) cleanupRun()
        operation = requested
        active = true
        completed = false
        pairingInProgress = false
        val knownPaired = prefs.paired
        paired = knownPaired
        applying = false
        pairingPort = null
        connectPort = null
        OnDevicePairingSession.update(
            OnDevicePairingStage.WAITING,
            null,
            requiresCode = !knownPaired,
        )
        startForegroundCompat(buildWaitingNotification(null))
        startDiscovery()
        scheduleIdleTimeout()
    }

    private fun handleReply(intent: Intent) {
        operation = parseOperation(intent)
        val newlyActive = !active
        if (newlyActive) {
            active = true
            completed = false
            pairingInProgress = false
            paired = false
            applying = false
            OnDevicePairingSession.update(OnDevicePairingStage.WAITING, null)
        }
        startForegroundCompat(buildProgressNotification("Pairing…", "Keep the pairing popup open."))
        if (newlyActive) {
            startDiscovery()
            scheduleIdleTimeout()
        }

        val code = replyCode(intent)?.filter { it.isDigit() }.orEmpty()
        val port = intent.getIntExtra(EXTRA_PAIRING_PORT, -1).takeIf { it > 0 } ?: pairingPort
        if (code.length != 6) {
            if (port != null) {
                showReady(port, "That code was not 6 digits. Tap Reply and try again.")
            } else {
                val message = "Enter the 6-digit code from Wireless debugging."
                OnDevicePairingSession.update(OnDevicePairingStage.WAITING, message)
                notifyOngoing(buildWaitingNotification(message))
            }
            return
        }
        if (port == null) {
            val message = "Wireless debugging is not ready. Open Pair device with pairing code again."
            OnDevicePairingSession.update(OnDevicePairingStage.WAITING, message)
            notifyOngoing(buildWaitingNotification(message))
            return
        }
        if (completed || pairingInProgress || paired) return

        pairingInProgress = true
        pairingPort = port
        OnDevicePairingSession.update(OnDevicePairingStage.PAIRING, null)
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { OnDeviceAdb.pair(applicationContext, port, code) }
            }
            pairingInProgress = false
            if (result.isSuccess) {
                prefs.paired = true
                paired = true
                pairingPort = null
                stopPairingDiscovery()
                OnDevicePairingSession.update(
                    OnDevicePairingStage.CONNECTING,
                    null,
                    requiresCode = false,
                )
                notifyOngoing(
                    buildProgressNotification("Finishing setup…", "Keep Wireless debugging on."),
                )
                scheduleConnectTimeout()
                tryApply()
            } else {
                Log.w(TAG, "Pairing failed", result.exceptionOrNull())
                val message = "Pairing failed. Open Pair device with pairing code again, then reply with the new code."
                OnDevicePairingSession.update(OnDevicePairingStage.WAITING, message)
                notifyOngoing(buildWaitingNotification(message))
                ensurePairingDiscovery()
            }
        }
    }

    private fun onPairingPort(port: Int) {
        if (completed || paired || pairingInProgress) return
        if (port > 0) {
            if (pairingPort == port && OnDevicePairingSession.stage.value == OnDevicePairingStage.READY) return
            pairingPort = port
            showReady(port, null)
        } else {
            pairingPort = null
            if (OnDevicePairingSession.stage.value == OnDevicePairingStage.READY) {
                OnDevicePairingSession.update(OnDevicePairingStage.WAITING, null)
                notifyOngoing(buildWaitingNotification(null))
            }
        }
    }

    private fun showReady(port: Int, message: String?) {
        pairingPort = port
        OnDevicePairingSession.update(OnDevicePairingStage.READY, message)
        notifyOngoing(buildReadyNotification(port, message))
    }

    private fun onConnectPort(port: Int) {
        if (completed) return
        if (port > 0) {
            connectPort = port
            if (paired) tryApply()
        } else if (!applying) {
            connectPort = null
        }
    }

    private fun tryApply() {
        if (completed || applying || !paired) return
        val port = connectPort ?: return
        applying = true
        connectTimeout?.cancel()
        connectTimeout = null
        OnDevicePairingSession.update(OnDevicePairingStage.APPLYING, null)
        notifyOngoing(buildApplyingNotification(operation))
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    OnDeviceAdb.applyStockKeyAppOperation(applicationContext, operation, port)
                }
            }
            if (result.isSuccess) {
                prefs.lastPort = port
                completed = true
                active = false
                applying = false
                handler.removeCallbacks(idleTimeout)
                OnDevicePairingSession.update(OnDevicePairingStage.SUCCESS, null)
                finishWithSuccess()
            } else {
                val error = result.exceptionOrNull()
                Log.w(TAG, "Applying key app change failed", error)
                applying = false
                val needsPairing = (error as? OnDeviceAdbException)?.needsPairing == true
                if (needsPairing) {
                    prefs.paired = false
                    paired = false
                    val message = "Pairing expired. Open Wireless debugging, tap Pair device with pairing code, then reply with the new code."
                    OnDevicePairingSession.update(
                        OnDevicePairingStage.WAITING,
                        message,
                        requiresCode = true,
                    )
                    notifyOngoing(buildWaitingNotification(message))
                    ensurePairingDiscovery()
                    scheduleIdleTimeout()
                } else {
                    val message = (error as? OnDeviceAdbException)?.message
                        ?: "Couldn't finish setup. Open Nothing Lab and try again."
                    fail(message)
                }
            }
        }
    }

    private fun scheduleConnectTimeout() {
        connectTimeout?.cancel()
        connectTimeout = scope.launch {
            delay(CONNECT_TIMEOUT_MS)
            if (!completed && paired && !applying && connectPort == null) {
                fail("Paired, but the Wireless debugging port was not found. Open Nothing Lab and try again.")
            }
        }
    }

    private fun finishWithSuccess() {
        val title = when (operation) {
            StockKeyAppOperation.DISABLE -> "Nothing OS key apps are off"
            StockKeyAppOperation.RESTORE -> "Nothing OS key apps are back on"
        }
        val text = when (operation) {
            StockKeyAppOperation.DISABLE -> "Nothing Lab's press actions now work on the Essential Key. You can turn off Wireless debugging."
            StockKeyAppOperation.RESTORE -> "Nothing OS opens its own screens for the Essential Key again. You can turn off Wireless debugging."
        }
        removeForeground()
        if (canNotify()) notificationManager.notify(NOTIFICATION_ID, buildFinalNotification(title, text))
        stopSelf()
    }

    private fun fail(message: String) {
        if (completed) return
        completed = true
        active = false
        cleanupRun()
        OnDevicePairingSession.update(OnDevicePairingStage.FAILED, message)
        removeForeground()
        if (canNotify()) {
            notificationManager.notify(NOTIFICATION_ID, buildFinalNotification("Couldn't finish setup", message))
        }
        stopSelf()
    }

    private fun cancelAndStop() {
        completed = true
        active = false
        cleanupRun()
        OnDevicePairingSession.update(OnDevicePairingStage.CANCELLED, null)
        removeForeground()
        if (canNotify()) notificationManager.cancel(NOTIFICATION_ID)
        stopSelf()
    }

    private fun removeForeground() {
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: RuntimeException) {
        }
    }

    private fun cleanupRun() {
        handler.removeCallbacks(idleTimeout)
        connectTimeout?.cancel()
        connectTimeout = null
        stopDiscoveryInternal()
        pairingPort = null
        connectPort = null
        pairingInProgress = false
        applying = false
    }

    private fun startDiscovery() {
        ensurePairingDiscovery()
        ensureConnectDiscovery()
    }

    private fun ensurePairingDiscovery() {
        if (pairingDiscovery != null || paired) return
        pairingDiscovery = AdbMdns(
            applicationContext,
            AdbMdns.SERVICE_TYPE_TLS_PAIRING,
        ) { _, port ->
            handler.post { onPairingPort(port) }
        }.also { it.start() }
    }

    private fun ensureConnectDiscovery() {
        if (connectDiscovery != null) return
        connectDiscovery = AdbMdns(
            applicationContext,
            AdbMdns.SERVICE_TYPE_TLS_CONNECT,
        ) { _, port ->
            handler.post { onConnectPort(port) }
        }.also { it.start() }
    }

    private fun stopPairingDiscovery() {
        pairingDiscovery?.stop()
        pairingDiscovery = null
    }

    private fun stopDiscoveryInternal() {
        pairingDiscovery?.stop()
        pairingDiscovery = null
        connectDiscovery?.stop()
        connectDiscovery = null
    }

    private fun scheduleIdleTimeout() {
        handler.removeCallbacks(idleTimeout)
        handler.postDelayed(idleTimeout, IDLE_TIMEOUT_MS)
    }

    private fun startForegroundCompat(notification: Notification) {
        startForeground(
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
        )
    }

    private fun notifyOngoing(notification: Notification) {
        if (canNotify()) notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun canNotify(): Boolean =
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun parseOperation(intent: Intent?): StockKeyAppOperation {
        val raw = intent?.getStringExtra(EXTRA_OPERATION) ?: return operation
        return StockKeyAppOperation.entries.firstOrNull { it.name == raw } ?: operation
    }

    private fun replyCode(intent: Intent): String? {
        val results = RemoteInput.getResultsFromIntent(intent) ?: return null
        return results.getCharSequence(KEY_REPLY_CODE)?.toString()
    }

    private fun buildWaitingNotification(message: String?): Notification {
        val text = message ?: if (!OnDevicePairingSession.requiresCode.value) {
            "Turn on Wireless debugging to finish. Nothing Lab handles the rest."
        } else {
            "In Settings, open Developer options > Wireless debugging, turn it on, and tap Pair device with pairing code."
        }
        return baseBuilder("Waiting for Wireless debugging", text)
            .addAction(R.drawable.ic_launcher_monochrome, "Cancel", cancelIntent())
            .build()
    }

    private fun buildReadyNotification(port: Int, message: String?): Notification {
        val text = message
            ?: "Tap Reply and enter the 6-digit code shown in Wireless debugging."
        return baseBuilder("Enter pairing code", text)
            .addAction(buildReplyAction(port))
            .addAction(R.drawable.ic_launcher_monochrome, "Cancel", cancelIntent())
            .build()
    }

    private fun buildProgressNotification(title: String, text: String): Notification {
        return baseBuilder(title, text)
            .setProgress(0, 0, true)
            .addAction(R.drawable.ic_launcher_monochrome, "Cancel", cancelIntent())
            .build()
    }

    private fun buildApplyingNotification(operation: StockKeyAppOperation): Notification {
        val title = when (operation) {
            StockKeyAppOperation.DISABLE -> "Turning off Nothing OS key apps…"
            StockKeyAppOperation.RESTORE -> "Turning Nothing OS key apps back on…"
        }
        return buildProgressNotification(title, "Keep Wireless debugging on for a moment.")
    }

    private fun buildFinalNotification(title: String, text: String): Notification {
        return baseBuilder(title, text)
            .setOngoing(false)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .build()
    }

    private fun baseBuilder(title: String, text: String): NotificationCompat.Builder {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openAppIntent())
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setOngoing(true)
            .setAutoCancel(false)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
    }

    private fun openAppIntent(): PendingIntent {
        val intent = Intent(this, NothingLabActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            this,
            REQUEST_OPEN,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun buildReplyAction(port: Int): NotificationCompat.Action {
        val intent = Intent(this, OnDevicePairingService::class.java).apply {
            action = ACTION_REPLY
            putExtra(EXTRA_OPERATION, operation.name)
            putExtra(EXTRA_PAIRING_PORT, port)
        }
        val pending = PendingIntent.getForegroundService(
            this,
            REQUEST_REPLY,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
        val input = RemoteInput.Builder(KEY_REPLY_CODE)
            .setLabel("6-digit code")
            .setAllowFreeFormInput(true)
            .build()
        return NotificationCompat.Action.Builder(R.drawable.ic_launcher_monochrome, "Reply", pending)
            .addRemoteInput(input)
            .setAllowGeneratedReplies(false)
            .build()
    }

    private fun cancelIntent(): PendingIntent {
        val intent = Intent(this, OnDevicePairingService::class.java).setAction(ACTION_CANCEL)
        return PendingIntent.getService(
            this,
            REQUEST_CANCEL,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
