package dev.personal.glyphlab

import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Turns new notifications from supported apps into notification Glyphs. Only the package name
 * and flags are looked at, never the notification text. Needs Notification access.
 */
class GlyphNotificationService : NotificationListenerService() {
    private val patternStore by lazy(LazyThreadSafetyMode.NONE) { PatternStore(applicationContext) }

    /** Last trigger time per app, to collapse bursts (message + group summary, quick edits). */
    private val lastTriggerAt = HashMap<String, Long>()

    /** Without this, a dropped listener stays dropped and notification Glyphs silently stop. */
    override fun onListenerDisconnected() {
        runCatching { requestRebind(ComponentName(this, GlyphNotificationService::class.java)) }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification, rankingMap: RankingMap?) {
        val glyphId = TARGETS[sbn.packageName] ?: return
        if (isNewAlert(sbn, rankingMap)) patternStore.triggerNotification(glyphId)
    }

    /**
     * Once the user opens or swipes away the app's last notification, its Glyph has done its job:
     * stop it instead of playing out the full length. App-side cancels (edits, re-posts) don't count.
     */
    override fun onNotificationRemoved(sbn: StatusBarNotification, rankingMap: RankingMap?, reason: Int) {
        val glyphId = TARGETS[sbn.packageName] ?: return
        if (reason != REASON_CLICK && reason != REASON_CANCEL && reason != REASON_CANCEL_ALL) return
        val stillShowing = runCatching {
            activeNotifications.any { TARGETS[it.packageName] == glyphId && !it.isOngoing }
        }.getOrDefault(false)
        if (!stillShowing) patternStore.clearNotification(glyphId)
    }

    /**
     * Only real new alerts: skips notifications Do Not Disturb hides or that arrive silently (a
     * low-importance channel), ongoing background notifications (sync, backups, media) except
     * calls, and repeats from the same app within [BURST_WINDOW_MS] (a message usually posts
     * both itself and its group summary; edits re-post the same notification).
     */
    private fun isNewAlert(sbn: StatusBarNotification, rankingMap: RankingMap?): Boolean {
        if (sbn.isOngoing && sbn.notification.category != Notification.CATEGORY_CALL) return false
        val ranking = Ranking()
        if (rankingMap != null && rankingMap.getRanking(sbn.key, ranking)) {
            if (!ranking.matchesInterruptionFilter()) return false
            if (ranking.importance < NotificationManager.IMPORTANCE_DEFAULT) return false
        }
        val now = SystemClock.elapsedRealtime()
        val last = lastTriggerAt[sbn.packageName]
        if (last != null && now - last < BURST_WINDOW_MS) return false
        lastTriggerAt[sbn.packageName] = now
        return true
    }

    private companion object {
        const val BURST_WINDOW_MS = 1_500L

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
