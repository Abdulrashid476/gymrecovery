package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "gym_recovery_prefs")

class SessionPreferences(private val context: Context) {
  private object Keys {
    val CURRENT_OWNER_ID = longPreferencesKey("current_owner_id")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val AUTO_REMINDERS_ENABLED = booleanPreferencesKey("auto_reminders_enabled")
  }

  val currentOwnerId: Flow<Long?> =
    context.dataStore.data.map { prefs ->
      val value = prefs[Keys.CURRENT_OWNER_ID]
      if (value != null && value > 0L) value else null
    }

  val themeMode: Flow<ThemeMode> =
    context.dataStore.data.map { prefs ->
      val raw = prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name
      ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.LIGHT
    }

  val autoRemindersEnabled: Flow<Boolean> =
    context.dataStore.data.map { prefs -> prefs[Keys.AUTO_REMINDERS_ENABLED] ?: true }

  suspend fun setCurrentOwnerId(ownerId: Long?) {
    context.dataStore.edit { prefs ->
      if (ownerId == null || ownerId <= 0L) {
        prefs.remove(Keys.CURRENT_OWNER_ID)
      } else {
        prefs[Keys.CURRENT_OWNER_ID] = ownerId
      }
    }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setAutoRemindersEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[Keys.AUTO_REMINDERS_ENABLED] = enabled }
  }
}
