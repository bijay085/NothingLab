package com.phoenix.nothingwidget.ui.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.core.content.edit
import com.phoenix.nothingwidget.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nothing_widget_theme",
)

private const val KEY_THEME_MODE_NAME = "app_theme_mode"
private const val THEME_CACHE_PREFS = "nothing_widget_theme_cache"

object ThemePreferences {
    private val KEY_THEME_MODE = stringPreferencesKey(KEY_THEME_MODE_NAME)

    /**
     * Last saved theme, readable synchronously before the first frame so launch does not flash
     * the wrong theme while DataStore loads.
     */
    fun initialThemeMode(context: Context): AppThemeMode {
        val saved = context.applicationContext
            .getSharedPreferences(THEME_CACHE_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_THEME_MODE_NAME, null)
        return AppThemeMode.fromStorage(saved)
    }

    fun themeModeFlow(context: Context): Flow<AppThemeMode> {
        val appContext = context.applicationContext
        return appContext.themeDataStore.data.map { prefs ->
            val mode = AppThemeMode.fromStorage(prefs[KEY_THEME_MODE])
            val cache = appContext.getSharedPreferences(THEME_CACHE_PREFS, Context.MODE_PRIVATE)
            if (cache.getString(KEY_THEME_MODE_NAME, null) != mode.name) {
                cache.edit { putString(KEY_THEME_MODE_NAME, mode.name) }
            }
            mode
        }
    }

    suspend fun setThemeMode(context: Context, mode: AppThemeMode) {
        val appContext = context.applicationContext
        appContext.getSharedPreferences(THEME_CACHE_PREFS, Context.MODE_PRIVATE).edit {
            putString(KEY_THEME_MODE_NAME, mode.name)
        }
        appContext.themeDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }
}
