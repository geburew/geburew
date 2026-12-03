package com.secretai.keyboard.compatibility

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private val Context.compatDataStore: DataStore<Preferences> by preferencesDataStore(name = "compat_history")

/**
 * Persists compatibility test history locally as a JSON list in DataStore.
 */
class TestHistoryRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun load(): List<TestRecord> {
        val raw = context.compatDataStore.data.first()[KEY_HISTORY] ?: return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer(TestRecord.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    suspend fun add(record: TestRecord) {
        val current = load()
        val updated = (listOf(record) + current).take(MAX_RECORDS)
        context.compatDataStore.edit { prefs ->
            prefs[KEY_HISTORY] = json.encodeToString(
                ListSerializer(TestRecord.serializer()), updated
            )
        }
    }

    suspend fun clear() {
        context.compatDataStore.edit { it.remove(KEY_HISTORY) }
    }

    companion object {
        private val KEY_HISTORY = stringPreferencesKey("test_history")
        private const val MAX_RECORDS = 50
    }
}
