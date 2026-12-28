package app.ourhome.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.nio.file.Path
import java.nio.file.StandardOpenOption.APPEND
import java.nio.file.StandardOpenOption.CREATE
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.io.path.createDirectories
import kotlin.io.path.writeBytes
import kotlin.io.path.writeText
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

val english: Locale = Locale.US
val portuguese: Locale = Locale.forLanguageTag("pt-BR")

/** The server that the phones of a home talk to, and who lives there. */
class Server(
    val address: String,
    val home: String,
    val people: List<Member>,
)

class Member(
    val id: String,
    val name: String,
    val login: String,
)

/** Two people, each with a phone. Time is the same for both and moves only with [wait]. */
class SimulatedHome internal constructor(
    private val surroundings: SimulatedSurroundings,
    val marina: SimulatedPhone,
    val caio: SimulatedPhone,
) {
    private val phones = listOf(marina, caio)

    fun wait(duration: Duration) {
        waitFor("the phones to be ready for the time to pass") { surroundings.pauses.size == phones.count { it.isSyncing } }
        surroundings.wait(duration)
    }

    /**
     * Lets the phones that are online send what they have, and then moves on to the next time they ask for what changed.
     * A tap takes a moment to be kept, so first check that its result is on the screen.
     */
    fun nextSync() {
        waitFor("the changes to be sent") { phones.none { it.isSyncing && it.isOnline && it.unsent.isNotEmpty() } }
        wait(SYNC_INTERVAL)
    }

    /** For what no screen shows, such as what arrived at the server. */
    fun waitFor(
        what: String,
        happened: () -> Boolean,
    ) = surroundings.waitFor(what, happened)

    /** Saves both screens, side by side. */
    fun screenshot(name: String) = surroundings.screenshot(name)

    /** Everything a person typed on either phone, for the check of the logs. */
    val typed: List<String> get() = surroundings.typed
}

/** What is around the phones: the time, and the folder where the screens and the logs are saved, if there is one. */
@OptIn(ExperimentalTestApi::class)
internal class SimulatedSurroundings(
    private val ui: SkikoComposeUiTest,
    private val output: Path?,
) {
    private val now = MutableStateFlow(Instant.parse("2026-12-26T11:12:00Z"))
    private var screenshotCount = 0

    /** When each pause that is going on ends. */
    val pauses = CopyOnWriteArrayList<Instant>()
    val typed = CopyOnWriteArrayList<String>()

    val clock =
        object : Clock {
            override fun now() = now.value
        }

    fun wait(duration: Duration) {
        now.value += duration
    }

    suspend fun pause(duration: Duration) {
        val end = now.value + duration
        pauses += end
        try {
            now.first { it >= end }
        } finally {
            pauses -= end
        }
    }

    fun waitFor(
        what: String,
        happened: () -> Boolean,
    ) = ui.waitUntil(what, TIMEOUT) { happened() }

    /** Numbered in the order it happened. */
    fun screenshot(name: String) {
        val folder = output?.createDirectories() ?: return
        screenshotCount++
        ui.waitForIdle()
        val image = Image.makeFromBitmap(ui.onNodeWithTag(PHONES).captureToImage().asSkiaBitmap())
        val png = checkNotNull(image.encodeToData(EncodedImageFormat.PNG)) { "The screenshot '$name' could not be encoded" }
        folder.resolve("${screenshotCount.toString().padStart(2, '0')}-$name.png").writeBytes(png.bytes)
    }

    @Synchronized
    fun log(
        phone: String,
        line: String,
    ) {
        output?.createDirectories()?.resolve("$phone.log")?.writeText("${now.value} $line\n", options = arrayOf(CREATE, APPEND))
    }
}

/** One phone where nobody signed in. */
fun onAPhone(
    language: Locale = english,
    output: Path? = null,
    actions: SimulatedPhone.() -> Unit,
) = simulate(language, output, listOf("phone" to null)) { _, phones -> phones.single().actions() }

/** Two phones of the same home, both open and online. */
fun inAHome(
    server: Server,
    language: Locale = english,
    output: Path? = null,
    actions: SimulatedHome.() -> Unit,
) = simulate(language, output, server.people.map { it.name.lowercase() to Account(server, it) }) { surroundings, (marina, caio) ->
    SimulatedHome(surroundings, marina, caio).actions()
}

@OptIn(ExperimentalTestApi::class)
private fun simulate(
    language: Locale,
    output: Path?,
    owners: List<Pair<String, Account?>>,
    actions: (SimulatedSurroundings, List<SimulatedPhone>) -> Unit,
) {
    val before = Locale.getDefault()
    Locale.setDefault(language)
    try {
        val width = WIDTH * owners.size + GAP * (owners.size - 1)
        runSkikoComposeUiTest(size = Size(width * DENSITY, HEIGHT * DENSITY), density = Density(DENSITY)) {
            val surroundings = SimulatedSurroundings(this, output)
            val phones = owners.map { (name, account) -> SimulatedPhone(this, surroundings, name, account) }
            setContent {
                Row(Modifier.testTag(PHONES), Arrangement.spacedBy(GAP.dp)) { phones.forEach { it.Screen() } }
            }
            try {
                actions(surroundings, phones)
            } finally {
                phones.forEach { it.discard() }
            }
        }
    } finally {
        Locale.setDefault(before)
    }
}

/** The same as in the app, written again so that a change there is noticed here. */
private val SYNC_INTERVAL = 10.seconds
internal const val TIMEOUT = 5_000L
private const val PHONES = "phones"
internal const val WIDTH = 390f
internal const val HEIGHT = 844f
private const val GAP = 24f
private const val DENSITY = 2f
