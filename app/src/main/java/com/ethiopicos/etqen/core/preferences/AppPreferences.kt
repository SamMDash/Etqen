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
import kotlinx.coroutines.flow.first

private val Context.etqenSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "etqen_settings"
)

data class BackupPreferences(
    val language: String,
    val dark: Boolean,
    val widgetOpacity: Int,
    val calendarNotificationEnabled: Boolean,
    val observanceRemindersEnabled: Boolean
)

object AppPreferences {
    object Keys {
        val LANGUAGE = stringPreferencesKey("lang")
        val DARK = booleanPreferencesKey("dark")
        val WIDGET_OPACITY = intPreferencesKey("widget_background_opacity")
        val CALENDAR_NOTIFICATION = booleanPreferencesKey("calendar_notification_enabled")
        val OBSERVANCE_REMINDERS = booleanPreferencesKey("observance_reminders_enabled")
    }

    private val languageKey = Keys.LANGUAGE
    private val darkKey = Keys.DARK
    private val widgetOpacityKey = Keys.WIDGET_OPACITY
    private val calendarNotificationKey = Keys.CALENDAR_NOTIFICATION
    private val observanceRemindersKey = Keys.OBSERVANCE_REMINDERS
    private val migrationCompleteKey = booleanPreferencesKey("legacy_shared_preferences_migrated")

    fun flow(context: Context): Flow<Preferences> = context.etqenSettingsDataStore.data

    suspend fun backupSnapshot(context: Context): BackupPreferences {
        val stored = context.etqenSettingsDataStore.data.first()
        val legacy = context.getSharedPreferences("etqen", Context.MODE_PRIVATE)
        return BackupPreferences(
            language = stored[languageKey] ?: legacy.getString("lang", "AM") ?: "AM",
            dark = stored[darkKey] ?: legacy.getBoolean("dark", false),
            widgetOpacity = (stored[widgetOpacityKey] ?: legacy.getInt("widget_background_opacity", 100)).coerceIn(0, 100),
            calendarNotificationEnabled = stored[calendarNotificationKey] ?: legacy.getBoolean("calendar_notification_enabled", false),
            observanceRemindersEnabled = stored[observanceRemindersKey] ?: legacy.getBoolean("observance_reminders_enabled", false)
        )
    }

    suspend fun restoreBackup(context: Context, backup: BackupPreferences) {
        val safeLanguage = backup.language.takeIf { it == "AM" || it == "EN" } ?: "AM"
        val safeOpacity = backup.widgetOpacity.coerceIn(0, 100)
        context.etqenSettingsDataStore.edit { stored ->
            stored[languageKey] = safeLanguage
            stored[darkKey] = backup.dark
            stored[widgetOpacityKey] = safeOpacity
            stored[calendarNotificationKey] = backup.calendarNotificationEnabled
            stored[observanceRemindersKey] = backup.observanceRemindersEnabled
            stored[migrationCompleteKey] = true
        }
        context.getSharedPreferences("etqen", Context.MODE_PRIVATE).edit()
            .putString("lang", safeLanguage)
            .putBoolean("dark", backup.dark)
            .putInt("widget_background_opacity", safeOpacity)
            .putBoolean("calendar_notification_enabled", backup.calendarNotificationEnabled)
            .putBoolean("observance_reminders_enabled", backup.observanceRemindersEnabled)
            .apply()
    }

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
