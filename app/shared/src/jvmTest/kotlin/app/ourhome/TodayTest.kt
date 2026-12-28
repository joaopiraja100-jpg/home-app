package app.ourhome

import app.ourhome.desktop.SimulatedPhone
import app.ourhome.desktop.onAPhone
import app.ourhome.desktop.portuguese
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

class TodayTest {
    @Test
    fun `an empty day says there is nothing to do`() =
        onAPhone {
            sees("Today")
            sees("Saturday,\nDecember 26")
            sees("Nothing for today")
        }

    @Test
    fun `a new routine appears in Today`() =
        onAPhone {
            addRoutine("Water the fern", type = "Plants")
            sees("Water the fern")
            sees("1 thing left")
            addRoutine("Take out the recycling")
            sees("2 things left")
        }

    @Test
    fun `completing a task records who did it and when`() =
        onAPhone {
            addRoutine("Water the fern")
            addRoutine("Take out the recycling")
            tapControl("Complete: Water the fern")
            sees("Done by you, 08:12")
            sees("1 thing left")
            tapControl("Complete: Take out the recycling")
            sees("All done for today")
        }

    @Test
    fun `a double tap completes the task once`() =
        onAPhone {
            addRoutine("Water the fern")
            doubleTapControl("Complete: Water the fern")
            sees("Done by you, 08:12")
            // No screen shows a repeated completion, but it would be sent to the other phone.
            val kept = runBlocking { database.tasks().routinesOn(LocalDate(2026, 12, 26)).first() }
            assertEquals(1, kept.values.single().size)
        }

    @Test
    fun `a completion can be undone and made again`() =
        onAPhone {
            addRoutine("Water the fern")
            tapControl("Complete: Water the fern")
            tapControl("Undo: Water the fern")
            sees("1 thing left")
            doesNotSee("Done by you, 08:12")
            wait(2.hours)
            tapControl("Complete: Water the fern")
            sees("Done by you, 10:12")
        }

    @Test
    fun `everything is still there after closing the app`() =
        onAPhone {
            addRoutine("Water the fern")
            addRoutine("Take out the recycling")
            tapControl("Complete: Water the fern")
            sees("Done by you, 08:12")
            closeApp()
            openApp()
            sees("Water the fern")
            sees("Done by you, 08:12")
            sees("Take out the recycling")
            sees("1 thing left")
        }

    @Test
    fun `opening the app on another day shows that day`() =
        onAPhone {
            addRoutine("Water the fern")
            closeApp()
            wait(1.days)
            openApp()
            sees("Sunday,\nDecember 27")
            sees("Nothing for today")
        }

    @Test
    fun `returning to the app on another day shows that day`() =
        onAPhone {
            addRoutine("Water the fern")
            leaveApp()
            wait(1.days)
            returnToApp()
            sees("Sunday,\nDecember 27")
            sees("Nothing for today")
            doesNotSee("Water the fern")
        }

    @Test
    fun `the day follows the time zone of the home`() =
        onAPhone {
            wait(15.hours)
            closeApp()
            openApp()
            sees("Saturday,\nDecember 26")
        }

    @Test
    fun `the app speaks Portuguese on a Portuguese phone`() =
        onAPhone(portuguese) {
            sees("Hoje")
            sees("Sábado,\n26 de dezembro")
            sees("Nada para hoje")
            tap("Adicionar")
            type("Regar a samambaia")
            tap("Plantas")
            tap("Salvar rotina")
            sees("Falta 1 coisa")
            sees("Uma vez")
            tapControl("Concluir: Regar a samambaia")
            sees("Feito por você, 08:12")
            sees("Tudo feito por hoje")
            tapControl("Desfazer: Regar a samambaia")
            sees("Falta 1 coisa")
        }
}

private fun SimulatedPhone.addRoutine(
    name: String,
    type: String = "Home",
) {
    tap("Add")
    type(name)
    tap(type)
    tap("Save routine")
    sees(name)
}
