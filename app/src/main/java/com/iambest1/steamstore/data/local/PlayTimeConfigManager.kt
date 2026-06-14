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
    val minMinutes: Int = 1,
    val maxMinutes: Int = 30
)

@Singleton
class PlayTimeConfigManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val minKey = intPreferencesKey("min_minutes")
    private val maxKey = intPreferencesKey("max_minutes")

    val config: Flow<PlayTimeConfig> = context.playTimeDataStore.data.map { prefs ->
        PlayTimeConfig(
            minMinutes = (prefs[minKey] ?: 1).coerceIn(0, 600),
            maxMinutes = (prefs[maxKey] ?: 30).coerceIn(0, 600)
        )
    }

    suspend fun updateConfig(min: Int, max: Int) {
        val clampedMin = min.coerceIn(0, 600)
        val clampedMax = max.coerceIn(0, 600)
        val actualMin = if (clampedMin <= clampedMax) clampedMin else clampedMax
        val actualMax = if (clampedMin <= clampedMax) clampedMax else clampedMin
        context.playTimeDataStore.edit {
            it[minKey] = actualMin
            it[maxKey] = actualMax
        }
    }
}
