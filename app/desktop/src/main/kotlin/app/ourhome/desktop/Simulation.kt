package app.ourhome.desktop

import java.nio.file.Path
import java.util.Locale
import kotlin.io.path.deleteRecursively
import kotlin.time.Duration.Companion.minutes

/** Runs every scenario in both languages and saves the screens in the folder given as the only argument. */
@OptIn(kotlin.io.path.ExperimentalPathApi::class)
fun main(arguments: Array<String>) {
    val output = Path.of(arguments.single())
    output.deleteRecursively()
    listOf(inEnglish, inPortuguese).forEach { words ->
        val folder = output.resolve("complete-task-offline").resolve(words.language.toLanguageTag())
        onAPhone(words.language, folder) { completeTaskOffline(words) }
        println("complete-task-offline, ${words.language.toLanguageTag()}: ok, screens in $folder")
    }
}

private fun SimulatedPhone.completeTaskOffline(words: Words) {
    sees(words.nothingToday)
    screenshot("empty-day")

    tap(words.add)
    tap(words.save)
    sees(words.nameMissing)
    screenshot("name-missing")
    type(words.fern)
    tap(words.plants)
    screenshot("new-routine")
    tap(words.save)
    sees(words.fern)

    wait(1.minutes)
    tap(words.add)
    type(words.recycling)
    tap(words.save)
    sees(words.recycling)
    screenshot("two-tasks")

    wait(2.minutes)
    tapControl(words.complete + words.fern)
    sees(words.doneAt0815)
    screenshot("one-done")

    closeApp()
    openApp()
    sees(words.doneAt0815)
    sees(words.recycling)
    screenshot("after-reopening")

    tapControl(words.complete + words.recycling)
    sees(words.allDone)
    screenshot("all-done")

    tapControl(words.undo + words.fern)
    doesNotSee(words.allDone)
    screenshot("undone")
}

private class Words(
    val language: Locale,
    val nothingToday: String,
    val add: String,
    val save: String,
    val nameMissing: String,
    val fern: String,
    val plants: String,
    val recycling: String,
    val complete: String,
    val undo: String,
    val doneAt0815: String,
    val allDone: String,
)

private val inEnglish =
    Words(
        language = english,
        nothingToday = "Nothing for today",
        add = "Add",
        save = "Save routine",
        nameMissing = "Give the routine a name.",
        fern = "Water the fern",
        plants = "Plants",
        recycling = "Take out the recycling",
        complete = "Complete: ",
        undo = "Undo: ",
        doneAt0815 = "Done by you, 08:15",
        allDone = "All done for today",
    )

private val inPortuguese =
    Words(
        language = portuguese,
        nothingToday = "Nada para hoje",
        add = "Adicionar",
        save = "Salvar rotina",
        nameMissing = "Dê um nome para a rotina.",
        fern = "Regar a samambaia",
        plants = "Plantas",
        recycling = "Levar o reciclável",
        complete = "Concluir: ",
        undo = "Desfazer: ",
        doneAt0815 = "Feito por você, 08:15",
        allDone = "Tudo feito por hoje",
    )
