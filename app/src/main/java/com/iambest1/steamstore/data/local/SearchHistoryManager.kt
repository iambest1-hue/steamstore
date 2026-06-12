package com.iambest1.steamstore.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.searchDataStore: DataStore<Preferences> by preferencesDataStore(name = "search_history")

@Singleton
class SearchHistoryManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val historyKey = stringPreferencesKey("history")
    private val gson = Gson()

    val history: Flow<List<String>> = context.searchDataStore.data.map { prefs ->
        val json = prefs[historyKey] ?: "[]"
        try {
            gson.fromJson(json, object : TypeToken<List<String>>() {}.type) ?: emptyList()
        } catch (_: Exception) { emptyList() }
    }

    suspend fun addQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        context.searchDataStore.edit { prefs ->
            val current = try {
                gson.fromJson<List<String>>(prefs[historyKey] ?: "[]", object : TypeToken<List<String>>() {}.type)
            } catch (_: Exception) { emptyList() } ?: emptyList()
            val updated = listOf(trimmed) + current.filter { it != trimmed }
            prefs[historyKey] = gson.toJson(updated.take(20))
        }
    }

    suspend fun removeQuery(query: String) {
        context.searchDataStore.edit { prefs ->
            val current = try {
                gson.fromJson<List<String>>(prefs[historyKey] ?: "[]", object : TypeToken<List<String>>() {}.type)
            } catch (_: Exception) { emptyList() } ?: emptyList()
            prefs[historyKey] = gson.toJson(current.filter { it != query })
        }
    }

    suspend fun clearAll() {
        context.searchDataStore.edit { it.remove(historyKey) }
    }
}
