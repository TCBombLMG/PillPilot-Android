package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themeDataStore by preferencesDataStore(name = "dosetrack_theme_prefs")

class ThemePreferences(private val context: Context) {
  private val keyIsLightMode = booleanPreferencesKey("is_light_mode")

  val isLightModeOverride: Flow<Boolean?> = context.themeDataStore.data.map { prefs ->
    prefs[keyIsLightMode]
  }

  suspend fun setLightMode(isLight: Boolean) {
    context.themeDataStore.edit { prefs ->
      prefs[keyIsLightMode] = isLight
    }
  }
}
