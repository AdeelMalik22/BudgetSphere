package com.budgetsphere.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.budgetsphere.app.core.PrivacyPin
import com.budgetsphere.app.core.PasswordHasher
import com.budgetsphere.app.core.RecoveryQuestions
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PrivacyPinTest {
    @Test
    fun pinCanBeConfiguredVerifiedRecoveredAndDisabled() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val account = "test-${UUID.randomUUID()}"
        val pin = PrivacyPin(context, PasswordHasher())
        pin.configure(account, "1234", RecoveryQuestions.first(), "Sparky")
        assertTrue(pin.state(account).first().enabled)
        assertTrue(pin.verifyPin(account, "1234"))
        assertFalse(pin.verifyPin(account, "9999"))
        assertTrue(pin.verifyAnswer(account, "sparky"))
        pin.resetPin(account, "5678")
        assertFalse(pin.verifyPin(account, "1234"))
        assertTrue(pin.verifyPin(account, "5678"))
        pin.disable(account)
        assertFalse(pin.state(account).first().enabled)
    }
}
