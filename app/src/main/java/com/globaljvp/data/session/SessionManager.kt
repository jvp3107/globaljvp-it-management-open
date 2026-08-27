package com.globaljvp.data.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "it_ops_sessions")

class SessionManager(private val context: Context) {

    companion object {
        private val USER_EMAIL = stringPreferencesKey("user_email")
        private val USER_NAME = stringPreferencesKey("user_name")
        private val USER_ROLE = stringPreferencesKey("user_role")
        private val USER_COMPANY = stringPreferencesKey("user_company")
        private val AUTH_TOKEN = stringPreferencesKey("auth_token")
        private val IS_LOGGED_OUT = androidx.datastore.preferences.core.booleanPreferencesKey("is_logged_out")
        
        // Visit Session Keys
        private val VISIT_COMPANY = stringPreferencesKey("visit_company")
        private val VISIT_TIME_IN = stringPreferencesKey("visit_time_in")
        private val VISIT_SEGMENTS = stringPreferencesKey("visit_segments")
        private val IS_VISIT_STARTED = androidx.datastore.preferences.core.booleanPreferencesKey("is_visit_started")
        
        // Extended Visit Session Persistence
        private val VISIT_ADDRESS = stringPreferencesKey("visit_address")
        private val VISIT_LAT = stringPreferencesKey("visit_lat")
        private val VISIT_LNG = stringPreferencesKey("visit_lng")
        private val VISIT_PHONE = stringPreferencesKey("visit_phone")
        private val VISIT_CONTACT = stringPreferencesKey("visit_contact")
        private val VISIT_OCR = stringPreferencesKey("visit_ocr")
        private val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val userSession: Flow<Map<String, Any?>> = context.dataStore.data.map { preferences ->
        mapOf(
            "email" to preferences[USER_EMAIL],
            "name" to preferences[USER_NAME],
            "role" to preferences[USER_ROLE],
            "company" to preferences[USER_COMPANY],
            "token" to preferences[AUTH_TOKEN],
            "is_logged_out" to (preferences[IS_LOGGED_OUT] ?: false),
            "visit_company" to preferences[VISIT_COMPANY],
            "visit_time_in" to preferences[VISIT_TIME_IN],
            "visit_segments" to preferences[VISIT_SEGMENTS],
            "is_visit_started" to (preferences[IS_VISIT_STARTED] ?: false),
            "visit_address" to preferences[VISIT_ADDRESS],
            "visit_lat" to preferences[VISIT_LAT],
            "visit_lng" to preferences[VISIT_LNG],
            "visit_phone" to preferences[VISIT_PHONE],
            "visit_contact" to preferences[VISIT_CONTACT],
            "visit_ocr" to preferences[VISIT_OCR],
            "theme_mode" to preferences[THEME_MODE]
        )
    }

    suspend fun saveThemeMode(mode: String) {
        context.dataStore.edit { preferences ->
            preferences[THEME_MODE] = mode
        }
    }

    suspend fun saveVisitSession(
        company: String, 
        timeIn: String, 
        segmentsJson: String, 
        isStarted: Boolean,
        address: String = "",
        lat: String = "",
        lng: String = "",
        phone: String = "",
        contact: String = "",
        ocr: String = ""
    ) {
        context.dataStore.edit { preferences ->
            preferences[VISIT_COMPANY] = company
            preferences[VISIT_TIME_IN] = timeIn
            preferences[VISIT_SEGMENTS] = segmentsJson
            preferences[IS_VISIT_STARTED] = isStarted
            preferences[VISIT_ADDRESS] = address
            preferences[VISIT_LAT] = lat
            preferences[VISIT_LNG] = lng
            preferences[VISIT_PHONE] = phone
            preferences[VISIT_CONTACT] = contact
            preferences[VISIT_OCR] = ocr
        }
    }

    suspend fun clearVisitSession() {
        context.dataStore.edit { preferences ->
            preferences.remove(VISIT_COMPANY)
            preferences.remove(VISIT_TIME_IN)
            preferences.remove(VISIT_SEGMENTS)
            preferences.remove(IS_VISIT_STARTED)
        }
    }

    suspend fun saveSession(email: String, name: String, role: String, company: String, token: String) {
        context.dataStore.edit { preferences ->
            preferences[USER_EMAIL] = email
            preferences[USER_NAME] = name
            preferences[USER_ROLE] = role
            preferences[USER_COMPANY] = company
            preferences[AUTH_TOKEN] = token
            preferences[IS_LOGGED_OUT] = false
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { preferences ->
            preferences.clear()
            preferences[IS_LOGGED_OUT] = true
        }
    }
}
