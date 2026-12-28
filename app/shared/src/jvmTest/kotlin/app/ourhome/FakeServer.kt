package app.ourhome

import app.ourhome.contract.models.Changes
import app.ourhome.contract.models.Completion
import app.ourhome.contract.models.NewCompletion
import app.ourhome.contract.models.Person
import app.ourhome.contract.models.Rejection
import app.ourhome.contract.models.Routine
import app.ourhome.contract.models.UndoCompletionRequest
import app.ourhome.desktop.Member
import app.ourhome.desktop.Server
import app.ourhome.desktop.SimulatedHome
import app.ourhome.desktop.inAHome
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.serialization.json.Json
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors

/** Answers the routes of the contract, with the classes generated from it, and can fail in the ways a real server does. */
class FakeServer : AutoCloseable {
    /** Marina's and Caio's phones find this server at its address. */
    val home: Server

    /** What the next requests get instead of an answer, until it is null again. */
    @Volatile var trouble: Trouble? = null

    /** A routine with this name is refused for good. */
    @Volatile var refusedName: String? = null

    /** How much fits in one answer about what changed. */
    @Volatile var pageSize = Int.MAX_VALUE

    /** Runs before each answer about what changed, for a test that needs it to take long. */
    @Volatile var beforeChanges: () -> Unit = {}

    /** The keys of the changes, in the order they arrived, with the repeated ones. */
    val keys = CopyOnWriteArrayList<String>()

    val routines get() = synchronized(records) { records.values.map { it.last() }.filterIsInstance<Routine>() }
    val completions get() = synchronized(records) { records.values.map { it.last() }.filterIsInstance<Completion>() }

    /** Every record by its ID, as it was in each version. The version is the position in [versions]. */
    private val records = LinkedHashMap<String, MutableList<Any>>()
    private val versions = mutableListOf<String>()
    private val applied = mutableSetOf<String>()

    private val threads = Executors.newCachedThreadPool()
    private val http = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)

    init {
        http.executor = threads
        http.createContext("/") { exchange -> exchange.use(::answer) }
        http.start()
        home =
            Server(
                address = "http://127.0.0.1:${http.address.port}",
                home = "home",
                people = listOf(Member("person-1", "Marina", "login-1"), Member("person-2", "Caio", "login-2")),
            )
    }

    override fun close() {
        http.stop(0)
        threads.shutdownNow()
    }

    private fun answer(exchange: HttpExchange) {
        val key = exchange.requestHeaders.getFirst("Idempotency-Key")
        key?.let(keys::add)
        val person = home.people.find { exchange.requestHeaders.getFirst("Authorization") == "Bearer ${it.login}" }
        val trouble = trouble
        when {
            trouble is Trouble.Status -> {
                exchange.reply(trouble.status)
            }

            trouble is Trouble.StrangePage -> {
                exchange.reply(OK, "<html>Welcome to our Wi-Fi</html>", "text/html")
            }

            person == null -> {
                exchange.reply(UNAUTHORIZED)
            }

            key == null -> {
                beforeChanges()
                exchange.reply(OK, Json.encodeToString(changesAfter(exchange.cursor())), "application/json")
            }

            else -> {
                val rejection = applyOnce(key, exchange, person)
                when {
                    trouble is Trouble.LostAnswer -> Unit
                    rejection == null -> exchange.reply(APPLIED)
                    else -> exchange.reply(REJECTED, Json.encodeToString(rejection), "application/json")
                }
            }
        }
    }

    private fun applyOnce(
        key: String,
        exchange: HttpExchange,
        person: Member,
    ): Rejection? =
        synchronized(records) {
            if (key in applied) null else apply(exchange, person)?.let(::Rejection).also { if (it == null) applied += key }
        }

    /** Returns the reason when the change is refused. */
    private fun apply(
        exchange: HttpExchange,
        person: Member,
    ): String? {
        val path =
            exchange.requestURI.path
                .removePrefix("/v1/homes/${home.home}/")
                .split("/")
        val body = exchange.requestBody.readBytes().decodeToString()
        return when (path.last()) {
            "routines" -> {
                val routine = Json.decodeFromString<Routine>(body)
                if (routine.name == refusedName) "refused" else save(routine.id, routine)
            }

            "completions" -> {
                val new = Json.decodeFromString<NewCompletion>(body)
                val completion = Completion(new.id, new.routineId, new.taskDate, new.completedAt, completedBy = person.id)
                if (new.routineId in records) save(new.id, completion) else "routine_not_found"
            }

            "undo" -> {
                val undone = Json.decodeFromString<UndoCompletionRequest>(body)
                val completion = records[path[1]]?.last() as? Completion
                if (completion == null) "completion_not_found" else save(completion.id, completion.copy(undoneAt = undone.undoneAt))
            }

            else -> {
                error("The contract has no route ${exchange.requestURI.path}")
            }
        }
    }

    private fun save(
        id: String,
        record: Any,
    ): String? {
        records.getOrPut(id) { mutableListOf() } += record
        versions += id
        return null
    }

    private fun changesAfter(cursor: Int): Changes =
        synchronized(records) {
            val end = minOf(versions.size.toLong(), cursor + pageSize.toLong()).toInt()
            val changed = versions.subList(cursor, end).distinct().map { records.getValue(it).last() }
            Changes(
                cursor = end.toLong(),
                more = end < versions.size,
                people = home.people.map { Person(it.id, it.name) },
                routines = changed.filterIsInstance<Routine>(),
                completions = changed.filterIsInstance<Completion>(),
            )
        }

    private fun HttpExchange.cursor() = requestURI.query?.removePrefix("after=")?.toInt() ?: 0

    private fun HttpExchange.reply(
        status: Int,
        body: String = "",
        type: String? = null,
    ) {
        type?.let { responseHeaders.add("Content-Type", it) }
        val bytes = body.encodeToByteArray()
        sendResponseHeaders(status, if (bytes.isEmpty()) NO_BODY else bytes.size.toLong())
        responseBody.write(bytes)
    }

    private companion object {
        const val OK = 200
        const val APPLIED = 204
        const val UNAUTHORIZED = 401
        const val REJECTED = 422
        const val NO_BODY = -1L
    }
}

sealed interface Trouble {
    data class Status(
        val status: Int,
    ) : Trouble

    /** Something between the phone and the server answers in its place. */
    data object StrangePage : Trouble

    /** The change arrives, but the connection drops before the answer. */
    data object LostAnswer : Trouble
}

/** Marina's and Caio's phones, both open and online. */
fun withTwoPhones(
    language: Locale = Locale.US,
    actions: SimulatedHome.(FakeServer) -> Unit,
) = FakeServer().use { server -> inAHome(server.home, language) { actions(server) } }
