package com.budgetsphere.app.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.budgetsphere.app.core.*
import com.budgetsphere.app.data.*
import com.budgetsphere.app.domain.*
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel
@Inject
constructor(
    val accounts: AccountStore,
    val finance: FinanceStore,
    val settings: Settings,
    val privacy: PrivacyManager,
    private val privacyPinStore: PrivacyPin,
    @param:ApplicationContext private val context: Context,
) : ViewModel() {
    val busy = MutableStateFlow(false)
    val message = MutableStateFlow<String?>(null)
    val preferences =
        settings.preferences.stateIn(viewModelScope, SharingStarted.Eagerly, Preferences())
    val profiles =
        finance
            .profiles()
            .catch {
                message.value =
                    "Profiles could not be loaded. Check available storage and reopen the app."
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val session = accounts.session
    val workspace = finance.workspace
    val hidden = privacy.hidden
    val privacyPin =
        accounts.session
            .flatMapLatest { account ->
                account?.id?.let(privacyPinStore::state) ?: flowOf(PrivacyPinState.Disabled)
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, PrivacyPinState.Disabled)
    private var operation: Job? = null

    init {
        viewModelScope.launch {
            privacyPin.collect { privacy.setProtectionEnabled(it.enabled) }
        }
        viewModelScope.launch {
            accounts.session
                .map { it?.id }
                .distinctUntilChanged()
                .collectLatest { account ->
                    finance.clearWorkspace()
                    if (account != null) {
                        try {
                            finance.restoreLastProfile()
                        } catch (cancel: CancellationException) {
                            throw cancel
                        } catch (_: Exception) {
                            message.value =
                                "Your last workspace could not be restored. Check storage or choose a profile."
                        }
                    }
                }
        }
    }

    fun perform(success: String? = null, block: suspend () -> Unit) {
        if (busy.value) return
        operation = viewModelScope.launch {
            busy.value = true
            try {
                block()
                if (success != null) message.value = success
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (e: Exception) {
                message.value = friendly(e)
            } finally {
                busy.value = false
            }
        }
    }

    fun notify(text: String) {
        message.value = text
    }

    fun logout() {
        operation?.cancel()
        cancelReminders(context)
        finance.clearWorkspace()
        accounts.logout()
    }

    fun select(id: String) = perform { finance.select(id) }

    fun signup(name: String, identifier: String, password: String, confirm: String) = perform {
        accounts.signup(name, identifier, password.toCharArray(), confirm.toCharArray())
        val rootProfile =
            finance.saveProfile(
                id = null,
                name = name,
                description = "Primary profile",
                currency = "PKR",
                color = 0xFF047857,
                icon = "Person",
            )
        finance.select(rootProfile.id)
    }

    fun login(identifier: String, password: String) = perform {
        accounts.login(identifier, password.toCharArray())
    }

    fun revealWithoutPin(scope: Scope, challenge: Long, done: () -> Unit) {
        require(privacy.revealWithoutVerification(challenge, scope)) {
            "The privacy session changed. Try again."
        }
        done()
    }

    fun revealWithPin(pin: String, scope: Scope, challenge: Long, done: () -> Unit) = perform {
        require(privacyPinStore.verifyPin(accounts.requireAccount().id, pin)) { "Incorrect PIN" }
        require(privacy.revealAfterVerification(challenge, scope, true)) {
            "The privacy session changed. Try again."
        }
        done()
    }

    fun configurePrivacyPin(pin: String, question: String, answer: String, done: () -> Unit) = perform("Privacy PIN enabled") {
        privacyPinStore.configure(accounts.requireAccount().id, pin, question, answer)
        done()
    }

    fun disablePrivacyPin(pin: String, done: () -> Unit) = perform("Privacy PIN disabled") {
        val account = accounts.requireAccount().id
        require(privacyPinStore.verifyPin(account, pin)) { "Incorrect PIN" }
        privacyPinStore.disable(account)
        done()
    }

    fun resetPrivacyPin(answer: String, newPin: String, done: () -> Unit) = perform("Privacy PIN reset") {
        val account = accounts.requireAccount().id
        require(privacyPinStore.verifyAnswer(account, answer)) { "That recovery answer is not correct" }
        privacyPinStore.resetPin(account, newPin)
        done()
    }

    private fun friendly(e: Exception): String =
        when (e) {
            is android.database.sqlite.SQLiteConstraintException ->
                "This name or budget already exists, or a related record changed. Check your selection."
            is java.io.IOException ->
                "Storage is unavailable or full. No successful save was confirmed."
            is IllegalArgumentException,
            is IllegalStateException -> e.message ?: "Check your input and try again."
            else ->
                "The operation could not complete. Your existing data is preserved. Please try again."
        }
}
