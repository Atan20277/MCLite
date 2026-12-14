package com.atan.mclite.core.auth

import android.content.Context

enum class AuthState {
    SIGNED_OUT,
    AUTHENTICATION_NOT_CONFIGURED,
    TOKEN_EXPIRED,
    AUTHENTICATED
}

data class AuthStatus(val state: AuthState, val accountId: String? = null, val detail: String)

class AuthManager(context: Context) {
    private val prefs = context.getSharedPreferences("mclite_auth", Context.MODE_PRIVATE)

    fun status(): AuthStatus {
        val hasClientId = prefs.getString(KEY_CLIENT_ID, null).isNullOrBlank().not()
        val storedAccount = prefs.getString(KEY_ACCOUNT_ID, null)
        val hasToken = prefs.getString(KEY_ACCESS_TOKEN, null).isNullOrBlank().not()
        return when {
            !hasClientId -> AuthStatus(
                AuthState.AUTHENTICATION_NOT_CONFIGURED,
                storedAccount,
                "No OAuth client configuration present. Provide Microsoft application registration details securely."
            )
            hasToken && storedAccount != null -> AuthStatus(AuthState.AUTHENTICATED, storedAccount, "Token present (not validated in M2).")
            storedAccount != null -> AuthStatus(AuthState.TOKEN_EXPIRED, storedAccount, "Account stored but access token missing/expired.")
            else -> AuthStatus(AuthState.SIGNED_OUT, null, "Signed out.")
        }
    }

    fun storeOAuthConfig(clientId: String) {
        prefs.edit().putString(KEY_CLIENT_ID, clientId.trim()).apply()
    }

    fun clearSession() {
        prefs.edit().remove(KEY_ACCOUNT_ID).remove(KEY_ACCESS_TOKEN).apply()
    }

    companion object {
        private const val KEY_CLIENT_ID = "oauth_client_id"
        private const val KEY_ACCOUNT_ID = "account_id"
        private const val KEY_ACCESS_TOKEN = "access_token"
    }
}
