package dev.personal.glyphlab

import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.phoenix.nothingwidget.widgets.utility.GlyphStatusWidget
import com.phoenix.nothingwidget.widgets.utility.MediaWidget

/**
 * Turns new notifications from supported apps into notification Glyphs. Only the package name
 * and flags are looked at, never the notification text. Needs Notification access.
 */
class GlyphNotificationService : NotificationListenerService() {
    private val patternStore by lazy(LazyThreadSafetyMode.NONE) { PatternStore(applicationContext) }

    /** Last trigger time per Glyph, including when multiple packages map to it. */
    private val lastTriggerAt = HashMap<String, Long>()
    /** Recent eligible notification keys, bounded so a long-lived listener cannot grow forever. */
    private val postedKeys = object : LinkedHashMap<String, Boolean>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean =
            size > MAX_POSTED_KEYS
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val mediaControllers = HashMap<MediaSession.Token, MediaController>()
    private var mediaListenerRegistered = false
    private val mediaControllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) { MediaWidget.refresh(applicationContext) }
        override fun onMetadataChanged(metadata: MediaMetadata?) { MediaWidget.refresh(applicationContext) }
        override fun onSessionDestroyed() { MediaWidget.refresh(applicationContext) }
    }
    private val activeSessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        val tokens: Set<MediaSession.Token> =
            controllers?.map { it.sessionToken }?.toSet() ?: emptySet()
        updateMediaControllers(tokens)
        MediaWidget.refresh(applicationContext)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        listenForMediaSessions()
        MediaWidget.refresh(applicationContext)
    }

    /** Without this, a dropped listener stays dropped and notification Glyphs silently stop. */
    override fun onListenerDisconnected() {
        stopListeningForMediaSessions()
        MediaWidget.refresh(applicationContext)
        postedKeys.clear()
        lastTriggerAt.clear()
        runCatching { requestRebind(ComponentName(this, GlyphNotificationService::class.java)) }
    }

    override fun onDestroy() {
        stopListeningForMediaSessions()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification, rankingMap: RankingMap?) {
        val glyphId = glyphFor(sbn.packageName) ?: return
        val isUpdate = sbn.key in postedKeys
        val onlyAlertOnce = sbn.notification.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0
        if (isUpdate && onlyAlertOnce) return
        if (!canAlert(sbn, rankingMap)) return
        postedKeys[sbn.key] = true
        val now = SystemClock.elapsedRealtime()
        val last = lastTriggerAt[glyphId]
        if (last != null && now - last < BURST_WINDOW_MS && patternStore.activeNotificationId() == glyphId) return
        patternStore.triggerNotification(glyphId)
        lastTriggerAt[glyphId] = now
        GlyphStatusWidget.refresh(applicationContext)
    }

    /**
     * Once the user opens or swipes away the app's last notification, its Glyph has done its job:
     * stop it instead of playing out the full length. App-side cancels (edits, re-posts) don't count.
     */
    override fun onNotificationRemoved(sbn: StatusBarNotification, rankingMap: RankingMap?, reason: Int) {
        val glyphId = glyphFor(sbn.packageName) ?: return
        postedKeys.remove(sbn.key)
        if (reason != REASON_CLICK && reason != REASON_CANCEL && reason != REASON_CANCEL_ALL) return
        if (patternStore.activeNotificationId() != glyphId) return
        val stillShowing = runCatching {
            activeNotifications.any {
                it.key != sbn.key && glyphFor(it.packageName) == glyphId && canAlert(it, rankingMap)
            }
        }.getOrNull() ?: return
        if (!stillShowing) {
            patternStore.clearNotification(glyphId)
            GlyphStatusWidget.refresh(applicationContext)
        }
    }

    /** The user's own choice for an app wins over the built-in one. */
    private fun glyphFor(packageName: String): String? =
        patternStore.appGlyphs()[packageName] ?: TARGETS[packageName]

    /** Watches media session changes so the Media widget stays current instead of polling. */
    private fun listenForMediaSessions() {
        val manager = getSystemService(MediaSessionManager::class.java) ?: return
        val component = ComponentName(this, GlyphNotificationService::class.java)
        if (!mediaListenerRegistered) {
            runCatching {
                manager.addOnActiveSessionsChangedListener(activeSessionsListener, component, mainHandler)
            }.onSuccess {
                mediaListenerRegistered = true
            }.onFailure {
                Log.w("GlyphNotificationService", "Could not watch media sessions", it)
            }
        }
        val tokens = runCatching {
            manager.getActiveSessions(component).map { it.sessionToken }.toSet()
        }.getOrDefault(emptySet())
        updateMediaControllers(tokens)
    }

    private fun updateMediaControllers(tokens: Set<MediaSession.Token>) {
        val removed = mediaControllers.keys.filter { it !in tokens }
        for (token in removed) {
            val controller = mediaControllers.remove(token) ?: continue
            runCatching { controller.unregisterCallback(mediaControllerCallback) }
        }
        for (token in tokens) {
            if (token in mediaControllers) continue
            val controller = runCatching { MediaController(applicationContext, token) }.getOrNull() ?: continue
            mediaControllers[token] = controller
            runCatching { controller.registerCallback(mediaControllerCallback, mainHandler) }
        }
    }

    private fun stopListeningForMediaSessions() {
        if (mediaListenerRegistered) {
            runCatching {
                getSystemService(MediaSessionManager::class.java)
                    ?.removeOnActiveSessionsChangedListener(activeSessionsListener)
            }
            mediaListenerRegistered = false
        }
        mediaControllers.values.forEach { controller ->
            runCatching { controller.unregisterCallback(mediaControllerCallback) }
        }
        mediaControllers.clear()
    }

    private fun canAlert(sbn: StatusBarNotification, rankingMap: RankingMap?): Boolean {
        val notification = sbn.notification
        if (sbn.isOngoing && notification.category != Notification.CATEGORY_CALL) return false
        if (sbn.isGroup) {
            val summary = notification.flags and Notification.FLAG_GROUP_SUMMARY != 0
            if (summary && notification.groupAlertBehavior == Notification.GROUP_ALERT_CHILDREN) return false
            if (!summary && notification.groupAlertBehavior == Notification.GROUP_ALERT_SUMMARY) return false
        }
        val ranking = Ranking()
        if (rankingMap != null && rankingMap.getRanking(sbn.key, ranking)) {
            if (!ranking.matchesInterruptionFilter()) return false
            if (ranking.importance < NotificationManager.IMPORTANCE_DEFAULT) return false
        }
        return true
    }

    private companion object {
        const val BURST_WINDOW_MS = 1_500L
        const val MAX_POSTED_KEYS = 256

        /** App package -> its notification Glyph id (an id in [GlyphPatterns.notificationIds]). */
        val TARGETS: Map<String, String> = mapOf(
            "com.whatsapp" to "whatsapp_notification",
            "com.google.android.gm" to "gmail_notification",
            "com.instagram.android" to "instagram_notification",
            "com.facebook.katana" to "facebook_notification",
            "com.facebook.orca" to "messenger_notification",
            "com.discord" to "discord_notification",
            "com.google.android.googlequicksearchbox" to "google_notification",
            "com.microsoft.xboxone" to "xbox_notification",
            "com.google.android.youtube" to "youtube_notification",
            "com.reddit.frontpage" to "reddit_notification",
            "com.viber.voip" to "viber_notification",
            "com.microsoft.office.outlook" to "outlook_notification",
            "com.twitter.android" to "x_notification",
            "com.github.android" to "github_notification",
            "com.google.android.apps.tachyon" to "meet_notification",
            // Phone (3) apps
            "tv.twitch.android.app" to "twitch_notification",
            "com.linkedin.android" to "linkedin_notification",
            "com.zhiliaoapp.musically" to "tiktok_notification",
            "com.ss.android.ugc.trill" to "tiktok_notification",
            "org.telegram.messenger" to "telegram_notification",
            "org.telegram.messenger.web" to "telegram_notification",
            "com.microsoft.teams" to "teams_notification",
            "com.spotify.music" to "spotify_notification",
            "com.instagram.barcelona" to "threads_notification",
            "com.phonepe.app" to "phonepe_notification",
            "com.snapchat.android" to "snapchat_notification",
            "com.google.android.apps.messaging" to "messages_notification",
            "com.google.android.dialer" to "phone_notification",
            "com.android.server.telecom" to "phone_notification",
            "com.google.android.calendar" to "calendar_notification",
            "com.Slack" to "slack_notification",
            "org.thoughtcrime.securesms" to "signal_notification",
            "net.one97.paytm" to "paytm_notification",
            "in.amazon.mShop.android.shopping" to "amazon_notification",
            "com.amazon.mShop.android.shopping" to "amazon_notification",
            "com.pinterest" to "pinterest_notification",
            "com.netflix.mediaclient" to "netflix_notification",
            "us.zoom.videomeetings" to "zoom_notification",
            "com.skype.raider" to "skype_notification",
            "com.ubercab" to "uber_notification",
        )
    }
}
