package com.livefix.app.data

import android.content.Context
import com.livefix.app.model.AuthResponse

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("livefix_session", Context.MODE_PRIVATE)

    fun saveSession(auth: AuthResponse) {
        prefs.edit()
            .putString("token", auth.access_token)
            .putString("name", auth.user_name)
            .putString("email", auth.email)
            .putString("role", auth.role)
            .apply()
    }

    fun isLoggedIn(): Boolean = !prefs.getString("token", null).isNullOrBlank()
    fun getUserName(): String = prefs.getString("name", "Citizen") ?: "Citizen"
    fun getUserEmail(): String = prefs.getString("email", "") ?: ""
    fun getUserRole(): String = prefs.getString("role", "citizen") ?: "citizen"

    fun logout() {
        prefs.edit().clear().apply()
    }
}