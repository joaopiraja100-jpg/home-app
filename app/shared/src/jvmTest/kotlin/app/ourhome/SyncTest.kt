package app.ourhome

import app.ourhome.desktop.SimulatedHome
import app.ourhome.desktop.portuguese
import java.util.concurrent.CountDownLatch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class SyncTest {
    @Test
    fun `the other phone shows who completed the task`() =
        withTwoPhones {
            marina.addRoutine("Water the fern", type = "Plants")
            marina.tapControl("Complete: Water the fern")
            marina.sees("Done by you, 08:12")
            nextSync()
            caio.sees("Done by Marina, 08:12")
            caio.sees("All done for today")
        }

    @Test
    fun `the name of who completed it follows the language of the phone`() =
        withTwoPhones(portuguese) {
            marina.tap("Adicionar")
            marina.type("Regar a samambaia")
            marina.tap("Salvar rotina")
            marina.tapControl("Concluir: Regar a samambaia")
            marina.sees("Feito por você, 08:12")
            nextSync()
            caio.sees("Feito por Marina, 08:12")
        }

    @Test
    fun `either person can undo what the other completed`() =
        withTwoPhones {
            marina.addRoutine("Water the fern")
            marina.tapControl("Complete: Water the fern")
            marina.sees("Done by you, 08:12")
            nextSync()
            caio.tapControl("Undo: Water the fern")
            caio.sees("1 task left")
            nextSync()
            marina.sees("1 task left")
        }

    @Test
    fun `a double tap sends one completion`() =
        withTwoPhones { server ->
            marina.addRoutine("Water the fern")
            marina.doubleTapControl("Complete: Water the fern")
            marina.sees("Done by you, 08:12")
            nextSync()
            caio.sees("Done by Marina, 08:12")
            assertEquals(1, server.completions.size)
        }

    @Test
    fun `when both complete the same task offline, the first one counts`() =
        withTwoPhones {
            marina.addRoutine("Water the fern")
            nextSync()
            caio.sees("Water the fern")
            marina.loseConnection()
            caio.loseConnection()
            caio.tapControl("Complete: Water the fern")
            caio.sees("Done by you, 08:12")
            wait(5.minutes)
            marina.tapControl("Complete: Water the fern")
            marina.sees("Done by you, 08:17")

            // Marina's arrives first, but Caio's was made first.
            marina.recoverConnection()
            nextSync()
            marina.sees("Done by you, 08:17")
            caio.recoverConnection()
            nextSync()
            marina.sees("Done by Caio, 08:12")
            caio.sees("Done by you, 08:12")
        }

    @Test
    fun `undoing a task that both completed brings it back for both`() =
        withTwoPhones {
            marina.addRoutine("Water the fern")
            nextSync()
            caio.sees("Water the fern")
            marina.loseConnection()
            marina.tapControl("Complete: Water the fern")
            marina.sees("Done by you, 08:12")
            wait(5.minutes)
            caio.tapControl("Complete: Water the fern")
            caio.sees("Done by you, 08:17")
            marina.recoverConnection()
            nextSync()
            caio.sees("Done by Marina, 08:12")
            caio.tapControl("Undo: Water the fern")
            caio.sees("1 task left")
            nextSync()
            marina.sees("1 task left")
            caio.sees("1 task left")
        }

    @Test
    fun `changes made offline are sent in order when the connection comes back`() =
        withTwoPhones { server ->
            marina.loseConnection()
            marina.addRoutine("Water the fern")
            marina.addRoutine("Take out the recycling")
            marina.tapControl("Complete: Water the fern")
            marina.sees("Done by you, 08:12")
            assertEquals(emptyList(), server.keys)

            marina.recoverConnection()
            waitFor("three changes") { server.keys.size == 3 }
            assertEquals(listOf("Water the fern", "Take out the recycling"), server.routines.map { it.name })
            nextSync()
            caio.sees("Done by Marina, 08:12")
            caio.sees("Take out the recycling")
        }

    @Test
    fun `changes made offline are still sent after closing the app`() =
        withTwoPhones {
            marina.loseConnection()
            marina.addRoutine("Water the fern")
            marina.tapControl("Complete: Water the fern")
            marina.sees("Done by you, 08:12")
            marina.closeApp()
            marina.recoverConnection()
            marina.openApp()
            marina.sees("Done by you, 08:12")
            nextSync()
            caio.sees("Done by Marina, 08:12")
        }

    @Test
    fun `returning to the app brings what changed`() =
        withTwoPhones {
            caio.leaveApp()
            marina.addRoutine("Water the fern")
            nextSync()
            caio.doesNotSee("Water the fern")
            caio.returnToApp()
            caio.sees("Water the fern")
        }

    @Test
    fun `the phone keeps its changes until the server answers, and sends each with the same key`() =
        listOf(
            Trouble.Status(400),
            Trouble.Status(401),
            Trouble.Status(404),
            Trouble.Status(500),
            Trouble.Status(503),
            Trouble.StrangePage,
            Trouble.LostAnswer,
        ).forEach { trouble ->
            withTwoPhones { server ->
                tryAgainAfter(server, trouble) { marina.addRoutine("Water the fern") }
                caio.sees("Water the fern")
                tryAgainAfter(server, trouble) { marina.tapControl("Complete: Water the fern") }
                caio.sees("All done for today")
                tryAgainAfter(server, trouble) { marina.tapControl("Undo: Water the fern") }
                caio.sees("1 task left")
                assertEquals(3, server.keys.distinct().size, "$trouble")
                assertEquals(1, server.completions.size, "$trouble")
            }
        }

    /** The server is in trouble when the person acts and at the next attempt, and then it answers again. */
    private fun SimulatedHome.tryAgainAfter(
        server: FakeServer,
        trouble: Trouble,
        act: () -> Unit,
    ) {
        val before = server.keys.size
        server.trouble = trouble
        act()
        waitFor("an attempt, $trouble") { server.keys.size > before }
        wait(10.seconds)
        waitFor("another attempt, $trouble") { server.keys.size > before + 1 }
        server.trouble = null
        wait(10.seconds)
        nextSync()
    }

    @Test
    fun `a rejected change disappears and does not hold back the others`() =
        withTwoPhones { server ->
            caio.addRoutine("Feed the cat")
            nextSync()
            marina.sees("Feed the cat")
            server.refusedName = "Water the fern"
            marina.loseConnection()
            marina.addRoutine("Water the fern")
            marina.tapControl("Complete: Water the fern")
            marina.addRoutine("Take out the recycling")
            marina.recoverConnection()
            marina.doesNotSee("Water the fern")
            marina.sees("Feed the cat")
            marina.sees("Take out the recycling")
            nextSync()
            caio.sees("Take out the recycling")
            caio.sees("2 tasks left")
        }

    @Test
    fun `what was saved is kept and sent even if the app closes at that moment`() =
        withTwoPhones { server ->
            marina.tap("Add")
            marina.type("Water the fern")
            marina.tapAndCloseApp("Save routine")
            assertEquals(emptyList(), server.routines)

            marina.openApp()
            marina.sees("Water the fern")
            nextSync()
            caio.sees("Water the fern")
        }

    @Test
    fun `the log says what arrived when the phone downloads everything`() =
        withTwoPhones { server ->
            caio.addRoutine("Feed the cat")
            nextSync()
            marina.sees("Feed the cat")
            server.refusedName = "Water the fern"
            marina.addRoutine("Water the fern")
            marina.doesNotSee("Water the fern")
            val afterwards =
                marina.logged
                    .dropWhile { "copy_replaced" !in it }
                    .drop(1)
                    .dropWhile { "copy_replaced" !in it }
            val feedTheCat = server.routines.single().id
            assertEquals(listOf("event=copy_replaced", "event=received record=$feedTheCat"), afterwards)
        }

    @Test
    fun `a change made while the phone downloads everything stays on the screen`() =
        withTwoPhones { server ->
            caio.addRoutine("Take out the recycling")
            waitFor("the routine") { server.routines.size == 1 }
            val release = CountDownLatch(1)
            server.beforeChanges = {
                release.await()
                // After this answer nothing else can be sent, so what is not on the screen would stay out of it.
                server.trouble = Trouble.Status(503)
            }
            server.refusedName = "Feed the cat"
            marina.addRoutine("Feed the cat")
            waitFor("the rejected change") { server.keys.size == 2 }
            marina.addRoutine("Water the fern")
            marina.tapControl("Complete: Water the fern")
            marina.sees("Done by you, 08:12")
            release.countDown()
            marina.doesNotSee("Feed the cat")
            marina.sees("Take out the recycling")
            marina.sees("Done by you, 08:12")

            server.beforeChanges = {}
            server.trouble = null
            wait(10.seconds)
            waitFor("the completion") { server.completions.size == 1 }
            nextSync()
            caio.sees("Done by Marina, 08:12")
        }

    @Test
    fun `everything arrives when it does not fit in one answer`() =
        withTwoPhones { server ->
            caio.closeApp()
            marina.addRoutine("Water the fern")
            marina.addRoutine("Take out the recycling")
            marina.tapControl("Complete: Water the fern")
            waitFor("the completion") { server.completions.size == 1 }
            server.pageSize = 1
            caio.openApp()
            caio.sees("Done by Marina, 08:12")
            caio.sees("Take out the recycling")
        }
}
