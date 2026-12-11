package com.phoenix.nothingwidget.widgets.utility

import android.content.Context
import android.text.format.DateFormat
import android.widget.RemoteViews
import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.widgets.weather.WeatherLocationStore
import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan
import kotlinx.coroutines.runBlocking

// -------------------------------------------------------------- Moon phase

object MoonWidget : SimpleWidget {
    private const val SYNODIC_DAYS = 29.530588853
    private const val NEW_MOON_REFERENCE_MS = 947_182_440_000L // 2000-01-06 18:14 UTC
    private const val DAY_MS = 86_400_000.0
    private val names = listOf(
        "NEW MOON", "WAXING CRESCENT", "FIRST QUARTER", "WAXING GIBBOUS",
        "FULL MOON", "WANING GIBBOUS", "LAST QUARTER", "WANING CRESCENT",
    )

    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        val age = (((System.currentTimeMillis() - NEW_MOON_REFERENCE_MS) / DAY_MS) % SYNODIC_DAYS + SYNODIC_DAYS) % SYNODIC_DAYS
        val phase = ((age / SYNODIC_DAYS * 8) + 0.5).toInt() % 8
        val illumination = ((1 - cos(2 * PI * age / SYNODIC_DAYS)) / 2 * 100).toInt()
        val daysToFull = (SYNODIC_DAYS / 2 - age + SYNODIC_DAYS) % SYNODIC_DAYS
        val daysToNew = (SYNODIC_DAYS - age) % SYNODIC_DAYS
        val next = if (daysToFull <= daysToNew) "FULL IN ${daysToFull.toInt() + 1}D" else "NEW IN ${daysToNew.toInt() + 1}D"
        return RemoteViews(context.packageName, R.layout.widget_moon).apply {
            // U+1F311..U+1F318 are the eight moon-phase emoji, in cycle order.
            setTextViewText(R.id.moon_icon, String(Character.toChars(0x1F311 + phase)))
            setTextViewText(R.id.moon_name, names[phase])
            setTextViewText(R.id.moon_detail, "$illumination% · $next")
        }
    }
}

class MoonReceiver : SimpleWidgetReceiver() {
    override val widget = MoonWidget
    override val refreshIntervalMs = 6L * 3_600_000L
}

// ---------------------------------------------------------- Sunrise/sunset

object SunWidget : SimpleWidget {
    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        // Uses the location the Weather widget already saved, so no new permission.
        val coordinates = runBlocking { WeatherLocationStore.coordinates(context) }
        val dayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val rise = coordinates?.let { eventMillis(it.latitude, it.longitude, dayStart, rising = true) }
        val set = coordinates?.let { eventMillis(it.latitude, it.longitude, dayStart, rising = false) }
        val format = DateFormat.getTimeFormat(context)
        return RemoteViews(context.packageName, R.layout.widget_sun).apply {
            setTextViewText(R.id.sun_rise, rise?.let { format.format(Date(it)) } ?: "--:--")
            setTextViewText(R.id.sun_set, set?.let { format.format(Date(it)) } ?: "--:--")
            setTextViewText(
                R.id.sun_footer,
                if (rise != null && set != null) {
                    val minutes = ((set - rise) / 60_000).toInt()
                    "DAY LENGTH ${minutes / 60}H ${minutes % 60}M"
                } else {
                    "OPEN THE WEATHER WIDGET TO SET LOCATION"
                },
            )
        }
    }

    /** Sunrise/sunset for the local day starting at [dayStart], or null (polar day/night). */
    private fun eventMillis(lat: Double, lon: Double, dayStart: Calendar, rising: Boolean): Long? {
        val utcMidnight = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(dayStart.get(Calendar.YEAR), dayStart.get(Calendar.MONTH), dayStart.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
        val utHours = sunEventUtHours(lat, lon, dayStart.get(Calendar.DAY_OF_YEAR), rising) ?: return null
        val raw = utcMidnight + (utHours * 3_600_000).toLong()
        // The UT result can land on the neighbouring day for far-east/west zones; pick the
        // copy closest to a typical local sunrise (06:00) or sunset (18:00).
        val target = dayStart.timeInMillis + (if (rising) 6 else 18) * 3_600_000L
        return (-1..1).map { raw + it * 86_400_000L }.minByOrNull { kotlin.math.abs(it - target) }
    }

    /** "Sunrise/Sunset Algorithm" from the Almanac for Computers (official zenith 90.833). */
    private fun sunEventUtHours(lat: Double, lon: Double, dayOfYear: Int, rising: Boolean): Double? {
        fun rad(deg: Double) = deg * PI / 180
        fun deg(rad: Double) = rad * 180 / PI
        fun norm(value: Double, range: Double) = ((value % range) + range) % range

        val lngHour = lon / 15
        val t = dayOfYear + ((if (rising) 6 else 18) - lngHour) / 24
        val meanAnomaly = 0.9856 * t - 3.289
        val trueLongitude = norm(
            meanAnomaly + 1.916 * sin(rad(meanAnomaly)) + 0.020 * sin(rad(2 * meanAnomaly)) + 282.634,
            360.0,
        )
        var rightAscension = norm(deg(atan(0.91764 * tan(rad(trueLongitude)))), 360.0)
        // Put the right ascension in the same quadrant as the true longitude.
        rightAscension += floor(trueLongitude / 90) * 90 - floor(rightAscension / 90) * 90
        rightAscension /= 15
        val sinDec = 0.39782 * sin(rad(trueLongitude))
        val cosDec = cos(asin(sinDec))
        val cosHour = (cos(rad(90.833)) - sinDec * sin(rad(lat))) / (cosDec * cos(rad(lat)))
        if (cosHour > 1 || cosHour < -1) return null
        val hour = (if (rising) 360 - deg(acos(cosHour)) else deg(acos(cosHour))) / 15
        val localMeanTime = hour + rightAscension - 0.06571 * t - 6.622
        return norm(localMeanTime - lngHour, 24.0)
    }
}

class SunReceiver : SimpleWidgetReceiver() {
    override val widget = SunWidget
    override val refreshIntervalMs = 6L * 3_600_000L
}
