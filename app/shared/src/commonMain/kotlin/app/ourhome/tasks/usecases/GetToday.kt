package app.ourhome.tasks.usecases

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** The day it is in the home, wherever the phone is. */
class GetToday(
    private val clock: Clock,
    private val timeZone: TimeZone,
) {
    operator fun invoke(): LocalDate = clock.todayIn(timeZone)
}
