package com.budgetsphere.app.core

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.privacyPinStore by preferencesDataStore("privacy_pin")

data class PrivacyPinState(
    val enabled: Boolean = false,
    val question: String? = null,
) {
    companion object {
        val Disabled = PrivacyPinState()
    }
}

@Singleton
class PrivacyPin
@Inject
constructor(
    @param:ApplicationContext private val context: Context,
    private val hasher: PasswordDerivation,
) {
    private val iterations = 180_000

    fun state(account: String): Flow<PrivacyPinState> =
        context.privacyPinStore.data
            .catch { emit(emptyPreferences()) }
            .map { preferences ->
                PrivacyPinState(
                    enabled = preferences[key(account, "pinHash")] != null,
                    question = preferences[key(account, "question")],
                )
            }

    suspend fun configure(account: String, pin: String, question: String, answer: String) {
        validatePin(pin)
        require(question in RecoveryQuestions) { "Choose a recovery question" }
        require(answer.trim().length in 1..100) { "Enter a recovery answer" }
        val pinSalt = salt()
        val answerSalt = salt()
        val pinHash = derive(pin, pinSalt)
        val answerHash = derive(normalizeAnswer(answer), answerSalt)
        try {
            context.privacyPinStore.edit {
                it[key(account, "pinSalt")] = encode(pinSalt)
                it[key(account, "pinHash")] = encode(pinHash)
                it[key(account, "answerSalt")] = encode(answerSalt)
                it[key(account, "answerHash")] = encode(answerHash)
                it[key(account, "question")] = question
            }
        } finally {
            pinSalt.fill(0)
            answerSalt.fill(0)
            pinHash.fill(0)
            answerHash.fill(0)
        }
    }

    suspend fun verifyPin(account: String, pin: String): Boolean {
        validatePin(pin)
        return verify(account, "pinSalt", "pinHash", pin)
    }

    suspend fun verifyAnswer(account: String, answer: String): Boolean {
        require(answer.trim().isNotEmpty()) { "Enter your recovery answer" }
        return verify(account, "answerSalt", "answerHash", normalizeAnswer(answer))
    }

    suspend fun resetPin(account: String, newPin: String) {
        validatePin(newPin)
        val salt = salt()
        val hash = derive(newPin, salt)
        try {
            context.privacyPinStore.edit {
                it[key(account, "pinSalt")] = encode(salt)
                it[key(account, "pinHash")] = encode(hash)
            }
        } finally {
            salt.fill(0)
            hash.fill(0)
        }
    }

    suspend fun disable(account: String) {
        context.privacyPinStore.edit {
            listOf("pinSalt", "pinHash", "answerSalt", "answerHash", "question").forEach { suffix ->
                it.remove(key(account, suffix))
            }
        }
    }

    private suspend fun verify(account: String, saltName: String, hashName: String, value: String): Boolean {
        val current = context.privacyPinStore.data
            .catch { emit(emptyPreferences()) }
            .first()
        val salt = current[key(account, saltName)]?.let(::decode) ?: return false
        val expected = current[key(account, hashName)]?.let(::decode) ?: return false
        val actual = derive(value, salt)
        return try {
            MessageDigest.isEqual(actual, expected)
        } finally {
            salt.fill(0)
            expected.fill(0)
            actual.fill(0)
        }
    }

    private fun derive(value: String, salt: ByteArray): ByteArray =
        hasher.derive(value.toCharArray(), salt, iterations)

    private fun salt() = ByteArray(32).also(SecureRandom()::nextBytes)

    private fun validatePin(pin: String) {
        require(pin.matches(Regex("\\d{4}"))) { "PIN must be exactly 4 digits" }
    }

    private fun normalizeAnswer(answer: String) = answer.trim().lowercase()

    private fun key(account: String, suffix: String) = stringPreferencesKey("${account}_$suffix")

    private fun encode(value: ByteArray) = Base64.encodeToString(value, Base64.NO_WRAP)

    private fun decode(value: String) = Base64.decode(value, Base64.NO_WRAP)
}

val RecoveryQuestions =
    listOf(
        "What was your best friend's name?",
        "What was your favorite teacher's name?",
        "What was your pet's name?",
        "What was your school name?",
    )
