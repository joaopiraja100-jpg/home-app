package app.ourhome.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import app.ourhome.App
import app.ourhome.AppDependencies
import app.ourhome.Session
import app.ourhome.Surroundings
import app.ourhome.homes.domain.Person
import app.ourhome.sync.domain.SyncEvent
import kotlinx.datetime.TimeZoneContext
import java.nio.file.Files
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CopyOnWriteArraySet
import kotlin.time.Duration

internal class Account(
    val server: Server,
    val member: Member,
)

/**
 * A person using the real app without a phone: they tap and type, and see only what is on the screen.
 * The app keeps its data in a real database.
 */
@Suppress("TooManyFunctions") // One for each thing a person can do with a phone.
@OptIn(ExperimentalTestApi::class)
class SimulatedPhone internal constructor(
    private val ui: SkikoComposeUiTest,
    private val surroundings: SimulatedSurroundings,
    internal val name: String,
    private val account: Account?,
) {
    private val data = Files.createTempDirectory("simulated-phone")
    private val connection = SimulatedConnection()
    private var running by mutableStateOf<OpenApp?>(null)

    /** The keys of the changes that nobody answered yet. */
    internal val unsent = CopyOnWriteArraySet<String>()

    /** Everything the person typed. */
    internal val typed: List<String> get() = surroundings.typed

    /** How many times the app asked the system to send its changes later, even if it is closed. */
    @Volatile var timesAskedToSendLater = 0
        private set

    /** Everything the app wrote in its log. */
    val logged = CopyOnWriteArrayList<String>()
    internal val isOnline get() = connection.isUp.value
    internal val isSyncing get() = account != null && running?.lifecycle?.currentState == Lifecycle.State.RESUMED

    init {
        openApp()
    }

    @Composable
    internal fun Screen() {
        Box(Modifier.size(WIDTH.dp, HEIGHT.dp).testTag(name)) {
            running?.let { app ->
                CompositionLocalProvider(LocalLifecycleOwner provides app, LocalViewModelStoreOwner provides app) {
                    App(app.dependencies)
                }
            }
        }
    }

    fun openApp() {
        val session =
            account?.let { Session(Person(it.member.id, it.member.name), connection.homeApi(it.server, it.member)) }
        val phone =
            Surroundings(
                clock = surroundings.clock,
                timeZone = TimeZoneContext.System.get("America/Sao_Paulo"),
                pause = surroundings::pause,
                connectionReturned = connection.returned,
                sendLater = { timesAskedToSendLater++ },
                log = ::log,
            )
        val database = openDatabase(data)
        running = ui.runOnUiThread { OpenApp(AppDependencies(database, phone, session), database::close) }
    }

    fun closeApp() {
        val closing = running ?: return
        ui.waitForIdle()
        ui.runOnUiThread { closing.destroy() }
        running = null
        ui.waitForIdle()
        closing.closeDatabase()
    }

    /** Closes the app before it has the time to do anything about the tap. */
    fun tapAndCloseApp(text: String) {
        val closing = checkNotNull(running) { "The app is closed" }
        val askedBefore = timesAskedToSendLater
        val button = node(hasText(text) and hasClickAction())
        ui.waitForIdle()
        ui.runOnUiThread {
            button.performClick()
            closing.destroy()
            running = null
        }
        ui.waitForIdle()
        surroundings.waitFor("$name: what was done to be kept and sent later") { timesAskedToSendLater > askedBefore }
        closing.closeDatabase()
    }

    /** The person goes to another app; this one stays open behind it. */
    fun leaveApp() = moveApp(Lifecycle.State.CREATED)

    fun returnToApp() = moveApp(Lifecycle.State.RESUMED)

    fun loseConnection() {
        connection.isUp.value = false
    }

    fun recoverConnection() {
        connection.isUp.value = true
    }

    fun wait(duration: Duration) = surroundings.wait(duration)

    fun tap(text: String) {
        sees(text)
        touch(node(hasText(text) and hasClickAction()))
    }

    fun tapControl(description: String) {
        surroundings.waitFor("$name: a control described as '$description'") {
            finds(hasContentDescription(description)) && node(hasContentDescription(description)).isDisplayed()
        }
        touch(node(hasContentDescription(description)))
    }

    /** Two taps so fast that the screen has no time to change between them. */
    fun doubleTapControl(description: String) {
        ui.waitForIdle()
        val control = node(hasContentDescription(description))
        ui.runOnUiThread { repeat(2) { control.performClick() } }
    }

    fun type(text: String) {
        surroundings.typed += text
        node(hasSetTextAction()).performTextInput(text)
    }

    fun sees(text: String) = surroundings.waitFor("$name: the text '$text'") { finds(hasText(text)) }

    fun doesNotSee(text: String) = surroundings.waitFor("$name: the text '$text' to go away") { !finds(hasText(text)) }

    /** Saves what is on the screen. Does nothing in tests. */
    fun screenshot(name: String) = surroundings.screenshot(name)

    internal fun discard() {
        closeApp()
        connection.close()
        data.toFile().deleteRecursively()
    }

    private fun log(event: SyncEvent) {
        when (event.name) {
            "change_made" -> unsent += checkNotNull(event.change)
            "change_sent", "change_rejected" -> unsent -= checkNotNull(event.change)
        }
        logged += event.toString()
        surroundings.log(name, event.toString())
    }

    private fun finds(matcher: SemanticsMatcher) = ui.onAllNodes(onThisPhone(matcher)).fetchSemanticsNodes().isNotEmpty()

    private fun node(matcher: SemanticsMatcher) = ui.onNode(onThisPhone(matcher))

    private fun onThisPhone(matcher: SemanticsMatcher) = matcher and hasAnyAncestor(hasTestTag(name))

    private fun moveApp(state: Lifecycle.State) {
        val app = checkNotNull(running) { "The app is closed" }
        ui.waitForIdle()
        ui.runOnUiThread { app.lifecycle.currentState = state }
    }

    /** On the desktop the test library sends input outside the main thread, which a phone never does. */
    private fun touch(node: SemanticsNodeInteraction) {
        ui.waitForIdle()
        ui.runOnUiThread { node.performClick() }
    }
}

/** What the system keeps for an open app and throws away when it closes. */
private class OpenApp(
    val dependencies: AppDependencies,
    val closeDatabase: () -> Unit,
) : LifecycleOwner,
    ViewModelStoreOwner {
    override val lifecycle = LifecycleRegistry(this).apply { currentState = Lifecycle.State.RESUMED }
    override val viewModelStore = ViewModelStore()

    fun destroy() {
        lifecycle.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
    }
}
