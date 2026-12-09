package com.budgetsphere.app.core

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore("settings")

data class Preferences(
    val theme: String = "Cream",
    val autoHide: Boolean = false,
    val screenshotProtection: Boolean = true,
    val mondayFirst: Boolean = true,
    val dateFormat: String = "dd MMM yyyy",
)

@Singleton
class Settings @Inject constructor(@param:ApplicationContext private val context: Context) {
    private val store
        get() = context.settingsStore

    val preferences =
        store.data
            .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
            .map {
                Preferences(
                    when (it[stringPreferencesKey("theme")] ?: "Cream") {
                        "Light" -> "White"
                        "Dark" -> "Black"
                        else -> it[stringPreferencesKey("theme")] ?: "Cream"
                    },
                    it[booleanPreferencesKey("autoHide")] ?: false,
                    it[booleanPreferencesKey("screenshots")] ?: true,
                    it[booleanPreferencesKey("monday")] ?: true,
                    it[stringPreferencesKey("dateFormat")] ?: "dd MMM yyyy",
                )
            }

    suspend fun set(key: String, value: Boolean) {
        require(key in listOf("autoHide", "screenshots", "monday"))
        store.edit { it[booleanPreferencesKey(key)] = value }
    }

    suspend fun set(key: String, value: String) {
        require(key in listOf("theme", "dateFormat"))
        store.edit {
            it[stringPreferencesKey(key)] =
                if (key == "theme") {
                    when (value) {
                        "Light" -> "White"
                        "Dark" -> "Black"
                        else -> value
                    }
                } else value
        }
    }

    suspend fun restore(preferences: Preferences) {
        store.edit {
            it[stringPreferencesKey("theme")] = preferences.theme
            it[booleanPreferencesKey("autoHide")] = preferences.autoHide
            it[booleanPreferencesKey("screenshots")] = preferences.screenshotProtection
            it[booleanPreferencesKey("monday")] = preferences.mondayFirst
            it[stringPreferencesKey("dateFormat")] = preferences.dateFormat
        }
    }

    suspend fun active(account: String, profile: String) {
        store.edit { it[stringPreferencesKey("active_$account")] = profile }
    }

    fun active(account: String) = store.data.map { it[stringPreferencesKey("active_$account")] }
}
