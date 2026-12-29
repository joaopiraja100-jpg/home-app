package app.ourhome

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test

/** What only a real Android can show: the installed app opens and keeps its data when Android recreates it. */
@OptIn(ExperimentalTestApi::class)
class AppOnAndroidTest {
    @get:Rule
    val app = createAndroidComposeRule<MainActivity>()

    @Test
    fun completesATaskAndKeepsItAfterBeingRecreated() {
        app.onNodeWithText("Add").performClick()
        app.onNode(hasSetTextAction()).performTextInput(TASK)
        app.onNodeWithText("Save routine").performClick()
        // The text field has the same text until the list opens.
        app.waitUntilExactlyOneExists(hasText(TASK) and !hasSetTextAction(), TIMEOUT)

        app.onNodeWithContentDescription("Complete: $TASK").performClick()
        app.waitUntilExactlyOneExists(hasText("Done by you", substring = true), TIMEOUT)

        app.activityRule.scenario.recreate()
        app.waitUntilExactlyOneExists(hasText("Done by you", substring = true), TIMEOUT)
    }

    private companion object {
        const val TASK = "Water the fern"
        const val TIMEOUT = 10_000L
    }
}
