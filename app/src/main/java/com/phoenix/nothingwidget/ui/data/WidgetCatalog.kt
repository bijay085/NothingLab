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
import com.phoenix.nothingwidget.widgets.utility.BatteryReceiver
import com.phoenix.nothingwidget.widgets.utility.CountdownReceiver
import com.phoenix.nothingwidget.widgets.utility.CounterReceiver
import com.phoenix.nothingwidget.widgets.utility.DayProgressReceiver
import com.phoenix.nothingwidget.widgets.utility.EightBallReceiver
import com.phoenix.nothingwidget.widgets.utility.GlyphClockReceiver
import com.phoenix.nothingwidget.widgets.utility.HabitReceiver
import com.phoenix.nothingwidget.widgets.utility.QuoteReceiver
import com.phoenix.nothingwidget.widgets.utility.WaterReceiver
import com.phoenix.nothingwidget.widgets.utility.Connect4Receiver
import com.phoenix.nothingwidget.widgets.utility.DiceReceiver
import com.phoenix.nothingwidget.widgets.utility.MemoryReceiver
import com.phoenix.nothingwidget.widgets.utility.Game2048Receiver
import com.phoenix.nothingwidget.widgets.utility.SnakeReceiver
import com.phoenix.nothingwidget.widgets.utility.HiLoReceiver
import com.phoenix.nothingwidget.widgets.utility.RpsReceiver
import com.phoenix.nothingwidget.widgets.utility.TicTacToeReceiver
import com.phoenix.nothingwidget.widgets.utility.GlyphListReceiver
import com.phoenix.nothingwidget.widgets.utility.GlyphStatusReceiver
import com.phoenix.nothingwidget.widgets.utility.MediaReceiver
import com.phoenix.nothingwidget.widgets.utility.MoonReceiver
import com.phoenix.nothingwidget.widgets.utility.NextEventReceiver
import com.phoenix.nothingwidget.widgets.utility.NoteReceiver
import com.phoenix.nothingwidget.widgets.utility.StopwatchReceiver
import com.phoenix.nothingwidget.widgets.utility.StorageReceiver
import com.phoenix.nothingwidget.widgets.utility.SunReceiver
import com.phoenix.nothingwidget.widgets.utility.WorldClockReceiver
import com.phoenix.nothingwidget.widgets.month_progress.MonthProgressConfig
import com.phoenix.nothingwidget.widgets.month_progress.MonthProgressWidgetReceiver
import com.phoenix.nothingwidget.widgets.year_progress.YearProgressConfig
import com.phoenix.nothingwidget.widgets.year_progress.YearProgressWidgetReceiver
import com.phoenix.nothingwidget.widgets.focus_session.FocusSessionConfig
import com.phoenix.nothingwidget.widgets.focus_session.FocusSessionCustomization
import com.phoenix.nothingwidget.widgets.focus_session.FocusSessionWidgetReceiver
import com.phoenix.nothingwidget.widgets.calendar.CalendarAgendaConfig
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
    const val ID_MONTH_PROGRESS = MonthProgressConfig.WIDGET_ID
    const val ID_FOCUS_SESSION = FocusSessionConfig.WIDGET_ID

    /** Description and tags come from each widget's own `res/xml/<widget>_meta.xml`. */
    fun all(context: Context): List<WidgetItem> {
        // This is the catalog's added date, not the time the catalog is read. Using the
        // current time here made every widget permanently appear as newly introduced.
        // Update this value only when a genuinely new widget batch is added.
        val catalogAddedAtMillis = 1793470500000L // 2026-11-01T00:00:00+05:45
        // Month Progress was added later, so it (alone) shows under "Newly Introduced".
        val monthProgressAddedAtMillis = 1797358500000L // 2026-12-16T00:00:00+05:45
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
            ),
            WidgetItem(
                id = ID_MONTH_PROGRESS,
                name = "Month Progress",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.month_progress_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = MonthProgressWidgetReceiver::class.java.name,
                previewResId = R.drawable.month_progress_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "battery_widget",
                name = "Battery",
                category = WidgetCategory.Battery,
                metadata = WidgetMetadata.read(context, R.xml.battery_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = BatteryReceiver::class.java.name,
                previewResId = R.drawable.battery_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "world_clock_widget",
                name = "World Clock",
                category = WidgetCategory.Clock,
                metadata = WidgetMetadata.read(context, R.xml.world_clock_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = WorldClockReceiver::class.java.name,
                previewResId = R.drawable.world_clock_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "moon_widget",
                name = "Moon Phase",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.moon_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = MoonReceiver::class.java.name,
                previewResId = R.drawable.moon_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "sun_widget",
                name = "Sunrise & Sunset",
                category = WidgetCategory.Weather,
                metadata = WidgetMetadata.read(context, R.xml.sun_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = SunReceiver::class.java.name,
                previewResId = R.drawable.sun_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "counter_widget",
                name = "Counter",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.counter_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = CounterReceiver::class.java.name,
                previewResId = R.drawable.counter_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "note_widget",
                name = "Quick Note",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.note_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = NoteReceiver::class.java.name,
                previewResId = R.drawable.note_widget_preview,
                previewCircular = false,
                editActivityClassName = "com.phoenix.nothingwidget.widgets.utility.NoteEditActivity",
            ),
            WidgetItem(
                id = "stopwatch_widget",
                name = "Stopwatch",
                category = WidgetCategory.Clock,
                metadata = WidgetMetadata.read(context, R.xml.stopwatch_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = StopwatchReceiver::class.java.name,
                previewResId = R.drawable.stopwatch_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "dice_widget",
                name = "Dice & Coin",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.dice_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = DiceReceiver::class.java.name,
                previewResId = R.drawable.dice_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "tictactoe_widget",
                name = "Tic-Tac-Toe",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.tictactoe_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = TicTacToeReceiver::class.java.name,
                previewResId = R.drawable.tictactoe_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "rps_widget",
                name = "Rock Paper Scissors",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.rps_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = RpsReceiver::class.java.name,
                previewResId = R.drawable.rps_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "hilo_widget",
                name = "Higher or Lower",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.hilo_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = HiLoReceiver::class.java.name,
                previewResId = R.drawable.hilo_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "connect4_widget",
                name = "Connect 4",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.connect4_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = Connect4Receiver::class.java.name,
                previewResId = R.drawable.connect4_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "memory_widget",
                name = "Memory Pairs",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.memory_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = MemoryReceiver::class.java.name,
                previewResId = R.drawable.memory_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "game2048_widget",
                name = "2048",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.game2048_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = Game2048Receiver::class.java.name,
                previewResId = R.drawable.game2048_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "snake_widget",
                name = "Snake",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.snake_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = SnakeReceiver::class.java.name,
                previewResId = R.drawable.snake_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "glyph_list_widget",
                name = "Glyph Carousel",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.glyph_list_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = GlyphListReceiver::class.java.name,
                previewResId = R.drawable.glyph_list_widget_preview,
                previewCircular = false,
                editActivityClassName = "com.phoenix.nothingwidget.widgets.utility.GlyphListEditActivity",
            ),
            WidgetItem(
                id = "glyph_status_widget",
                name = "Glyph Status",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.glyph_status_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = GlyphStatusReceiver::class.java.name,
                previewResId = R.drawable.glyph_list_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "media_status_widget",
                name = "Media Now Playing",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.media_status_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = MediaReceiver::class.java.name,
                previewResId = R.drawable.glyph_list_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "next_event_widget",
                name = "Next Event",
                category = WidgetCategory.Calendar,
                metadata = WidgetMetadata.read(context, R.xml.next_event_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = NextEventReceiver::class.java.name,
                previewResId = R.drawable.next_event_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "storage_widget",
                name = "Storage & RAM",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.storage_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = StorageReceiver::class.java.name,
                previewResId = R.drawable.storage_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "day_progress_widget",
                name = "Day Progress",
                category = WidgetCategory.Clock,
                metadata = WidgetMetadata.read(context, R.xml.day_progress_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = DayProgressReceiver::class.java.name,
                previewResId = R.drawable.day_progress_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "water_widget",
                name = "Water Tracker",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.water_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = WaterReceiver::class.java.name,
                previewResId = R.drawable.water_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "habit_widget",
                name = "Habit Streak",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.habit_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = HabitReceiver::class.java.name,
                previewResId = R.drawable.habit_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "eight_ball_widget",
                name = "Magic 8-Ball",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.eight_ball_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = EightBallReceiver::class.java.name,
                previewResId = R.drawable.eight_ball_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "quote_widget",
                name = "Daily Thought",
                category = WidgetCategory.System,
                metadata = WidgetMetadata.read(context, R.xml.quote_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = QuoteReceiver::class.java.name,
                previewResId = R.drawable.quote_widget_preview,
                previewCircular = false,
            ),
            WidgetItem(
                id = "countdown_widget",
                name = "Countdown",
                category = WidgetCategory.Calendar,
                metadata = WidgetMetadata.read(context, R.xml.countdown_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = CountdownReceiver::class.java.name,
                previewResId = R.drawable.countdown_widget_preview,
                previewCircular = false,
                editActivityClassName = "com.phoenix.nothingwidget.widgets.utility.CountdownEditActivity",
            ),
            WidgetItem(
                id = "glyph_clock_widget",
                name = "Glyph Clock",
                category = WidgetCategory.Clock,
                metadata = WidgetMetadata.read(context, R.xml.glyph_clock_widget_meta),
                addedAtMillis = monthProgressAddedAtMillis,
                providerClassName = GlyphClockReceiver::class.java.name,
                previewResId = R.drawable.glyph_clock_widget_preview,
                previewCircular = false,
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
