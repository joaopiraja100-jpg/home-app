package app.ourhome.desktop

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import app.ourhome.App
import app.ourhome.AppDependencies
import kotlinx.datetime.TimeZoneContext
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import kotlin.io.path.createDirectories
import kotlin.io.path.writeBytes
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

val english: Locale = Locale.US
val portuguese: Locale = Locale.forLanguageTag("pt-BR")

/**
 * A person using the real app without a phone: they tap and type, and see only what is on the screen.
 * The app keeps its data in a real database and reads a clock that moves only with [wait].
 */
@Suppress("TooManyFunctions") // One for each thing a person can do with a phone.
@OptIn(ExperimentalTestApi::class)
class SimulatedPhone internal constructor(
    private val ui: SkikoComposeUiTest,
    private val screenshots: Path?,
) {
    private val data = Files.createTempDirectory("simulated-phone")
    private var now = Instant.parse("2026-12-26T11:12:00Z")
    private var running by mutableStateOf<OpenApp?>(null)
    private var screenshotCount = 0

    /** What the phone keeps, for a result that no screen shows yet. */
    val database get() = checkNotNull(running) { "The app is closed" }.dependencies.database

    init {
        openApp()
        ui.setContent {
            running?.let { app ->
                CompositionLocalProvider(LocalLifecycleOwner provides app, LocalViewModelStoreOwner provides app) {
                    App(app.dependencies)
                }
            }
        }
    }

    fun openApp() {
        val clock =
            object : Clock {
                override fun now() = this@SimulatedPhone.now
            }
        val timeZone = TimeZoneContext.System.get("America/Sao_Paulo")
        running = ui.runOnUiThread { OpenApp(AppDependencies(openDatabase(data), clock, timeZone)) }
    }

    fun closeApp() {
        val closing = running ?: return
        ui.waitForIdle()
        ui.runOnUiThread { closing.destroy() }
        running = null
        ui.waitForIdle()
        closing.dependencies.database.close()
    }

    /** The person goes to another app; this one stays open behind it. */
    fun leaveApp() = moveApp(Lifecycle.State.CREATED)

    fun returnToApp() = moveApp(Lifecycle.State.RESUMED)

    fun wait(duration: Duration) {
        now += duration
    }

    fun tap(text: String) {
        sees(text)
        touch(ui.onNode(hasText(text) and hasClickAction()))
    }

    fun tapControl(description: String) {
        ui.waitUntil("a control described as '$description'", TIMEOUT) {
            ui.onNodeWithContentDescription(description).isDisplayed()
        }
        touch(ui.onNodeWithContentDescription(description))
    }

    /** Two taps so fast that the screen has no time to change between them. */
    fun doubleTapControl(description: String) {
        ui.waitForIdle()
        val control = ui.onNodeWithContentDescription(description)
        ui.runOnUiThread { repeat(2) { control.performClick() } }
    }

    fun type(text: String) = ui.onNode(hasSetTextAction()).performTextInput(text)

    fun sees(text: String) = ui.waitUntil("the text '$text'", TIMEOUT) { ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    fun doesNotSee(text: String) =
        ui.waitUntil("the text '$text' to go away", TIMEOUT) { ui.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }

    /** Saves what is on the screen, numbered in the order it happened. Does nothing in tests. */
    fun screenshot(name: String) {
        val folder = screenshots?.createDirectories() ?: return
        screenshotCount++
        ui.waitForIdle()
        val image = Image.makeFromBitmap(ui.onRoot().captureToImage().asSkiaBitmap())
        val png = checkNotNull(image.encodeToData(EncodedImageFormat.PNG)) { "The screenshot '$name' could not be encoded" }
        folder.resolve("${screenshotCount.toString().padStart(2, '0')}-$name.png").writeBytes(png.bytes)
    }

    internal fun discard() {
        closeApp()
        data.toFile().deleteRecursively()
    }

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

    private companion object {
        const val TIMEOUT = 5_000L
    }
}

/** What the system keeps for an open app and throws away when it closes. */
private class OpenApp(
    val dependencies: AppDependencies,
) : LifecycleOwner,
    ViewModelStoreOwner {
    override val lifecycle = LifecycleRegistry(this).apply { currentState = Lifecycle.State.RESUMED }
    override val viewModelStore = ViewModelStore()

    fun destroy() {
        lifecycle.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
    }
}

@OptIn(ExperimentalTestApi::class)
fun onAPhone(
    language: Locale = english,
    screenshots: Path? = null,
    actions: SimulatedPhone.() -> Unit,
) {
    val before = Locale.getDefault()
    Locale.setDefault(language)
    try {
        runSkikoComposeUiTest(size = Size(WIDTH * DENSITY, HEIGHT * DENSITY), density = Density(DENSITY)) {
            val phone = SimulatedPhone(this, screenshots)
            try {
                phone.actions()
            } finally {
                phone.discard()
            }
        }
    } finally {
        Locale.setDefault(before)
    }
}

private const val WIDTH = 390f
private const val HEIGHT = 844f
private const val DENSITY = 2f
