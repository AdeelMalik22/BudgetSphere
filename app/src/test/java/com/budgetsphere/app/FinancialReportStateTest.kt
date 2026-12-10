package com.budgetsphere.app

import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.budgetsphere.app.domain.DateRange
import com.budgetsphere.app.domain.Ledger
import com.budgetsphere.app.domain.LedgerEntry
import com.budgetsphere.app.ui.rememberFinancialReport
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@LooperMode(LooperMode.Mode.PAUSED)
class FinancialReportStateTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun reportIsLoadingUntilTheCurrentRangeAndLedgerAreReady() {
        val dispatcher = StandardTestDispatcher()
        val range = mutableStateOf(DateRange(1, 1))
        val ledger = mutableStateOf(
            Ledger(listOf(LedgerEntry(125, false, "food", 1), LedgerEntry(250, false, "food", 2)))
        )
        compose.setContent {
            val report = rememberFinancialReport(ledger.value, range.value, dispatcher)
            Text(report?.totals?.expense?.toString() ?: "Loading")
        }

        compose.onNodeWithText("Loading").assertIsDisplayed()
        dispatcher.scheduler.runCurrent()
        compose.onNodeWithText("125").assertIsDisplayed()

        compose.runOnIdle { range.value = DateRange(2, 2) }
        compose.onNodeWithText("Loading").assertIsDisplayed()
        compose.onNodeWithText("125").assertDoesNotExist()
        dispatcher.scheduler.runCurrent()
        compose.onNodeWithText("250").assertIsDisplayed()

        compose.runOnIdle { ledger.value = Ledger(emptyList()) }
        compose.onNodeWithText("Loading").assertIsDisplayed()
        dispatcher.scheduler.runCurrent()
        compose.onNodeWithText("0").assertIsDisplayed()
    }
}
