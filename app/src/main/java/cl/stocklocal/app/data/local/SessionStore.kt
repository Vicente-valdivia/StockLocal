package cl.stocklocal.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cl.stocklocal.app.domain.model.Role
import cl.stocklocal.app.domain.model.Session
import cl.stocklocal.app.domain.model.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "session_prefs")

class SessionStore(private val context: Context) {
    private object Keys {
        val TOKEN = stringPreferencesKey("token")
        val USER_ID = stringPreferencesKey("user_id")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_PHONE = stringPreferencesKey("user_phone")
        val USER_ROLE = stringPreferencesKey("user_role")
    }

    val session: Flow<Session?> = context.dataStore.data.map { prefs ->
        val token = prefs[Keys.TOKEN]
        val id = prefs[Keys.USER_ID]?.toLongOrNull()
        val name = prefs[Keys.USER_NAME]
        val email = prefs[Keys.USER_EMAIL]
        val phone = prefs[Keys.USER_PHONE]
        val roleCode = prefs[Keys.USER_ROLE]

        if (token != null && id != null && name != null && email != null && roleCode != null) {
            try {
                val role = Role.fromCode(roleCode)
                Session(token, User(id, name, email, phone, role))
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }

    suspend fun saveSession(token: String, user: User) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TOKEN] = token
            prefs[Keys.USER_ID] = user.id.toString()
            prefs[Keys.USER_NAME] = user.name
            prefs[Keys.USER_EMAIL] = user.email
            if (user.phone != null) prefs[Keys.USER_PHONE] = user.phone else prefs.remove(Keys.USER_PHONE)
            prefs[Keys.USER_ROLE] = user.role.code
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.clear()
        }
    }

    suspend fun getToken(): String? {
        return session.first()?.token
    }

    suspend fun updateProfile(name: String, phone: String?) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = name
            if (phone != null) prefs[Keys.USER_PHONE] = phone else prefs.remove(Keys.USER_PHONE)
        }
    }
}
