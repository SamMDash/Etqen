package com.ethiopicos.etqen.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow

private val Context.etqenSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "etqen_settings"
)

object AppPreferences {
    private val languageKey = stringPreferencesKey("lang")
    private val darkKey = booleanPreferencesKey("dark")
    private val widgetOpacityKey = intPreferencesKey("widget_background_opacity")
    private val calendarNotificationKey = booleanPreferencesKey("calendar_notification_enabled")
    private val observanceRemindersKey = booleanPreferencesKey("observance_reminders_enabled")
    private val migrationCompleteKey = booleanPreferencesKey("legacy_shared_preferences_migrated")

    fun flow(context: Context): Flow<Preferences> = context.etqenSettingsDataStore.data

    /**
     * Copies only known settings into DataStore without deleting or modifying
     * SharedPreferences. Existing receivers and widgets continue to read their
     * established keys until they are migrated in a later compatibility phase.
     */
    suspend fun migrateLegacy(context: Context) {
        val legacy = context.getSharedPreferences("etqen", Context.MODE_PRIVATE)
        val values = legacy.all
        context.etqenSettingsDataStore.edit { stored ->
            if (stored[migrationCompleteKey] == true) return@edit
            (values["lang"] as? String)?.let { if (languageKey !in stored) stored[languageKey] = it }
            (values["dark"] as? Boolean)?.let { if (darkKey !in stored) stored[darkKey] = it }
            (values["widget_background_opacity"] as? Int)?.let {
                if (widgetOpacityKey !in stored) stored[widgetOpacityKey] = it.coerceIn(0, 100)
            }
            (values["calendar_notification_enabled"] as? Boolean)?.let {
                if (calendarNotificationKey !in stored) stored[calendarNotificationKey] = it
            }
            (values["observance_reminders_enabled"] as? Boolean)?.let {
                if (observanceRemindersKey !in stored) stored[observanceRemindersKey] = it
            }
            stored[migrationCompleteKey] = true
        }
    }

    suspend fun setLanguage(context: Context, value: String) {
        context.etqenSettingsDataStore.edit { it[languageKey] = value }
        context.getSharedPreferences("etqen", Context.MODE_PRIVATE).edit().putString("lang", value).apply()
    }

    suspend fun setDark(context: Context, value: Boolean) {
        context.etqenSettingsDataStore.edit { it[darkKey] = value }
        context.getSharedPreferences("etqen", Context.MODE_PRIVATE).edit().putBoolean("dark", value).apply()
    }

    suspend fun setWidgetOpacity(context: Context, value: Int) {
        val safe = value.coerceIn(0, 100)
        context.etqenSettingsDataStore.edit { it[widgetOpacityKey] = safe }
        context.getSharedPreferences("etqen", Context.MODE_PRIVATE).edit().putInt("widget_background_opacity", safe).apply()
    }

    suspend fun setCalendarNotification(context: Context, value: Boolean) {
        context.etqenSettingsDataStore.edit { it[calendarNotificationKey] = value }
        context.getSharedPreferences("etqen", Context.MODE_PRIVATE).edit().putBoolean("calendar_notification_enabled", value).apply()
    }

    suspend fun setObservanceReminders(context: Context, value: Boolean) {
        context.etqenSettingsDataStore.edit { it[observanceRemindersKey] = value }
        context.getSharedPreferences("etqen", Context.MODE_PRIVATE).edit().putBoolean("observance_reminders_enabled", value).apply()
    }
}
