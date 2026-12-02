package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.najmDataStore: DataStore<Preferences> by preferencesDataStore(name = "najm_store_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val NOTIFY_NEW_APPS = booleanPreferencesKey("notify_new_apps")
        val NOTIFY_UPDATES = booleanPreferencesKey("notify_updates")
        val NOTIFY_PROMOS = booleanPreferencesKey("notify_promos")
        val RECENT_SEARCHES = stringSetPreferencesKey("recent_searches")
        val SEEN_NOTIFICATION_IDS = stringSetPreferencesKey("seen_notification_ids")
        val SKIP_INTRO = booleanPreferencesKey("skip_intro_default")
    }

    val languageFlow: Flow<String> = context.najmDataStore.data.map { prefs ->
        prefs[Keys.LANGUAGE] ?: "ar"
    }

    val notifyNewAppsFlow: Flow<Boolean> = context.najmDataStore.data.map { prefs ->
        prefs[Keys.NOTIFY_NEW_APPS] ?: true
    }

    val notifyUpdatesFlow: Flow<Boolean> = context.najmDataStore.data.map { prefs ->
        prefs[Keys.NOTIFY_UPDATES] ?: true
    }

    val notifyPromosFlow: Flow<Boolean> = context.najmDataStore.data.map { prefs ->
        prefs[Keys.NOTIFY_PROMOS] ?: true
    }

    val recentSearchesFlow: Flow<List<String>> = context.najmDataStore.data.map { prefs ->
        (prefs[Keys.RECENT_SEARCHES] ?: emptySet()).toList()
    }

    val seenNotificationIdsFlow: Flow<Set<String>> = context.najmDataStore.data.map { prefs ->
        prefs[Keys.SEEN_NOTIFICATION_IDS] ?: emptySet()
    }

    suspend fun setLanguage(lang: String) {
        context.najmDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = if (lang == "en") "en" else "ar"
        }
    }

    suspend fun setNotificationPreferences(newApps: Boolean, updates: Boolean, promos: Boolean) {
        context.najmDataStore.edit { prefs ->
            prefs[Keys.NOTIFY_NEW_APPS] = newApps
            prefs[Keys.NOTIFY_UPDATES] = updates
            prefs[Keys.NOTIFY_PROMOS] = promos
        }
    }

    suspend fun addRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        context.najmDataStore.edit { prefs ->
            val current = (prefs[Keys.RECENT_SEARCHES] ?: emptySet()).toMutableList()
            current.remove(clean)
            current.add(0, clean)
            prefs[Keys.RECENT_SEARCHES] = current.take(10).toSet()
        }
    }

    suspend fun clearRecentSearches() {
        context.najmDataStore.edit { prefs ->
            prefs.remove(Keys.RECENT_SEARCHES)
        }
    }

    suspend fun markNotificationSeen(id: String) {
        if (id.isBlank()) return
        context.najmDataStore.edit { prefs ->
            val current = (prefs[Keys.SEEN_NOTIFICATION_IDS] ?: emptySet()).toMutableSet()
            current.add(id)
            prefs[Keys.SEEN_NOTIFICATION_IDS] = current.take(200).toSet()
        }
    }
}
