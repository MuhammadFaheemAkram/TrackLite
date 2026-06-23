package bitfuse.tracklite.sample

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test

class DashboardScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun dashboardShowsLiveMetricsAndDemoActions() {
        composeRule.onNodeWithText("Analytics dashboard").assertIsDisplayed()
        composeRule.onNodeWithText("Tracked").assertIsDisplayed()
        composeRule.onNodeWithText("Pending").assertIsDisplayed()
        composeRule.onNodeWithText("Track click").assertIsDisplayed()
        composeRule.onNodeWithText("Track purchase").assertIsDisplayed()
    }

    @Test
    fun settingUserUpdatesDashboardState() {
        composeRule.onNodeWithText("Set user_123")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithText("user_123").assertIsDisplayed()
    }
}
