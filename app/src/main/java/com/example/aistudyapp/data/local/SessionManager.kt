package com.example.aistudyapp.data.local

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREF_NAME = "ai_study_session_prefs"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_USER_ID = "active_user_id"
        private const val KEY_USER_EMAIL = "active_user_email"
        private const val KEY_USER_NAME = "active_user_name"
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
        private const val KEY_FIREBASE_PROJECT_ID = "firebase_project_id"
    }

    fun createLoginSession(userId: String, email: String, name: String) {
        prefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .putString(KEY_USER_ID, userId)
            .putString(KEY_USER_EMAIL, email)
            .putString(KEY_USER_NAME, name)
            .apply()
    }

    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_IS_LOGGED_IN, false)

    fun getActiveUserId(): String? = prefs.getString(KEY_USER_ID, null)

    fun getActiveUserEmail(): String? = prefs.getString(KEY_USER_EMAIL, null)

    fun getActiveUserName(): String? = prefs.getString(KEY_USER_NAME, null)

    fun logout() {
        prefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, false)
            .remove(KEY_USER_ID)
            .remove(KEY_USER_EMAIL)
            .remove(KEY_USER_NAME)
            .apply()
    }

    fun getGeminiApiKey(): String {
        return prefs.getString(KEY_GEMINI_API_KEY, "") ?: ""
    }

    fun setGeminiApiKey(key: String) {
        prefs.edit().putString(KEY_GEMINI_API_KEY, key.trim()).apply()
    }

    fun getFirebaseProjectId(): String {
        return prefs.getString(KEY_FIREBASE_PROJECT_ID, "aistudymentor-default") ?: "aistudymentor-default"
    }

    fun setFirebaseProjectId(projectId: String) {
        prefs.edit().putString(KEY_FIREBASE_PROJECT_ID, projectId.trim()).apply()
    }
}
