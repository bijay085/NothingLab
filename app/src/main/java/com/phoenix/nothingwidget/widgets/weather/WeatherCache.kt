package com.phoenix.nothingwidget.widgets.weather

import android.content.Context

/**
 * Last fetched weather, kept in SharedPreferences for fast synchronous RemoteViews reads.
 * The city is saved with the reading so failed refreshes preserve a consistent snapshot.
 */
object WeatherCache {

    private const val KEY_CITY = "weather_reading_city"
    private const val KEY_FETCHED_AT_MS = "weather_fetched_at_ms"

    fun save(context: Context, model: WeatherModel) {
        prefs(context).edit()
            .clear()
            .putString(WeatherConfig.KEY_TEMPERATURE_C, model.temperatureCelsius?.toString())
            .putString(WeatherConfig.KEY_CONDITION, model.condition)
            .putString(KEY_CITY, model.location)
            .putString(WeatherConfig.KEY_WEATHER_TYPE, model.weatherType.name)
            .putLong(KEY_FETCHED_AT_MS, System.currentTimeMillis())
            .apply()
    }

    /**
     * True when the cached weather was fetched within [maxAgeMs]. Used to skip redundant network
     * and location work (each fetch costs a radio wake-up, and possibly a location fix).
     */
    fun isFresh(context: Context, maxAgeMs: Long): Boolean {
        val prefs = prefs(context)
        if (!prefs.contains(KEY_CITY)) return false
        val fetchedAt = prefs.getLong(KEY_FETCHED_AT_MS, 0L)
        val age = System.currentTimeMillis() - fetchedAt
        return fetchedAt > 0L && age in 0 until maxAgeMs
    }

    fun load(context: Context): WeatherModel? {
        val prefs = prefs(context)
        val weatherType = prefs.getString(WeatherConfig.KEY_WEATHER_TYPE, null)
            ?.let { name -> runCatching { WeatherType.valueOf(name) }.getOrNull() }
            ?: return null
        return WeatherModel(
            temperatureCelsius = prefs.getString(WeatherConfig.KEY_TEMPERATURE_C, null)
                ?.toDoubleOrNull(),
            condition = prefs.getString(WeatherConfig.KEY_CONDITION, null)
                ?: OpenMeteoWeatherClient.conditionLabel(weatherType),
            location = prefs.getString(KEY_CITY, null) ?: WeatherConfig.LOCATION_UNKNOWN,
            weatherType = weatherType,
            iconResId = WeatherVisuals.icon(weatherType),
        )
    }

    fun unavailable(): WeatherModel {
        return WeatherModel(
            temperatureCelsius = null,
            condition = WeatherConfig.CONDITION_UNAVAILABLE,
            location = WeatherConfig.LOCATION_UNKNOWN,
            weatherType = WeatherType.Cloudy,
            iconResId = WeatherVisuals.icon(WeatherType.Cloudy),
        )
    }

    fun permissionRequired(): WeatherModel = WeatherModel(
        temperatureCelsius = null,
        condition = "Allow location",
        location = "Tap to fix",
        weatherType = WeatherType.Cloudy,
        iconResId = WeatherVisuals.icon(WeatherType.Cloudy),
    )

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(WeatherConfig.PREFS_NAME, Context.MODE_PRIVATE)
}
