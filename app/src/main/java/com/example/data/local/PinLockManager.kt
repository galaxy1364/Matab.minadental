package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.PersianDateUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

private val Context.clinicLockDataStore by preferencesDataStore(name = "clinic_security_prefs")

data class PinLockState(
    val isPinConfigured: Boolean = false,
    val isLockEnabled: Boolean = false,
    val biometricUnlockEnabled: Boolean = false,
    val screenPrivacyEnabled: Boolean = false,
    val failedAttempts: Int = 0,
    val lockoutUntilEpochMillis: Long = 0L,
)

sealed interface PinVerifyResult {
    data object Success : PinVerifyResult
    data class WrongPin(val remainingAttemptsBeforeLockout: Int) : PinVerifyResult
    data class LockedOut(val remainingSeconds: Long) : PinVerifyResult
}

object PinSecurityHelper {
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_ITERATIONS = 10_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    const val MAX_FREE_ATTEMPTS = 5

    @OptIn(ExperimentalEncodingApi::class)
    fun generateSaltBase64(): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        return Base64.encode(salt)
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun hashPinPbkdf2(pin: String, saltBase64: String): String {
        val salt = Base64.decode(saltBase64)
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
            val hash = factory.generateSecret(spec).encoded
            hash.joinToString("") { "%02x".format(it) }
        } finally {
            spec.clearPassword()
        }
    }

    fun legacySha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.isEmpty() || b.isEmpty()) return false
        return MessageDigest.isEqual(
            a.toByteArray(Charsets.UTF_8),
            b.toByteArray(Charsets.UTF_8),
        )
    }

    fun computeLockoutDurationMillis(failedAttempts: Int): Long = when {
        failedAttempts < MAX_FREE_ATTEMPTS -> 0L
        failedAttempts <= 6 -> 30_000L
        failedAttempts <= 8 -> 120_000L
        else -> 300_000L
    }
}

class PinLockManager(private val context: Context) {

    private val keyPinHash = stringPreferencesKey("clinic_pin_hash")
    private val keyPinSalt = stringPreferencesKey("clinic_pin_salt")
    private val keyLockEnabled = booleanPreferencesKey("clinic_lock_enabled")
    private val keyBiometricEnabled = booleanPreferencesKey("clinic_biometric_enabled")
    private val keyScreenPrivacy = booleanPreferencesKey("clinic_screen_privacy")
    private val keyFailedAttempts = intPreferencesKey("clinic_pin_failed_attempts")
    private val keyLockoutUntil = longPreferencesKey("clinic_pin_lockout_until")

    val lockState: Flow<PinLockState> = context.clinicLockDataStore.data.map { prefs ->
        val hash = prefs[keyPinHash].orEmpty()
        val enabled = prefs[keyLockEnabled] ?: false
        PinLockState(
            isPinConfigured = hash.isNotEmpty(),
            isLockEnabled = enabled && hash.isNotEmpty(),
            biometricUnlockEnabled = (prefs[keyBiometricEnabled] ?: false) && enabled && hash.isNotEmpty(),
            screenPrivacyEnabled = prefs[keyScreenPrivacy] ?: false,
            failedAttempts = prefs[keyFailedAttempts] ?: 0,
            lockoutUntilEpochMillis = prefs[keyLockoutUntil] ?: 0L,
        )
    }

    suspend fun setPin(rawPin: String) {
        val clean = PersianDateUtil.toLatinDigits(rawPin).trim()
        require(clean.length == 4 && clean.all { it.isDigit() }) {
            "رمز امنیتی مطب باید دقیقاً ۴ رقم باشد."
        }
        val salt = PinSecurityHelper.generateSaltBase64()
        val hashed = PinSecurityHelper.hashPinPbkdf2(clean, salt)
        context.clinicLockDataStore.edit { prefs ->
            prefs[keyPinSalt] = salt
            prefs[keyPinHash] = hashed
            prefs[keyLockEnabled] = true
            prefs[keyFailedAttempts] = 0
            prefs[keyLockoutUntil] = 0L
        }
    }

    suspend fun disablePin() {
        context.clinicLockDataStore.edit { prefs ->
            prefs[keyLockEnabled] = false
            prefs[keyBiometricEnabled] = false
            prefs.remove(keyPinHash)
            prefs.remove(keyPinSalt)
            prefs[keyFailedAttempts] = 0
            prefs[keyLockoutUntil] = 0L
        }
    }

    suspend fun setBiometricUnlockEnabled(enabled: Boolean) {
        context.clinicLockDataStore.edit { prefs ->
            prefs[keyBiometricEnabled] = enabled
        }
    }

    suspend fun setScreenPrivacyEnabled(enabled: Boolean) {
        context.clinicLockDataStore.edit { prefs ->
            prefs[keyScreenPrivacy] = enabled
        }
    }

    suspend fun verifyPinWithRateLimit(
        rawPin: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): PinVerifyResult {
        val clean = PersianDateUtil.toLatinDigits(rawPin).trim()
        if (clean.length != 4 || !clean.all { it.isDigit() }) {
            return PinVerifyResult.WrongPin(PinSecurityHelper.MAX_FREE_ATTEMPTS)
        }

        val prefs = context.clinicLockDataStore.data.first()
        val lockoutUntil = prefs[keyLockoutUntil] ?: 0L
        if (lockoutUntil > nowMillis) {
            val remainingSec = ((lockoutUntil - nowMillis + 999L) / 1000L).coerceAtLeast(1L)
            return PinVerifyResult.LockedOut(remainingSec)
        }

        val storedHash = prefs[keyPinHash].orEmpty()
        val storedSalt = prefs[keyPinSalt].orEmpty()
        if (storedHash.isEmpty()) {
            return PinVerifyResult.WrongPin(PinSecurityHelper.MAX_FREE_ATTEMPTS)
        }

        val isMatch = if (storedSalt.isNotEmpty()) {
            val candidate = PinSecurityHelper.hashPinPbkdf2(clean, storedSalt)
            PinSecurityHelper.constantTimeEquals(storedHash, candidate)
        } else {
            // Transparent upgrade from legacy SHA-256
            PinSecurityHelper.constantTimeEquals(storedHash, PinSecurityHelper.legacySha256(clean))
        }

        if (isMatch) {
            context.clinicLockDataStore.edit { mutable ->
                mutable[keyFailedAttempts] = 0
                mutable[keyLockoutUntil] = 0L
                if (storedSalt.isEmpty()) {
                    val newSalt = PinSecurityHelper.generateSaltBase64()
                    mutable[keyPinSalt] = newSalt
                    mutable[keyPinHash] = PinSecurityHelper.hashPinPbkdf2(clean, newSalt)
                }
            }
            return PinVerifyResult.Success
        }

        val newFailedCount = (prefs[keyFailedAttempts] ?: 0) + 1
        val lockoutDuration = PinSecurityHelper.computeLockoutDurationMillis(newFailedCount)
        context.clinicLockDataStore.edit { mutable ->
            mutable[keyFailedAttempts] = newFailedCount
            mutable[keyLockoutUntil] = if (lockoutDuration > 0L) nowMillis + lockoutDuration else 0L
        }

        return if (lockoutDuration > 0L) {
            PinVerifyResult.LockedOut((lockoutDuration / 1000L).coerceAtLeast(1L))
        } else {
            PinVerifyResult.WrongPin(
                (PinSecurityHelper.MAX_FREE_ATTEMPTS - newFailedCount).coerceAtLeast(1)
            )
        }
    }

    suspend fun checkPin(rawPin: String): Boolean =
        verifyPinWithRateLimit(rawPin) is PinVerifyResult.Success
}
