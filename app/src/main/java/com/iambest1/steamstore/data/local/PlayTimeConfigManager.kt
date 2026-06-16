package com.iambest1.steamstore.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.playTimeDataStore: DataStore<Preferences> by preferencesDataStore(name = "play_time_config")

data class PlayTimeConfig(
    val minMinutes: Int = 0,
    val maxMinutes: Int = 30
)

@Singleton
class PlayTimeConfigManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val maxKey = intPreferencesKey("max_minutes")

    val config: Flow<PlayTimeConfig> = context.playTimeDataStore.data.map { prefs ->
        PlayTimeConfig(
            minMinutes = 0,
            maxMinutes = (prefs[maxKey] ?: 30).coerceIn(0, 600)
        )
    }

    suspend fun updateConfig(max: Int) {
        val clampedMax = max.coerceIn(0, 600)
        context.playTimeDataStore.edit {
            it[maxKey] = clampedMax
        }
    }
}
