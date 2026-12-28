package app.ourhome

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner
import app.ourhome.homes.domain.Person
import app.ourhome.sync.infrastructure.KtorHomeApi
import app.ourhome.sync.infrastructure.homeHttpClient
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/** The real app, with someone signed in and a server on the phone itself, which is out until a test needs it. */
class SignedInApplication : HomeApplication() {
    val server = TestServer()

    override fun session() = Session(Person("person", "Marina"), KtorHomeApi(server.address, homeHttpClient(), "home") { "login" })
}

class SignedInRunner : AndroidJUnitRunner() {
    override fun newApplication(
        loader: ClassLoader,
        name: String,
        context: Context,
    ): Application = super.newApplication(loader, SignedInApplication::class.java.name, context)
}

class TestServer {
    @Volatile var isOut = true

    /** The routes that got a change. */
    val changes = CopyOnWriteArrayList<String>()

    private val server =
        MockWebServer().apply {
            dispatcher =
                object : Dispatcher() {
                    override fun dispatch(request: RecordedRequest) = answer(request)
                }
        }

    // Android does not allow the network on the main thread, where the app starts.
    init {
        thread { server.start() }.join()
    }

    val address = "http://localhost:${server.port}"

    private fun answer(request: RecordedRequest) =
        when {
            isOut -> {
                MockResponse(code = 503)
            }

            request.method == "GET" -> {
                nothingChanged
            }

            else -> {
                changes += request.url.pathSegments.last()
                MockResponse(code = 204)
            }
        }

    private val nothingChanged get() =
        MockResponse
            .Builder()
            .addHeader("Content-Type", "application/json")
            .body("""{"people":[],"routines":[],"completions":[],"cursor":0,"more":false}""")
            .build()
}
