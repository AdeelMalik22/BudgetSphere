package com.budgetsphere.app

import com.budgetsphere.app.core.PrivacyManager
import com.budgetsphere.app.domain.Scope
import org.junit.Assert.*
import org.junit.Test

class PrivacyManagerTest {
    @Test
    fun grantsCannotSurviveScopeSwitchHideOrFailedAuthentication() {
        val privacy = PrivacyManager()
        privacy.setProtectionEnabled(true)
        val personal = Scope("account", "personal")
        val friend = Scope("account", "friend")
        privacy.bind(personal)
        val challenge = privacy.challenge()
        assertFalse(privacy.revealAfterVerification(challenge, personal, false))
        assertTrue(privacy.hidden.value)
        assertTrue(privacy.revealAfterVerification(challenge, personal, true))
        privacy.bind(friend)
        assertFalse(privacy.revealAfterVerification(challenge, personal, true))
        assertFalse(privacy.hidden.value)
        val next = privacy.challenge()
        assertTrue(privacy.revealAfterVerification(next, friend, true))
        assertFalse(privacy.hidden.value)
        privacy.hide()
        assertTrue(privacy.hidden.value)
        assertFalse(privacy.revealAfterVerification(next, friend, true))
        privacy.bind(null)
        assertFalse(privacy.revealAfterVerification(privacy.challenge(), friend, true))
    }
}
