package com.phoenix.nothingwidget.ui.data

import android.content.Context
import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.ui.model.WidgetCategory
import com.phoenix.nothingwidget.ui.model.WidgetItem
import com.phoenix.nothingwidget.widgets.rectangular_clock.RectangularClockConfig
import com.phoenix.nothingwidget.widgets.rectangular_clock.RectangularClockCustomization
import com.phoenix.nothingwidget.widgets.rectangular_clock.RectangularClockWidgetReceiver
import com.phoenix.nothingwidget.widgets.round_clock.RoundClockConfig
import com.phoenix.nothingwidget.widgets.round_clock.RoundClockCustomization
import com.phoenix.nothingwidget.widgets.round_clock.RoundClockWidgetReceiver
import com.phoenix.nothingwidget.widgets.screen_time.ScreenTimeConfig
import com.phoenix.nothingwidget.widgets.screen_time.ScreenTimeCustomization
import com.phoenix.nothingwidget.widgets.screen_time.ScreenTimeWidgetReceiver
import com.phoenix.nothingwidget.widgets.screen_time_large.ScreenTimeLargeConfig
import com.phoenix.nothingwidget.widgets.screen_time_large.ScreenTimeLargeCustomization
import com.phoenix.nothingwidget.widgets.screen_time_large.ScreenTimeLargeWidgetReceiver
import com.phoenix.nothingwidget.widgets.device_health.DeviceHealthConfig
import com.phoenix.nothingwidget.widgets.device_health.DeviceHealthCustomization
import com.phoenix.nothingwidget.widgets.device_health.DeviceHealthWidgetReceiver
import com.phoenix.nothingwidget.widgets.bottle_flip.BottleFlipConfig
import com.phoenix.nothingwidget.widgets.bottle_flip.BottleFlipCustomization
import com.phoenix.nothingwidget.widgets.bottle_flip.BottleFlipWidgetReceiver
import com.phoenix.nothingwidget.widgets.fidget_spinner.FidgetSpinnerConfig
import com.phoenix.nothingwidget.widgets.fidget_spinner.FidgetSpinnerCustomization
import com.phoenix.nothingwidget.widgets.fidget_spinner.FidgetSpinnerWidgetReceiver
import com.phoenix.nothingwidget.widgets.quick_actions.QuickActionsConfig
import com.phoenix.nothingwidget.widgets.quick_actions.QuickActionsCustomization
import com.phoenix.nothingwidget.widgets.quick_actions.QuickActionsWidgetReceiver
import com.phoenix.nothingwidget.widgets.weather.WeatherConfig
import com.phoenix.nothingwidget.widgets.weather.WeatherCustomization
import com.phoenix.nothingwidget.widgets.weather.WeatherWidgetReceiver
import com.phoenix.nothingwidget.widgets.year_progress.YearProgressConfig
import com.phoenix.nothingwidget.widgets.year_progress.YearProgressCustomization
import com.phoenix.nothingwidget.widgets.year_progress.YearProgressWidgetReceiver
import com.phoenix.nothingwidget.widgets.focus_session.FocusSessionConfig
import com.phoenix.nothingwidget.widgets.focus_session.FocusSessionCustomization
import com.phoenix.nothingwidget.widgets.focus_session.FocusSessionWidgetReceiver
import com.phoenix.nothingwidget.widgets.calendar.CalendarAgendaConfig
import com.phoenix.nothingwidget.widgets.calendar.CalendarAgendaCustomization
import com.phoenix.nothingwidget.widgets.calendar.CalendarAgendaWidgetReceiver
import com.phoenix.nothingwidget.widgets.calendar.CalendarConfig
import com.phoenix.nothingwidget.widgets.calendar.CalendarCustomization
import com.phoenix.nothingwidget.widgets.calendar.CalendarWidgetReceiver

object WidgetCatalog {
    const val ID_ROUND_CLOCK = RoundClockConfig.WIDGET_ID
    const val ID_RECTANGULAR_CLOCK = RectangularClockConfig.WIDGET_ID
    const val ID_WEATHER = WeatherConfig.WIDGET_ID
    const val ID_SCREEN_TIME = ScreenTimeConfig.WIDGET_ID
    const val ID_SCREEN_TIME_LARGE = ScreenTimeLargeConfig.WIDGET_ID
    const val ID_QUICK_ACTIONS = QuickActionsConfig.WIDGET_ID
    const val ID_DEVICE_HEALTH = DeviceHealthConfig.WIDGET_ID
    const val ID_FIDGET_SPINNER = FidgetSpinnerConfig.WIDGET_ID
    const val ID_BOTTLE_FLIP = BottleFlipConfig.WIDGET_ID
    const val ID_CALENDAR = CalendarConfig.WIDGET_ID
    const val ID_CALENDAR_AGENDA = CalendarAgendaConfig.WIDGET_ID
    const val ID_YEAR_PROGRESS = YearProgressConfig.WIDGET_ID
    const val ID_FOCUS_SESSION = FocusSessionConfig.WIDGET_ID

    /** Description and tags come from each widget's own `res/xml/<widget>_meta.xml`. */
    fun all(context: Context): List<WidgetItem> {
        // This is the catalog's added date, not the time the catalog is read. Using the
        // current time here made every widget permanently appear as newly introduced.
        // Update this value only when a genuinely new widget batch is added.
        val catalogAddedAtMillis = 1796667300000L // 2026-12-08T00:00:00+05:45
        return listOf(
            WidgetItem(
                id = ID_ROUND_CLOCK,
                name = "Round Clock",
                category = WidgetCategory.Clock,
                metadata = WidgetMetadata.read(context, R.xml.round_clock_meta),
                addedAtMillis = catalogAddedAtMillis,
                providerClassName = RoundClockWidgetReceiver::class.java.name,
                previewResId = R.drawable.round_clock_preview,
                previewCircular = true,
                customization = RoundClockCustomization,
            ),
            WidgetItem(
                id = ID_RECTANGULAR_CLOCK,
                name = "Rectangular Clock",
                category = WidgetCategory.Clock,
                metadata = WidgetMetadata.read(context, R.xml.rectangular_clock_meta),
                addedAtMillis = catalogAddedAtMillis,
                providerClassName = RectangularClockWidgetReceiver::class.java.name,
                previewResId = R.drawable.rectangular_clock_preview,
                previewCircular = false,
                customization = RectangularClockCustomization,
            ),
            WidgetItem(
                id = ID_WEATHER,
                name = "Weather",
                category = WidgetCategory.Weather,
                metadata = WidgetMetadata.read(context, R.xml.weather_meta),
                addedAtMillis = catalogAddedAtMillis,
                providerClassName = WeatherWidgetReceiver::class.java.name,
                previewResId = R.drawable.weather_preview,
                previewCircular = false,
                customization = WeatherCustomization,
            ),
            WidgetItem(
                id = ID_SCREEN_TIME,
                name = "Screen Time",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.screen_time_meta),
                addedAtMillis = catalogAddedAtMillis,
                providerClassName = ScreenTimeWidgetReceiver::class.java.name,
                previewResId = R.drawable.screen_time_preview,
                previewCircular = false,
                customization = ScreenTimeCustomization,
            ),
            WidgetItem(
                id = ID_SCREEN_TIME_LARGE,
                name = "Screen Time Large",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.screen_time_large_meta),
                addedAtMillis = catalogAddedAtMillis,
                providerClassName = ScreenTimeLargeWidgetReceiver::class.java.name,
                previewResId = R.drawable.screen_time_large_preview,
                previewCircular = false,
                customization = ScreenTimeLargeCustomization,
            ),

            WidgetItem(
                id = ID_QUICK_ACTIONS,
                name = "Quick Actions",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.quick_actions_meta),
                addedAtMillis = catalogAddedAtMillis,
                providerClassName = QuickActionsWidgetReceiver::class.java.name,
                previewResId = R.drawable.quick_actions_preview,
                previewCircular = false,
                customization = QuickActionsCustomization,
            ),
            WidgetItem(
                id = ID_DEVICE_HEALTH,
                name = "Device Health",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.device_health_meta),
                addedAtMillis = catalogAddedAtMillis,
                providerClassName = DeviceHealthWidgetReceiver::class.java.name,
                previewResId = R.drawable.device_health_preview,
                previewCircular = false,
                customization = DeviceHealthCustomization,
            ),
            WidgetItem(
                id = ID_FIDGET_SPINNER,
                name = "Fidget Spinner",
                category = WidgetCategory.Character,
                metadata = WidgetMetadata.read(context, R.xml.fidget_spinner_meta),
                addedAtMillis = catalogAddedAtMillis,
                providerClassName = FidgetSpinnerWidgetReceiver::class.java.name,
                previewResId = R.drawable.fidget_spinner,
                previewCircular = false,
                customization = FidgetSpinnerCustomization,
            ),
            WidgetItem(
                id = ID_BOTTLE_FLIP,
                name = "Bottle Flip",
                category = WidgetCategory.Character,
                metadata = WidgetMetadata.read(context, R.xml.bottle_flip_meta),
                addedAtMillis = catalogAddedAtMillis,
                providerClassName = BottleFlipWidgetReceiver::class.java.name,
                previewResId = R.drawable.bottle_flip,
                previewCircular = false,
                customization = BottleFlipCustomization,
            ),
            WidgetItem(
                id = ID_CALENDAR,
                name = "Calendar",
                category = WidgetCategory.Calendar,
                metadata = WidgetMetadata.read(context, R.xml.calendar_meta),
                addedAtMillis = catalogAddedAtMillis,
                providerClassName = CalendarWidgetReceiver::class.java.name,
                previewResId = R.drawable.calendar_preview,
                previewCircular = false,
                customization = CalendarCustomization,
            ),
            WidgetItem(
                id = ID_CALENDAR_AGENDA,
                name = "Agenda Calendar",
                category = WidgetCategory.Calendar,
                metadata = WidgetMetadata.read(context, R.xml.calendar_agenda_meta),
                addedAtMillis = catalogAddedAtMillis,
                providerClassName = CalendarAgendaWidgetReceiver::class.java.name,
                previewResId = R.drawable.calendar_agenda_preview,
                previewCircular = false,
                customization = CalendarAgendaCustomization,
            ),
            WidgetItem(
                id = ID_YEAR_PROGRESS,
                name = "Year Progress",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.year_progress_meta),
                addedAtMillis = catalogAddedAtMillis,
                providerClassName = YearProgressWidgetReceiver::class.java.name,
                previewResId = R.drawable.year_progress_preview,
                previewCircular = false,
                customization = YearProgressCustomization,
            ),
            WidgetItem(
                id = ID_FOCUS_SESSION,
                name = "Focus Session",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.focus_session_meta),
                addedAtMillis = catalogAddedAtMillis,
                providerClassName = FocusSessionWidgetReceiver::class.java.name,
                previewResId = R.drawable.focus_session_preview,
                previewCircular = false,
                customization = FocusSessionCustomization,
            ),
        )
    }
}
