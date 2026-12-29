package app.ourhome.sync.infrastructure

import app.ourhome.contract.apis.DefaultApi
import app.ourhome.contract.infrastructure.HttpResponse
import app.ourhome.contract.models.Changes
import app.ourhome.contract.models.NewCompletion
import app.ourhome.contract.models.UndoCompletionRequest
import app.ourhome.homes.domain.Person
import app.ourhome.sync.domain.HomeApi
import app.ourhome.sync.domain.HomeChanges
import app.ourhome.sync.domain.NoAnswer
import app.ourhome.sync.domain.Rejection
import app.ourhome.tasks.domain.Category
import app.ourhome.tasks.domain.Completion
import app.ourhome.tasks.domain.CompletionUndone
import app.ourhome.tasks.domain.Routine
import app.ourhome.tasks.domain.RoutineAdded
import app.ourhome.tasks.domain.TaskChange
import app.ourhome.tasks.domain.TaskCompleted
import io.ktor.client.HttpClient
import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.ContentConvertException
import io.ktor.serialization.kotlinx.json.json
import io.ktor.util.reflect.typeInfo
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlin.time.Duration.Companion.seconds
import app.ourhome.contract.models.Category as ContractCategory
import app.ourhome.contract.models.Rejection as ContractRejection
import app.ourhome.contract.models.Routine as ContractRoutine

/** Talks to our API for one person in one home, with the client generated from the contract. */
class KtorHomeApi(
    baseUrl: String,
    client: HttpClient,
    private val homeId: String,
    private val login: suspend () -> String,
) : HomeApi {
    private val routes = DefaultApi(baseUrl, client)

    override suspend fun send(change: TaskChange): Rejection? = ask { rejectionIn(request(change)) }

    private suspend fun rejectionIn(answer: HttpResponse<Unit>): Rejection? =
        when (answer.status) {
            APPLIED -> null

            // Only our API gives a reason. Without one, something in between refused it and the change is kept.
            MALFORMED, REJECTED -> Rejection(answer.typedBody<ContractRejection>(typeInfo<ContractRejection>()).reason)

            else -> throw NoAnswer("status ${answer.status}")
        }

    private suspend fun DefaultApi.request(change: TaskChange): HttpResponse<Unit> =
        when (change) {
            is RoutineAdded -> addRoutine(homeId, change.id, change.routine.toContract())
            is TaskCompleted -> completeTask(homeId, change.id, change.completion.toContract())
            is CompletionUndone -> undoCompletion(homeId, change.completionId, change.id, UndoCompletionRequest(change.undoneAt))
        }

    override suspend fun changedAfter(cursor: Long?): HomeChanges = ask { changesIn(getChanges(homeId, cursor)) }

    private suspend fun changesIn(answer: HttpResponse<Changes>): HomeChanges {
        if (answer.status != OK) throw NoAnswer("status ${answer.status}")
        return answer.body().toHomeChanges()
    }

    /** Anything that is not an answer of our API, such as the page of a hotel's Wi-Fi, means trying again later. */
    private suspend fun <T> ask(request: suspend DefaultApi.() -> T): T =
        try {
            routes.setBearerToken(login())
            routes.request()
        } catch (failure: IOException) {
            throw NoAnswer("no connection", failure)
        } catch (failure: ContentConvertException) {
            throw NoAnswer("unexpected answer", failure)
        } catch (failure: NoTransformationFoundException) {
            throw NoAnswer("unexpected answer", failure)
        }
}

/** The simulation gives it a client whose connection it controls. */
fun homeHttpClient(platform: HttpClient = HttpClient()): HttpClient =
    platform.config {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        install(HttpTimeout) { requestTimeoutMillis = 15.seconds.inWholeMilliseconds }
    }

private const val OK = 200
private const val APPLIED = 204
private const val MALFORMED = 400
private const val REJECTED = 422

private fun Routine.toContract() = ContractRoutine(id, name, category.toContract(), date, createdAt)

private fun Completion.toContract() = NewCompletion(id, routineId, taskDate, completedAt = markedAt)

private fun Changes.toHomeChanges(): HomeChanges {
    val names = people.associate { it.id to it.name }
    return HomeChanges(
        people = people.map { Person(it.id, it.name) },
        routines = routines.map { Routine(it.id, it.name, it.category.toCategory(), it.date, it.createdAt) },
        completions =
            completions.map {
                Completion(
                    it.id,
                    it.routineId,
                    it.taskDate,
                    it.completedAt,
                    Person(it.completedBy, names[it.completedBy].orEmpty()),
                    it.undoneAt,
                )
            },
        cursor = cursor,
        more = more,
    )
}

private fun Category.toContract() =
    when (this) {
        Category.HOME -> ContractCategory.home
        Category.PLANTS -> ContractCategory.plants
        Category.PETS -> ContractCategory.pets
        Category.PERSONAL -> ContractCategory.personal
    }

private fun ContractCategory.toCategory() =
    when (this) {
        ContractCategory.home -> Category.HOME
        ContractCategory.plants -> Category.PLANTS
        ContractCategory.pets -> Category.PETS
        ContractCategory.personal -> Category.PERSONAL
    }
