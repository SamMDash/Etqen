package com.ethiopicos.etqen.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.migrations.SharedPreferencesMigration
import kotlinx.coroutines.flow.Flow

private val Context.etqenSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "etqen_settings",
    produceMigrations = { context ->
        listOf(
            SharedPreferencesMigration(
                context,
                "etqen",
                setOf(
                    "lang",
                    "dark",
                    "widget_background_opacity",
                    "calendar_notification_enabled",
                    "observance_reminders_enabled"
                )
            )
        )
    }
)

object AppPreferences {
    private val languageKey = stringPreferencesKey("lang")
    private val darkKey = booleanPreferencesKey("dark")
    private val widgetOpacityKey = intPreferencesKey("widget_background_opacity")
    private val calendarNotificationKey = booleanPreferencesKey("calendar_notification_enabled")
    private val observanceRemindersKey = booleanPreferencesKey("observance_reminders_enabled")

    fun flow(context: Context): Flow<Preferences> = context.etqenSettingsDataStore.data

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
