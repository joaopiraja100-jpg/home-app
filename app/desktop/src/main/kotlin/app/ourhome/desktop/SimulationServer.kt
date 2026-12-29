package app.ourhome.desktop

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Path
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.io.path.name
import kotlin.io.path.pathString
import kotlin.io.path.readLines
import kotlin.io.path.readText
import kotlin.time.Instant

/** Runs a scenario with the real API and a new database, and then checks what the phones and the API logged. */
internal fun runWithApi(
    program: Path,
    language: Locale,
    folder: Path,
    actions: SimulatedHome.() -> Unit,
): String {
    val apiLog = folder.resolve(API_LOG)
    val api = ProcessBuilder(program.pathString).redirectError(apiLog.toFile()).start()
    try {
        val server = api.inputReader().readLine()?.let(::readServer) ?: error("The API did not start: ${apiLog.readText()}")
        val typed = mutableListOf<String>()
        inAHome(server, language, folder) {
            actions()
            typed += this.typed
            nextSync()
            // The screen can change a moment before the line is written.
            waitFor("every change to be in the logs of both phones and of the API") { notFollowed(folder, server).isEmpty() }
        }
        checkNothingPersonal(
            logs = server.people.map { folder.logOf(it) }.plusElement(apiLog),
            personal = typed + server.people.flatMap { listOf(it.name, it.login) },
        )
        return "${changesMade(folder, server).size} changes followed from one phone to the other, screens and logs in $folder"
    } finally {
        // It stops when its input closes, and removes the database.
        api.outputStream.close()
        if (!api.waitFor(STOP_SECONDS, TimeUnit.SECONDS)) api.destroyForcibly()
    }
}

private fun readServer(line: String): Server {
    fun JsonElement.text(name: String) = jsonObject.getValue(name).jsonPrimitive.content
    val ready = Json.parseToJsonElement(line)
    return Server(
        address = ready.text("address"),
        home = ready.text("home"),
        people =
            ready.jsonObject
                .getValue("people")
                .jsonArray
                .map { Member(it.text("id"), it.text("name"), it.text("login")) },
    )
}

/** Every scenario needs it: a log never has what a person typed, a name or a login. */
internal fun checkNothingPersonal(
    logs: List<Path>,
    personal: List<String>,
) {
    logs.forEach { log ->
        val text = log.readText()
        check(personal.none { text.contains(it, ignoreCase = true) }) { "${log.name} has something a person typed, a name or a login" }
    }
}

/** The changes that did not leave a trace on the phone where they were made, on the API or on the other phone. */
private fun notFollowed(
    folder: Path,
    server: Server,
): List<String> {
    val api = folder.resolve(API_LOG).readLines()
    return changesMade(folder, server)
        .filterNot { (phone, line) ->
            val change = field(line, "change")
            val record = field(line, "record")
            val sent = folder.logOf(phone).readLines().find { "event=change_sent change=$change" in it }
            val there = folder.logOf(server.people.single { it != phone }).readLines()
            sent != null &&
                api.any { "\"status\":204" in it && change in it } &&
                // An undo arrives with the ID of its completion, so what arrived before it was sent does not count.
                there.any { "event=received record=$record" in it && time(it) >= time(sent) }
        }.map { (_, line) -> line }
}

private fun changesMade(
    folder: Path,
    server: Server,
): List<Pair<Member, String>> =
    server.people
        .flatMap { phone ->
            folder
                .logOf(phone)
                .readLines()
                .filter { "event=change_made" in it }
                .map { phone to it }
        }.also { check(it.isNotEmpty()) { "No change was logged" } }

private fun Path.logOf(member: Member) = resolve("${member.name.lowercase()}.log")

private fun field(
    line: String,
    name: String,
) = line.substringAfter(" $name=").substringBefore(" ")

private fun time(line: String) = Instant.parse(line.substringBefore(" "))

private const val API_LOG = "api.log"
private const val STOP_SECONDS = 10L
