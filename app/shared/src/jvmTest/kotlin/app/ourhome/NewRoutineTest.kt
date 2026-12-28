package app.ourhome

import app.ourhome.desktop.onAPhone
import kotlin.test.Test

class NewRoutineTest {
    @Test
    fun `a routine needs a name`() =
        onAPhone {
            tap("Add")
            tap("Save routine")
            sees("Give the routine a name.")
            type("   ")
            tap("Save routine")
            sees("Give the routine a name.")
            type("Water the fern")
            doesNotSee("Give the routine a name.")
            tap("Save routine")
            sees("1 thing left")
        }

    @Test
    fun `going back adds nothing`() =
        onAPhone {
            tap("Add")
            type("Water the fern")
            tapControl("Back")
            sees("Nothing for today")
        }

    @Test
    fun `spaces around the name are left out`() =
        onAPhone {
            tap("Add")
            type("  Water the fern  ")
            tap("Save routine")
            sees("Water the fern")
        }
}
