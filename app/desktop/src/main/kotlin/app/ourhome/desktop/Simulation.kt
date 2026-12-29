package app.ourhome.desktop

import java.nio.file.Path
import java.util.Locale
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteRecursively
import kotlin.time.Duration.Companion.minutes

/**
 * Runs every scenario in both languages. The first argument is the folder for the screens and the logs,
 * and the second is the program in api/cmd/simulation, already built.
 */
@OptIn(ExperimentalPathApi::class)
fun main(arguments: Array<String>) {
    val (output, server) = arguments.map(Path::of)
    output.deleteRecursively()
    listOf(inEnglish, inPortuguese).forEach { words ->
        val language = words.language.toLanguageTag()

        fun folderOf(scenario: String) = output.resolve(scenario).resolve(language).createDirectories()

        val folder = folderOf("complete-task-offline")
        onAPhone(words.language, folder) {
            completeTaskOffline(words)
            checkNothingPersonal(listOf(folder.resolve("$name.log")), typed)
        }
        println("complete-task-offline, $language: ok, screens in $folder")

        twoPhoneScenarios.forEach { (scenario, actions) ->
            val result = runWithApi(server, words.language, folderOf(scenario)) { actions(words) }
            println("$scenario, $language: ok, $result")
        }
    }
}

private val twoPhoneScenarios =
    listOf<Pair<String, SimulatedHome.(Words) -> Unit>>(
        "seen-by-the-other-phone" to { seenByTheOtherPhone(it) },
        "both-offline" to { bothOffline(it) },
    )

private fun SimulatedHome.seenByTheOtherPhone(words: Words) {
    marina.sees(words.nothingToday)
    caio.sees(words.nothingToday)
    marina.addRoutine(words, words.fern)
    nextSync()
    caio.sees(words.fern)
    screenshot("routine-on-both")

    wait(3.minutes)
    marina.tapControl(words.complete + words.fern)
    marina.sees(words.doneAt0815)
    nextSync()
    caio.sees(words.doneByMarina)
    screenshot("done-by-marina")

    caio.tapControl(words.undo + words.fern)
    caio.doesNotSee(words.allDone)
    nextSync()
    marina.doesNotSee(words.allDone)
    screenshot("undone-by-caio")
}

/** Marina's completion arrives first, but Caio's was made first, so it is the one that counts. */
private fun SimulatedHome.bothOffline(words: Words) {
    marina.addRoutine(words, words.fern)
    nextSync()
    caio.sees(words.fern)

    marina.loseConnection()
    caio.loseConnection()
    wait(1.minutes)
    caio.tapControl(words.complete + words.fern)
    caio.addRoutine(words, words.recycling)
    wait(2.minutes)
    marina.tapControl(words.complete + words.fern)
    marina.sees(words.doneAt0815)
    screenshot("both-offline")

    marina.closeApp()
    marina.recoverConnection()
    marina.openApp()
    nextSync()
    marina.sees(words.doneAt0815)
    screenshot("marina-is-back")

    caio.recoverConnection()
    nextSync()
    marina.sees(words.doneByCaio)
    marina.sees(words.recycling)
    caio.sees(words.recycling)
    caio.sees(words.doneByYouFirst)
    screenshot("both-are-back")
}

private fun SimulatedPhone.addRoutine(
    words: Words,
    name: String,
) {
    tap(words.add)
    type(name)
    tap(words.save)
    sees(name)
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
    val doneByMarina: String,
    val doneByCaio: String,
    val doneByYouFirst: String,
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
        doneByMarina = "Done by Marina, 08:15",
        doneByCaio = "Done by Caio, 08:13",
        doneByYouFirst = "Done by you, 08:13",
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
        doneByMarina = "Feito por Marina, 08:15",
        doneByCaio = "Feito por Caio, 08:13",
        doneByYouFirst = "Feito por você, 08:13",
        allDone = "Tudo feito por hoje",
    )
