package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "smart_money_prefs")

class AppPreferences(private val context: Context) {

    companion object {
        val KEY_USER_ID = stringPreferencesKey("user_id")
        val KEY_USER_EMAIL = stringPreferencesKey("user_email")
        val KEY_USER_NAME = stringPreferencesKey("user_name")
        val KEY_IS_SIGNED_IN = booleanPreferencesKey("is_signed_in")
        val KEY_IS_LOCAL_ONLY = booleanPreferencesKey("is_local_only")
        val KEY_CURRENCY = stringPreferencesKey("currency")
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")

        val KEY_APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val KEY_PIN_HASH = stringPreferencesKey("pin_hash")
        val KEY_PIN_SALT = stringPreferencesKey("pin_salt")
        val KEY_BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val KEY_AUTO_LOCK_TIMEOUT_SEC = intPreferencesKey("auto_lock_timeout_sec")
        val KEY_LOCKOUT_UNTIL_TIMESTAMP = longPreferencesKey("lockout_until_timestamp")
        val KEY_FAILED_PIN_ATTEMPTS = intPreferencesKey("failed_pin_attempts")

        val KEY_THEME_MODE = stringPreferencesKey("theme_mode") // "SYSTEM", "LIGHT", "DARK"
        val KEY_AI_ENABLED = booleanPreferencesKey("ai_enabled")
        val KEY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val KEY_BACKUP_PASSPHRASE_SET = booleanPreferencesKey("backup_passphrase_set")
        val KEY_LAST_BACKUP_TIME = longPreferencesKey("last_backup_time")
    }

    val userIdFlow: Flow<String> = context.dataStore.data.map { it[KEY_USER_ID] ?: "local_user" }
    val userEmailFlow: Flow<String> = context.dataStore.data.map { it[KEY_USER_EMAIL] ?: "" }
    val userNameFlow: Flow<String> = context.dataStore.data.map { it[KEY_USER_NAME] ?: "User" }
    val isSignedInFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_IS_SIGNED_IN] ?: false }
    val isLocalOnlyFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_IS_LOCAL_ONLY] ?: false }
    val currencyFlow: Flow<String> = context.dataStore.data.map { it[KEY_CURRENCY] ?: "PKR" }
    val onboardingCompletedFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_ONBOARDING_COMPLETED] ?: false }

    val appLockEnabledFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_APP_LOCK_ENABLED] ?: false }
    val pinHashFlow: Flow<String?> = context.dataStore.data.map { it[KEY_PIN_HASH] }
    val pinSaltFlow: Flow<String?> = context.dataStore.data.map { it[KEY_PIN_SALT] }
    val biometricEnabledFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_BIOMETRIC_ENABLED] ?: false }
    val autoLockTimeoutSecFlow: Flow<Int> = context.dataStore.data.map { it[KEY_AUTO_LOCK_TIMEOUT_SEC] ?: 60 }
    val failedPinAttemptsFlow: Flow<Int> = context.dataStore.data.map { it[KEY_FAILED_PIN_ATTEMPTS] ?: 0 }
    val lockoutUntilTimestampFlow: Flow<Long> = context.dataStore.data.map { it[KEY_LOCKOUT_UNTIL_TIMESTAMP] ?: 0L }

    val themeModeFlow: Flow<String> = context.dataStore.data.map { it[KEY_THEME_MODE] ?: "SYSTEM" }
    val aiEnabledFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_AI_ENABLED] ?: true }
    val notificationsEnabledFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_NOTIFICATIONS_ENABLED] ?: false }
    val lastBackupTimeFlow: Flow<Long> = context.dataStore.data.map { it[KEY_LAST_BACKUP_TIME] ?: 0L }

    suspend fun setSession(userId: String, email: String, name: String, isLocalOnly: Boolean) {
        context.dataStore.edit {
            it[KEY_USER_ID] = userId
            it[KEY_USER_EMAIL] = email
            it[KEY_USER_NAME] = name
            it[KEY_IS_SIGNED_IN] = true
            it[KEY_IS_LOCAL_ONLY] = isLocalOnly
        }
    }

    suspend fun signOut() {
        context.dataStore.edit {
            it[KEY_IS_SIGNED_IN] = false
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean = true) {
        context.dataStore.edit { it[KEY_ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setCurrency(currency: String) {
        context.dataStore.edit { it[KEY_CURRENCY] = currency }
    }

    suspend fun setPin(hash: String, salt: String) {
        context.dataStore.edit {
            it[KEY_PIN_HASH] = hash
            it[KEY_PIN_SALT] = salt
            it[KEY_APP_LOCK_ENABLED] = true
            it[KEY_FAILED_PIN_ATTEMPTS] = 0
            it[KEY_LOCKOUT_UNTIL_TIMESTAMP] = 0L
        }
    }

    suspend fun removePin() {
        context.dataStore.edit {
            it.remove(KEY_PIN_HASH)
            it.remove(KEY_PIN_SALT)
            it[KEY_APP_LOCK_ENABLED] = false
            it[KEY_BIOMETRIC_ENABLED] = false
            it[KEY_FAILED_PIN_ATTEMPTS] = 0
            it[KEY_LOCKOUT_UNTIL_TIMESTAMP] = 0L
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setAutoLockTimeout(seconds: Int) {
        context.dataStore.edit { it[KEY_AUTO_LOCK_TIMEOUT_SEC] = seconds }
    }

    suspend fun recordFailedPinAttempt(newCount: Int, lockoutTimestamp: Long = 0L) {
        context.dataStore.edit {
            it[KEY_FAILED_PIN_ATTEMPTS] = newCount
            it[KEY_LOCKOUT_UNTIL_TIMESTAMP] = lockoutTimestamp
        }
    }

    suspend fun resetFailedPinAttempts() {
        context.dataStore.edit {
            it[KEY_FAILED_PIN_ATTEMPTS] = 0
            it[KEY_LOCKOUT_UNTIL_TIMESTAMP] = 0L
        }
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[KEY_THEME_MODE] = mode }
    }

    suspend fun setAiEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AI_ENABLED] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setLastBackupTime(timestamp: Long) {
        context.dataStore.edit { it[KEY_LAST_BACKUP_TIME] = timestamp }
    }

    suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
    }
}
