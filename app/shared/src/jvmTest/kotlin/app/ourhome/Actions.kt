package app.ourhome

import app.ourhome.desktop.SimulatedPhone

/** What a person does to add a routine, for the tests that are about something else. */
fun SimulatedPhone.addRoutine(
    name: String,
    type: String = "Home",
) {
    tap("Add")
    type(name)
    tap(type)
    tap("Save routine")
    sees(name)
}
