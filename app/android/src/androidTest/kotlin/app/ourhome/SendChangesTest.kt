package app.ourhome

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** What only a real Android can show: what was done without a connection is sent after the app is closed. */
@OptIn(ExperimentalTestApi::class)
class SendChangesTest {
    @get:Rule
    val screen = createEmptyComposeRule()

    private val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as SignedInApplication

    @Before
    fun controlTheConnection() = WorkManagerTestInitHelper.initializeTestWorkManager(app)

    @After
    fun turnTheServerOff() {
        app.server.isOut = true
    }

    @Test
    fun sendsWhatWasDoneOfflineWithTheAppClosed() {
        val activity = ActivityScenario.launch(MainActivity::class.java)
        screen.onNodeWithText("Add").performClick()
        screen.onNode(hasSetTextAction()).performTextInput(TASK)
        screen.onNodeWithText("Save routine").performClick()
        // The text field has the same text until the list opens.
        screen.waitUntilExactlyOneExists(hasText(TASK) and !hasSetTextAction(), TIMEOUT)
        activity.moveToState(Lifecycle.State.DESTROYED)

        app.server.isOut = false
        assertEquals(WorkInfo.State.ENQUEUED, work().state)
        assertEquals(emptyList<String>(), app.server.changes)

        WorkManagerTestInitHelper.getTestDriver(app)!!.setAllConstraintsMet(work().id)
        val end = System.currentTimeMillis() + TIMEOUT
        while (work().state != WorkInfo.State.SUCCEEDED && System.currentTimeMillis() < end) Thread.sleep(POLL)
        assertEquals(WorkInfo.State.SUCCEEDED, work().state)
        assertEquals("routines", app.server.changes.last())
    }

    private fun work() =
        WorkManager
            .getInstance(app)
            .getWorkInfosForUniqueWork(SendChanges.NAME)
            .get()
            .single()

    private companion object {
        const val TASK = "Feed the cat"
        const val TIMEOUT = 10_000L
        const val POLL = 50L
    }
}
