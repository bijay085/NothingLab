package dev.personal.glyphlab

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

/**
 * Receives WhatsApp notification events without reading notification text or message content.
 * Notification access must be enabled by the user in Android Settings.
 */
class WhatsAppNotificationService : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        when (sbn.packageName) {
            WHATSAPP_PACKAGE -> {
                PatternStore(applicationContext).triggerWhatsAppNotification()
                Log.d(TAG, "WhatsApp notification triggered the WhatsApp Glyph")
            }
            GMAIL_PACKAGE -> {
                PatternStore(applicationContext).triggerGmailNotification()
                Log.d(TAG, "Gmail notification triggered the Gmail Glyph")
            }
            INSTAGRAM_PACKAGE -> {
                PatternStore(applicationContext).triggerInstagramNotification()
                Log.d(TAG, "Instagram notification triggered the Instagram Glyph")
            }
            FACEBOOK_PACKAGE -> {
                PatternStore(applicationContext).triggerFacebookNotification()
                Log.d(TAG, "Facebook notification triggered the Facebook Glyph")
            }
            MESSENGER_PACKAGE -> {
                PatternStore(applicationContext).triggerMessengerNotification()
                Log.d(TAG, "Messenger notification triggered the Messenger Glyph")
            }
            DISCORD_PACKAGE -> {
                PatternStore(applicationContext).triggerDiscordNotification()
                Log.d(TAG, "Discord notification triggered the Discord Glyph")
            }
            GOOGLE_PACKAGE -> {
                PatternStore(applicationContext).triggerGoogleNotification()
                Log.d(TAG, "Google notification triggered the Google Glyph")
            }
            XBOX_PACKAGE -> {
                PatternStore(applicationContext).triggerXboxNotification()
                Log.d(TAG, "Xbox notification triggered the Xbox Glyph")
            }
            YOUTUBE_PACKAGE -> {
                PatternStore(applicationContext).triggerYoutubeNotification()
                Log.d(TAG, "YouTube notification triggered the YouTube Glyph")
            }
            REDDIT_PACKAGE -> {
                PatternStore(applicationContext).triggerRedditNotification()
                Log.d(TAG, "Reddit notification triggered the Reddit Glyph")
            }
            VIBER_PACKAGE -> {
                PatternStore(applicationContext).triggerViberNotification()
                Log.d(TAG, "Viber notification triggered the Viber Glyph")
            }
            OUTLOOK_PACKAGE -> {
                PatternStore(applicationContext).triggerOutlookNotification()
                Log.d(TAG, "Outlook notification triggered the Outlook Glyph")
            }
            X_PACKAGE -> {
                PatternStore(applicationContext).triggerXNotification()
                Log.d(TAG, "X notification triggered the X Glyph")
            }
        }
    }

    private companion object {
        const val TAG = "WhatsAppGlyph"
        const val WHATSAPP_PACKAGE = "com.whatsapp"
        const val GMAIL_PACKAGE = "com.google.android.gm"
        const val INSTAGRAM_PACKAGE = "com.instagram.android"
        const val FACEBOOK_PACKAGE = "com.facebook.katana"
        const val MESSENGER_PACKAGE = "com.facebook.orca"
        const val DISCORD_PACKAGE = "com.discord"
        const val GOOGLE_PACKAGE = "com.google.android.googlequicksearchbox"
        const val XBOX_PACKAGE = "com.microsoft.xboxone"
        const val YOUTUBE_PACKAGE = "com.google.android.youtube"
        const val REDDIT_PACKAGE = "com.reddit.frontpage"
        const val VIBER_PACKAGE = "com.viber.voip"
        const val OUTLOOK_PACKAGE = "com.microsoft.office.outlook"
        const val X_PACKAGE = "com.twitter.android"
    }
}
