package com.budgetsphere.app.core

import com.budgetsphere.app.domain.Scope
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Keeps the privacy unlock alive for the authenticated app session. */
@Singleton
class PrivacyManager @Inject constructor() {
    private val _hidden = MutableStateFlow(true)
    val hidden = _hidden.asStateFlow()
    private var scope: Scope? = null
    private var generation = 0L
    private var protectionEnabled = false

    @Synchronized
    fun bind(next: Scope?) {
        val keepUnlocked =
            next != null &&
                scope?.account == next.account &&
                !_hidden.value
        scope = next
        generation++
        _hidden.value = protectionEnabled && !keepUnlocked
    }

    @Synchronized
    fun setProtectionEnabled(enabled: Boolean) {
        protectionEnabled = enabled
        generation++
        _hidden.value = enabled
    }

    @Synchronized
    fun hide() {
        generation++
        _hidden.value = true
    }

    @Synchronized fun challenge(): Long = generation

    @Synchronized
    fun revealWithoutVerification(challenge: Long, expected: Scope): Boolean {
        if (protectionEnabled || challenge != generation || scope != expected) return false
        _hidden.value = false
        return true
    }

    @Synchronized
    fun revealAfterVerification(challenge: Long, expected: Scope, verified: Boolean): Boolean {
        if (!verified || challenge != generation || scope != expected) return false
        _hidden.value = false
        return true
    }
}
