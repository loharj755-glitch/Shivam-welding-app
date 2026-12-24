package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.shopPrefsDataStore by preferencesDataStore(name = "shivam_welding_prefs")

class PreferencesRepository(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("preferred_language")

    val languageFlow: Flow<AppLanguage> = context.shopPrefsDataStore.data.map { prefs ->
        AppLanguage.fromRaw(prefs[keyLanguage])
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.shopPrefsDataStore.edit { prefs ->
            prefs[keyLanguage] = language.name
        }
    }
}
