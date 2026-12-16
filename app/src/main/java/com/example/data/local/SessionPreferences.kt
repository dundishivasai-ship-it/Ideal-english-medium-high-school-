package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.UserRole
import com.example.domain.model.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.erpSessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ideal_erp_session"
)

class SessionPreferences(private val context: Context) {

    private object Keys {
        val USER_ID = stringPreferencesKey("user_id")
        val EMAIL = stringPreferencesKey("email")
        val FULL_NAME = stringPreferencesKey("full_name")
        val ROLE = stringPreferencesKey("role")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val IS_SANDBOX = booleanPreferencesKey("is_sandbox")
    }

    val sessionFlow: Flow<UserSession?> = context.erpSessionDataStore.data.map { prefs ->
        val userId = prefs[Keys.USER_ID]
        val email = prefs[Keys.EMAIL]
        val fullName = prefs[Keys.FULL_NAME]
        val role = UserRole.fromDb(prefs[Keys.ROLE])
        val token = prefs[Keys.ACCESS_TOKEN]
        val isSandbox = prefs[Keys.IS_SANDBOX] ?: true

        if (userId.isNullOrBlank() || email.isNullOrBlank() || fullName.isNullOrBlank() || role == null || token.isNullOrBlank()) {
            null
        } else {
            UserSession(
                userId = userId,
                email = email,
                fullName = fullName,
                role = role,
                accessToken = token,
                isSandbox = isSandbox,
            )
        }
    }

    suspend fun saveSession(session: UserSession) {
        context.erpSessionDataStore.edit { prefs ->
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.FULL_NAME] = session.fullName
            prefs[Keys.ROLE] = session.role.dbValue
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.IS_SANDBOX] = session.isSandbox
        }
    }

    suspend fun clearSession() {
        context.erpSessionDataStore.edit { it.clear() }
    }
}
