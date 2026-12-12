package com.phoenix.nothingwidget.widgets.weather

import android.content.Context
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Fetches a reading and its city as one snapshot. */
object WeatherRepository {
    private val refreshLock = Mutex()

    suspend fun fetchWeather(context: Context): WeatherModel = refreshLock.withLock {
        if (!WeatherLocationHelper.hasLocationPermission(context)) return@withLock WeatherCache.unavailable()

        val saved = WeatherLocationStore.load(context)
        val coordinates = WeatherLocationHelper.resolveCoordinates(context, allowHighAccuracy = false)
            ?: return@withLock WeatherCache.load(context) ?: WeatherCache.unavailable()

        val knownCity = saved?.takeIf {
            it.latitude == coordinates.latitude && it.longitude == coordinates.longitude
        }?.name?.takeUnless { it == WeatherConfig.LOCATION_UNKNOWN }
        val current = OpenMeteoWeatherClient.fetchCurrent(coordinates.latitude, coordinates.longitude)
        val city = knownCity ?: WeatherLocationHelper.resolvePlaceName(context, coordinates)
        currentCoroutineContext().ensureActive()
        if (knownCity == null) WeatherLocationStore.save(context, city, coordinates)

        val weatherType = OpenMeteoWeatherClient.mapWeatherType(current.weatherCode)
        WeatherModel(
            temperatureCelsius = current.temperatureC,
            condition = OpenMeteoWeatherClient.conditionLabel(weatherType),
            location = city,
            weatherType = weatherType,
            iconResId = WeatherVisuals.icon(weatherType),
        ).also { WeatherCache.save(context, it) }
    }
}
