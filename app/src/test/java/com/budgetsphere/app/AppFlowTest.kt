package com.budgetsphere.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.budgetsphere.app.domain.DateRange
import com.budgetsphere.app.ui.AppViewModel
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = BudgetSphereApplication::class)
@LooperMode(LooperMode.Mode.PAUSED)
class AppFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun waitFor(text: String) {
        compose.waitUntil(30000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun scrollToWhenPresent(text: String) {
        compose.waitUntil(30000) {
            runCatching {
                compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
            }.isSuccess
        }
    }

    private fun openTestWorkspace(): AppViewModel {
        val vm = compose.runOnIdle {
            ViewModelProvider(compose.activity)[AppViewModel::class.java]
        }
        runBlocking {
            vm.accounts.signup(
                "Test Owner",
                "test-owner",
                "a secure local password".toCharArray(),
                "a secure local password".toCharArray(),
            )
        }
        waitFor("Your workspaces")
        compose.onNodeWithContentDescription("Create profile").performClick()
        compose.onNodeWithText("Profile name").performTextInput("Personal")
        compose.onNodeWithText("Save").performClick()
        waitFor("Overview")
        compose.runOnIdle {
            val scope = checkNotNull(vm.workspace.value).scope
            check(vm.privacy.revealAfterVerification(vm.privacy.challenge(), scope, true))
        }
        return vm
    }

    @Test
    fun weekHistoryUpdatesWhenFirstWeekdayChanges() {
        val vm = openTestWorkspace()
        val today = LocalDate.now()
        val mondayRange = DateRange.named("Week", true, today)
        val sundayRange = DateRange.named("Week", false, today)
        val startsWithMonday = mondayRange.start < sundayRange.start
        val exclusiveDay = LocalDate.ofEpochDay(minOf(mondayRange.start, sundayRange.start))
        val workspace = checkNotNull(vm.workspace.value)
        runBlocking {
            vm.finance.saveCategory(workspace.scope, null, "Weekend", "EXPENSE", 0xFF047857, "Category")
            val category = vm.finance.observeWorkspace(workspace).first().categories
                .single { it.name == "Weekend" }
            vm.finance.saveTransaction(
                scope = workspace.scope,
                original = null,
                title = "Boundary expense",
                amount = "10",
                kind = "EXPENSE",
                category = category.id,
                date = exclusiveDay,
                description = "",
                notes = "",
                payment = "",
                tags = "",
            )
            vm.settings.set("monday", startsWithMonday)
        }
        compose.waitUntil(30000) {
            compose.runOnIdle { vm.preferences.value.mondayFirst == startsWithMonday }
        }
        compose.onNodeWithText("Transactions").performClick()
        scrollToWhenPresent("Filter & sort")
        compose.onNodeWithText("Filter & sort").performClick()
        val periodChoice = hasContentDescription("Choose Period")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(periodChoice)
        compose.onNode(periodChoice and hasClickAction()).performClick()
        compose.onNodeWithText("Week").performClick()
        scrollToWhenPresent("Boundary expense")
        waitFor("Boundary expense")

        runBlocking { vm.settings.set("monday", !startsWithMonday) }
        scrollToWhenPresent("No matching transactions")
        waitFor("No matching transactions")
        compose.onNodeWithText("Boundary expense").assertDoesNotExist()
    }

    @Test
    fun lockingHidesSearchAndClosesCategoryReassignment() {
        val vm = openTestWorkspace()
        val workspace = checkNotNull(vm.workspace.value)
        val scope = workspace.scope
        val categoryName = "Private category name"
        runBlocking {
            vm.finance.saveCategory(scope, null, categoryName, "EXPENSE", 0xFF047857, "Food")
            val category = vm.finance.observeWorkspace(workspace).first().categories
                .single { it.name == categoryName }
            vm.finance.saveTransaction(
                scope = scope,
                original = null,
                title = "Private expense title",
                amount = "10",
                kind = "EXPENSE",
                category = category.id,
                date = LocalDate.now(),
                description = "",
                notes = "",
                payment = "",
                tags = "private-tag",
            )
        }
        compose.onNodeWithText("Transactions").performClick()
        compose.onNodeWithText("Search title or tags").performTextInput("no-match")
        scrollToWhenPresent("No matching transactions")
        waitFor("No matching transactions")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Filter & sort"))
        compose.onNodeWithText("Filter & sort").performClick()
        val categoryChoice = hasContentDescription("Choose Category")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(categoryChoice)
        compose.onNode(categoryChoice and hasClickAction()).performClick()
        waitFor(categoryName)
        compose.runOnIdle { vm.privacy.hide() }
        scrollToWhenPresent("Private transaction")
        waitFor("Private transaction")
        compose.onNodeWithText("Search title or tags").assertDoesNotExist()
        compose.onNodeWithText("Filter & sort").assertDoesNotExist()
        compose.onNodeWithText("Hide filters").assertDoesNotExist()
        compose.onNodeWithText(categoryName).assertDoesNotExist()
        compose.onNodeWithText("Private expense title").assertDoesNotExist()

        compose.runOnIdle {
            check(vm.privacy.revealAfterVerification(vm.privacy.challenge(), scope, true))
            if (!WorkManager.isInitialized()) {
                WorkManager.initialize(
                    compose.activity.applicationContext,
                    Configuration.Builder().build(),
                )
            }
        }
        compose.onNodeWithText("Settings").performClick()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Categories"))
        compose.onNodeWithText("Categories").performClick()
        val deleteCategory = hasContentDescription("Delete category")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(deleteCategory)
        compose.onNode(deleteCategory).performClick()
        val dialogTitle = "Reassign & delete $categoryName?"
        waitFor(dialogTitle)
        compose.onNode(hasContentDescription("Choose Replacement category") and hasClickAction())
            .performClick()
        compose.onNode(hasText("Food & Dining") and hasClickAction()).performClick()
        compose.onNodeWithText("Reassign & delete").assertIsEnabled()
        compose.runOnIdle { vm.privacy.hide() }
        compose.onNodeWithText(dialogTitle).assertDoesNotExist()
        compose.onNodeWithText("Reassign & delete").assertDoesNotExist()
        compose.onNodeWithText("Replacement category").assertDoesNotExist()
        compose.onNodeWithText(categoryName).assertDoesNotExist()
        compose.runOnIdle {
            check(vm.privacy.revealAfterVerification(vm.privacy.challenge(), scope, true))
        }
        compose.onNodeWithText(dialogTitle).assertDoesNotExist()
    }

    @Test
    fun signupCreateProfileAddExpenseAndPrivacyNavigation() {
        compose.onNodeWithText("New here? Create local account").performScrollTo().performClick()
        compose.onNodeWithText("Create account").performScrollTo().performClick()
        compose.onNodeWithText("Name must be 1–100 characters").assertExists()
        compose.onNodeWithText("Full name").performTextInput("Test Owner")
        compose.onNodeWithText("Username or email").performTextInput("ui-owner")
        compose.onNodeWithText("Password").performTextInput("a secure local password")
        compose.onNodeWithText("Confirm password").performTextInput("a secure local password")
        compose.onNodeWithText("Create account").performScrollTo().performClick()
        waitFor("Overview")
        compose.onNodeWithContentDescription("Hide all financial information").performClick()
        compose.onNodeWithContentDescription("Show financial information").performClick()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Expense"))
        compose.onNodeWithText("Expense").performClick()
        waitFor("New transaction")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Amount (PKR)"))
        compose.onNodeWithText("Amount (PKR)").performTextInput("123.45")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Expense title"))
        compose.onNodeWithText("Expense title").performTextInput("Lunch")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Choose Category"))
        compose.onNodeWithText("Choose Category").performClick()
        compose.onNodeWithText("Food & Dining").performClick()
        compose.onNodeWithText("Save transaction").performClick()
        waitFor("Details")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Edit"))
        compose.onNodeWithText("Edit").performClick()
        waitFor("Edit transaction")
        compose.onNodeWithText("Expense title").performTextReplacement("Lunch updated")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Amount (PKR)"))
        compose.onNodeWithText("Amount (PKR)").performTextReplacement("150.50")
        compose.onNodeWithText("Save transaction").performClick()
        waitFor("Details")
        compose.onNodeWithText("Budgets").performClick()
        compose.onNodeWithText("Create budget").performClick()
        compose.onNodeWithText("Amount (PKR)").performTextInput("1000")
        compose.onNodeWithText("Save").performClick()
        compose.waitUntil(30000) {
            compose
                .onAllNodesWithText("1,000.00", substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        compose.onNodeWithContentDescription("Hide all financial information").performClick()
        compose.onNodeWithText("1,000.00", substring = true).assertDoesNotExist()
        compose.onAllNodesWithText("••••••").assertCountEquals(3)
        compose.onNodeWithText("Create budget").assertIsNotEnabled()
        compose.onNodeWithText("Analytics").performClick()
        waitFor("Income vs expenses")
        compose.onNodeWithText("150.50", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Transactions").performClick()
        waitFor("Private transaction")
        compose.onNodeWithText("Lunch updated").assertDoesNotExist()
        compose.onNodeWithText("150.50", substring = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Switch profile").performClick()
        compose.onNodeWithText("Manage profiles").performClick()
        waitFor("Your workspaces")
        compose.onNodeWithContentDescription("Create profile").performClick()
        compose.onNodeWithText("Profile name").performTextInput("Friend")
        compose.onNodeWithText("Save").performClick()
        compose.waitUntil(30000) {
            compose.onAllNodesWithText("Profile name").fetchSemanticsNodes().isEmpty()
        }
        compose.onNodeWithText("Back to workspace").performClick()
        waitFor("Overview")
        compose.onNodeWithText("Lunch updated").assertDoesNotExist()
        compose.onNodeWithText("Transactions").performClick()
        waitFor("No matching transactions")
        compose.onNodeWithText("Lunch updated").assertDoesNotExist()
        compose.onNodeWithContentDescription("Switch profile").performClick()
        compose.onNodeWithText("Test Owner").performClick()
        waitFor("Overview")
        compose.onNodeWithContentDescription("Hide all financial information").assertExists()
        compose.onNodeWithText("Transactions").performClick()
        waitFor("Lunch updated")
    }
}
