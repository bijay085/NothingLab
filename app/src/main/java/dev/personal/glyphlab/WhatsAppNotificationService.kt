package dev.personal.glyphlab

import android.app.Notification
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Receives WhatsApp notification events without reading notification text or message content.
 * Notification access must be enabled by the user in Android Settings.
 */
class WhatsAppNotificationService : NotificationListenerService() {
    private val patternStore by lazy(LazyThreadSafetyMode.NONE) { PatternStore(applicationContext) }

    /** Last trigger time per app, to collapse bursts (message + group summary, quick edits). */
    private val lastTriggerAt = HashMap<String, Long>()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val target = TARGETS[sbn.packageName] ?: return
        if (!isNewAlert(sbn)) return
        patternStore.triggerNotification(target.notificationId)
    }

    /**
     * Filters out posts that aren't a new alert for the user, so the Glyph animation (and its
     * preference writes) only runs once per real notification:
     * - ongoing background notifications ("Checking for new messages", backups, media),
     *   except calls;
     * - bursts from the same app within [BURST_WINDOW_MS]: a new message usually posts both
     *   the message and its group summary, and edits/progress re-post the same notification.
     */
    private fun isNewAlert(sbn: StatusBarNotification): Boolean {
        if (sbn.isOngoing && sbn.notification.category != Notification.CATEGORY_CALL) return false
        val now = SystemClock.elapsedRealtime()
        val last = lastTriggerAt[sbn.packageName]
        if (last != null && now - last < BURST_WINDOW_MS) return false
        lastTriggerAt[sbn.packageName] = now
        return true
    }

    private class Target(val notificationId: String, val label: String)

    private companion object {
        const val TAG = "WhatsAppGlyph"
        const val BURST_WINDOW_MS = 1_500L

        val TARGETS: Map<String, Target> = mapOf(
            "com.whatsapp" to Target("whatsapp_notification", "WhatsApp"),
            "com.google.android.gm" to Target("gmail_notification", "Gmail"),
            "com.instagram.android" to Target("instagram_notification", "Instagram"),
            "com.facebook.katana" to Target("facebook_notification", "Facebook"),
            "com.facebook.orca" to Target("messenger_notification", "Messenger"),
            "com.discord" to Target("discord_notification", "Discord"),
            "com.google.android.googlequicksearchbox" to Target("google_notification", "Google"),
            "com.microsoft.xboxone" to Target("xbox_notification", "Xbox"),
            "com.google.android.youtube" to Target("youtube_notification", "YouTube"),
            "com.reddit.frontpage" to Target("reddit_notification", "Reddit"),
            "com.viber.voip" to Target("viber_notification", "Viber"),
            "com.microsoft.office.outlook" to Target("outlook_notification", "Outlook"),
            "com.twitter.android" to Target("x_notification", "X"),
            // Phone (3) apps
            "tv.twitch.android.app" to Target("twitch_notification", "Twitch"),
            "com.linkedin.android" to Target("linkedin_notification", "LinkedIn"),
            "com.zhiliaoapp.musically" to Target("tiktok_notification", "TikTok"),
            "com.ss.android.ugc.trill" to Target("tiktok_notification", "TikTok"),
            "org.telegram.messenger" to Target("telegram_notification", "Telegram"),
            "org.telegram.messenger.web" to Target("telegram_notification", "Telegram"),
            "com.microsoft.teams" to Target("teams_notification", "Teams"),
            "com.spotify.music" to Target("spotify_notification", "Spotify"),
            "com.instagram.barcelona" to Target("threads_notification", "Threads"),
            "com.phonepe.app" to Target("phonepe_notification", "PhonePe"),
            "com.snapchat.android" to Target("snapchat_notification", "Snapchat"),
        )
    }
}
