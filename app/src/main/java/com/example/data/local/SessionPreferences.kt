package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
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
        val MOBILE_NUMBER = stringPreferencesKey("mobile_number")
        val FULL_NAME = stringPreferencesKey("full_name")
        val ROLE = stringPreferencesKey("role")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val IS_SANDBOX = booleanPreferencesKey("is_sandbox")
        val ISSUED_AT_MS = longPreferencesKey("session_issued_at_ms")
        val EXPIRES_AT_MS = longPreferencesKey("session_expires_at_ms")
    }

    val sessionFlow: Flow<UserSession?> = context.erpSessionDataStore.data.map { prefs ->
        val userId = prefs[Keys.USER_ID]
        val email = prefs[Keys.EMAIL].orEmpty()
        val mobileNumber = prefs[Keys.MOBILE_NUMBER].orEmpty()
        val fullName = prefs[Keys.FULL_NAME]
        val role = UserRole.fromDb(prefs[Keys.ROLE])
        val token = prefs[Keys.ACCESS_TOKEN]
        val isSandbox = prefs[Keys.IS_SANDBOX] ?: true
        val issuedAt = prefs[Keys.ISSUED_AT_MS] ?: 0L
        val expiresAt = prefs[Keys.EXPIRES_AT_MS] ?: 0L
        val now = System.currentTimeMillis()

        val isExpired = expiresAt > 0L && now > expiresAt

        if (userId.isNullOrBlank() || fullName.isNullOrBlank() || role == null || token.isNullOrBlank() || isExpired) {
            null
        } else {
            UserSession(
                userId = userId,
                email = email,
                fullName = fullName,
                role = role,
                accessToken = token,
                isSandbox = isSandbox,
                mobileNumber = mobileNumber,
                sessionIssuedAtMs = issuedAt,
                sessionExpiresAtMs = expiresAt,
            )
        }
    }

    suspend fun saveSession(session: UserSession) {
        val now = System.currentTimeMillis()
        val issuedAt = if (session.sessionIssuedAtMs > 0L) session.sessionIssuedAtMs else now
        val expiresAt = if (session.sessionExpiresAtMs > 0L) {
            session.sessionExpiresAtMs
        } else {
            now + DEFAULT_SESSION_TTL_MS
        }
        context.erpSessionDataStore.edit { prefs ->
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.MOBILE_NUMBER] = session.mobileNumber
            prefs[Keys.FULL_NAME] = session.fullName
            prefs[Keys.ROLE] = session.role.dbValue
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.IS_SANDBOX] = session.isSandbox
            prefs[Keys.ISSUED_AT_MS] = issuedAt
            prefs[Keys.EXPIRES_AT_MS] = expiresAt
        }
    }

    suspend fun updateSessionFullName(newFullName: String) {
        context.erpSessionDataStore.edit { prefs ->
            prefs[Keys.FULL_NAME] = newFullName
        }
    }

    suspend fun clearSession() {
        context.erpSessionDataStore.edit { it.clear() }
    }

    companion object {
        const val DEFAULT_SESSION_TTL_MS = 12L * 60L * 60L * 1000L // 12 hours
    }
}
