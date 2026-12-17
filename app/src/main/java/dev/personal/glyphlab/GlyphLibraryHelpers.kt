package dev.personal.glyphlab
import com.phoenix.nothingwidget.ui.theme.FloatingBarInset
import android.app.TimePickerDialog
import android.widget.Toast
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.text.format.DateUtils
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.phoenix.nothingwidget.ui.components.LibraryRow
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.phoenix.nothingwidget.ui.FilterSheetRow
import com.phoenix.nothingwidget.ui.components.PrimaryActionButton
import com.phoenix.nothingwidget.ui.components.SecondaryActionButton
import com.phoenix.nothingwidget.ui.theme.AppTheme

internal val NOTIFICATION_GLYPH_IDS get() = GlyphPatterns.notificationIds
internal val TRIGGER_GLYPH_IDS get() = GlyphPatterns.triggerIds
internal val MAIN_FILTER_TABS = listOf("All", "Favorites", "Animated", "Static")

internal val EXTRA_FILTER_TABS get() = listOfNotNull("Notification".takeIf { NOTIFICATION_GLYPH_IDS.isNotEmpty() }, "Trigger")

internal fun glyphDescription(entry: GlyphPatterns.Entry): String = when (entry.id) {
    "gen_static_alien" -> "A playful face with a bright blink."
    "gen_aurora" -> "Slow bands of light drift across the matrix."
    "gen_bar_chart" -> "Bars rise and fall like a live reading."
    "gen_hero_bat" -> "Wings spread and fold in a quick night flight."
    "gen_bounce" -> "A small spark rebounds across the display."
    "gen_bouncing_ball" -> "A bright point follows a bouncing path."
    "gen_breathing" -> "The light expands and softens in a calm rhythm."
    "gen_butterfly" -> "Wings open and close in a gentle flutter."
    "gen_candle" -> "A tiny flame flickers with uneven light."
    "gen_checker" -> "The grid switches between contrasting patterns."
    "gen_chomper" -> "A hungry shape snaps through the matrix."
    "gen_coin_flip" -> "A coin spins through a bright side change."
    "gen_comet" -> "A glowing tail sweeps across the display."
    "gen_constellation" -> "Stars appear one by one across the dark."
    "gen_cradle" -> "A soft arc rocks from side to side."
    "gen_diamonds" -> "Diamond points expand into a sparkling pattern."
    "gen_diagonal_wipe" -> "Light sweeps cleanly from corner to corner."
    "gen_dice" -> "Faces change like a rolling die."
    "gen_dot_loader" -> "Dots advance in a compact loading loop."
    "gen_dot_ring" -> "A single point circles an open ring."
    "gen_dot_wave" -> "Dots travel across the matrix in a wave."
    "gen_ecg" -> "A sharp pulse traces a heartbeat line."
    "gen_equalizer" -> "Vertical levels move like a music meter."
    "gen_fire" -> "Flames flicker upward in uneven bursts."
    "gen_fireworks" -> "Bright sparks burst outward and fade."
    "gen_flower" -> "Petals unfold from the center."
    "gen_gear" -> "Teeth turn around a compact center."
    "gen_helix" -> "Two bright strands twist around each other."
    "gen_hourglass" -> "Light falls from the upper chamber below."
    "gen_jellyfish" -> "A soft body drifts with trailing tentacles."
    "gen_lightning" -> "A bright strike cuts across the matrix."
    "gen_lighthouse" -> "A narrow beam sweeps around a beacon."
    "gen_meteor_shower" -> "Several bright trails fall through the display."
    "gen_static_paper_boat" -> "A folded sail over a little paper hull."
    "gen_static_cactus" -> "A desert cactus with stepped arms."
    "gen_crab_walk" -> "A little crab sidesteps on alternating feet."
    "gen_drawbridge" -> "Two bridge decks lift and settle in sync."
    "gen_static_mushroom" -> "A spotted cap on a short stem."
    "gen_static_anchor" -> "A ring and curved arms around a straight shank."
    "gen_static_chess_knight" -> "A stepped horse profile on a chess base."
    "gen_owl_blink" -> "An owl briefly closes its eyes."
    "gen_elevator_doors" -> "Two doors slide open and meet again."
    "gen_windsock" -> "A striped windsock bends on its pole."
    "gen_kite" -> "A diamond kite sways while its wavy tail dances."
    "gen_fireflies" -> "Small glowing lights drift and pulse in the dark."
    "gen_hot_air_balloon" -> "A striped balloon bobs gently with a flickering burner."
    "gen_snail" -> "A little snail glides along with its spiral shell."
    "gen_compass" -> "A compass needle rocks gently around north."
    "gen_astronaut" -> "A floating astronaut waves slowly in orbit."
    "gen_caped_hero" -> "A caped figure soars past with a flowing cape."
    "gen_potion" -> "A round potion flask bubbles as bright bubbles rise."
    "gen_flamingo" -> "A long-necked flamingo balances on one leg and sways."
    "gen_night_train" -> "A small train passes through the night."
    "gen_orbit" -> "A bright point circles its center."
    "gen_pinwheel" -> "Four blades rotate around a quiet center."
    "gen_plasma_flow" -> "Soft currents flow through the whole matrix."
    "gen_pong" -> "A ball moves between two defending bars."
    "gen_pulse_ring" -> "A ring expands from a single bright point."
    "gen_radar" -> "A scanning beam searches around the center."
    "gen_rain" -> "Drops fall in staggered vertical lines."
    "gen_rainy_cloud" -> "A cloud releases a short passing shower."
    "gen_refresh" -> "The light loops around like a refresh symbol."
    "gen_ripples" -> "Rings spread outward from a central touch."
    "gen_scanline" -> "A bright line scans from top to bottom."
    "gen_signal_bars" -> "Signal levels climb and settle again."
    "gen_snake" -> "A bright trail winds across the grid."
    "gen_snowfall" -> "Small flakes drift down at different speeds."
    "gen_spinner" -> "A compact spinner turns around its center."
    "gen_spiral" -> "A spiral draws itself from the center outward."
    "gen_sun" -> "Rays brighten and fade around a warm center."
    "gen_through" -> "A clean streak travels across the matrix."
    "gen_traffic_light" -> "Three signal states change from top to bottom."
    "gen_tunnel" -> "Layers pull inward toward a deep center."
    "gen_twinkle" -> "Small points appear and fade like stars."
    "gen_waves" -> "Curved bands roll across like open water."
    "gen_wifi" -> "Signal arcs build outward from the center."
    "gen_wind" -> "Thin streams sweep in one direction."
    "gen_zigzag" -> "A sharp line travels through each angle."
    "custom" -> "Draw and save a pattern for your Glyph."
    "custom_animation" -> "Use a personal animation from your collection."
    "live_clock" -> "Keeps the display synced with the current time."
    "charging_trigger" -> "Shows while charging and follows the battery limit."
    "work_notification_trigger" -> "Runs during your saved work-time window."
    "coffee_trigger" -> "Reminds you during your saved coffee break."
    "cigarette_puff_trigger" -> "Marks a scheduled pause with a short pulse."
    "weight_training_trigger" -> "Runs during your saved training window."
    "night_night_trigger" -> "Marks your saved bedtime window."
    "water_reminder_trigger" -> "Prompts you during your water reminder window."
    "reminder_trigger" -> "Shows the reminder event at its scheduled time."
    "whatsapp_notification" -> "Identifies new WhatsApp alerts."
    "gmail_notification" -> "Identifies incoming Gmail alerts."
    "instagram_notification" -> "Identifies new Instagram activity."
    "facebook_notification" -> "Identifies incoming Facebook activity."
    "messenger_notification" -> "Identifies new Messenger messages."
    "discord_notification" -> "Identifies new Discord messages."
    "google_notification" -> "Identifies alerts from Google services."
    "xbox_notification" -> "Identifies new Xbox activity."
    "youtube_notification" -> "Identifies new YouTube activity."
    "reddit_notification" -> "Identifies new Reddit activity."
    "viber_notification" -> "Identifies new Viber messages."
    "outlook_notification" -> "Identifies incoming Outlook mail."
    "x_notification" -> "Identifies new activity on X."
    "twitch_notification" -> "Identifies Twitch activity and updates."
    "linkedin_notification" -> "Identifies new LinkedIn activity."
    "tiktok_notification" -> "Identifies new TikTok activity."
    "telegram_notification" -> "Identifies new Telegram messages."
    "teams_notification" -> "Identifies new Teams messages."
    "spotify_notification" -> "Identifies Spotify playback alerts."
    "threads_notification" -> "Identifies new Threads activity."
    "phonepe_notification" -> "Identifies new PhonePe activity."
    "snapchat_notification" -> "Identifies new Snapchat activity."
    "messages_notification" -> "Identifies new Messages alerts."
    "phone_notification" -> "Identifies incoming phone calls."
    "calendar_notification" -> "Identifies calendar reminders."
    "slack_notification" -> "Identifies new Slack messages."
    "signal_notification" -> "Identifies new Signal messages."
    "paytm_notification" -> "Identifies new Paytm activity."
    "amazon_notification" -> "Identifies Amazon order updates."
    "pinterest_notification" -> "Identifies new Pinterest activity."
    "netflix_notification" -> "Identifies Netflix activity."
    "zoom_notification" -> "Identifies incoming Zoom alerts."
    "skype_notification" -> "Identifies new Skype messages."
    "uber_notification" -> "Identifies Uber trip updates."
    "github_notification" -> "Identifies GitHub activity and updates."
    "meet_notification" -> "Identifies Google Meet alerts."
    else -> "A personal light design for the Glyph matrix."
}

internal fun parseTriggerWindows(value: String): List<Pair<Int, Int>> =
    parseWindows(value).ifEmpty { listOf(7 * 60 to 7 * 60 + 30) }

internal fun formatTriggerTime(minutes: Int): String {
    val hour24 = (minutes / 60) % 24
    val minute = minutes % 60
    val suffix = if (hour24 < 12) "AM" else "PM"
    val hour12 = when (val hour = hour24 % 12) {
        0 -> 12
        else -> hour
    }
    return "%d:%02d %s".format(hour12, minute, suffix)
}

internal val DAY_NAMES = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

/** The trigger's first time window ("+N" for more) and its days; for charging, the stop level. */
internal fun triggerScheduleTags(store: PatternStore, id: String): List<String> {
    if (id == PatternStore.CHARGING_TRIGGER) return listOf("Stops at ${store.chargingLimit}%")
    val windows = parseTriggerWindows(store.triggerSetting(id))
    val (start, end) = windows.first()
    val more = if (windows.size > 1) " +${windows.size - 1}" else ""
    val mask = store.triggerDays(id)
    val days = when (mask) {
        PatternStore.ALL_DAYS -> "Every day"
        0b0011111 -> "Weekdays"
        0b1100000 -> "Weekends"
        else -> DAY_NAMES.filterIndexed { day, _ -> mask and (1 shl day) != 0 }.joinToString(", ")
    }
    return listOf("${formatTriggerTime(start)}–${formatTriggerTime(end)}$more", days)
}

/** Time of the last eligible alert, independent of whether playback completed. */
internal fun notificationStatus(lastShownAt: Long): String {
    if (lastShownAt <= 0L) return "No alerts yet"
    val now = System.currentTimeMillis()
    if (now - lastShownAt < DateUtils.MINUTE_IN_MILLIS) return "Last alert just now"
    val ago = DateUtils.getRelativeTimeSpanString(
        lastShownAt, now, DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE,
    )
    return "Last alert $ago"
}

internal fun encodeTriggerWindows(windows: List<Pair<Int, Int>>): String =
    windows.joinToString(",") { (start, end) ->
        "%02d:%02d-%02d:%02d".format(start / 60, start % 60, end / 60, end % 60)
    }
