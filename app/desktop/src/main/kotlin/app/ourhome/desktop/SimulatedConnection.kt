package app.ourhome.desktop

import app.ourhome.sync.domain.HomeApi
import app.ourhome.sync.infrastructure.KtorHomeApi
import app.ourhome.sync.infrastructure.homeHttpClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import java.io.IOException

/** A phone's connection. While it is down, no request leaves the phone. */
internal class SimulatedConnection : AutoCloseable {
    val isUp = MutableStateFlow(true)

    val returned: Flow<Unit> = isUp.drop(1).filter { it }.map { }

    private val client =
        HttpClient(OkHttp) {
            engine {
                addInterceptor { chain ->
                    if (!isUp.value) throw IOException("The simulated phone is offline")
                    chain.proceed(chain.request())
                }
            }
        }

    fun homeApi(
        server: Server,
        member: Member,
    ): HomeApi = KtorHomeApi(server.address, homeHttpClient(client), server.home) { member.login }

    override fun close() = client.close()
}
