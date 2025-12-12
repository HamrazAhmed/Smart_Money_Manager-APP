package com.example.security

import android.os.SystemClock
import com.example.data.prefs.AppPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PinManager {
    private const val ITERATIONS = 210000
    private const val KEY_LENGTH = 256

    fun generateSalt(): String {
        val random = SecureRandom()
        val salt = ByteArray(16)
        random.nextBytes(salt)
        return salt.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, saltHex: String): String {
        val salt = saltHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hash = factory.generateSecret(spec).encoded
        return hash.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(enteredPin: String, storedHash: String, storedSalt: String): Boolean {
        val computedHash = hashPin(enteredPin, storedSalt)
        // Constant-time comparison to prevent timing attacks
        return MessageDigest.isEqual(computedHash.toByteArray(Charsets.UTF_8), storedHash.toByteArray(Charsets.UTF_8))
    }
}

object AppLockManager {
    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private var backgroundTimestamp: Long = 0L

    fun lock() {
        _isLocked.value = true
    }

    fun unlock() {
        _isLocked.value = false
        backgroundTimestamp = 0L
    }

    fun onAppBackgrounded() {
        backgroundTimestamp = SystemClock.elapsedRealtime()
    }

    fun onAppForegrounded(timeoutSeconds: Int, isLockEnabled: Boolean) {
        if (!isLockEnabled) {
            _isLocked.value = false
            return
        }
        if (backgroundTimestamp > 0L) {
            val elapsedSeconds = (SystemClock.elapsedRealtime() - backgroundTimestamp) / 1000
            if (elapsedSeconds >= timeoutSeconds) {
                _isLocked.value = true
            }
        }
    }
}
