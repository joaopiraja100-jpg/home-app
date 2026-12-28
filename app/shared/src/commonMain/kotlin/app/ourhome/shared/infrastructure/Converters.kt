package app.ourhome.shared.infrastructure

import androidx.room.TypeConverter
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

class Converters {
    @TypeConverter fun dateToText(date: LocalDate): String = date.toString()

    @TypeConverter fun textToDate(text: String): LocalDate = LocalDate.parse(text)

    @TypeConverter fun instantToMillis(instant: Instant?): Long? = instant?.toEpochMilliseconds()

    @TypeConverter fun millisToInstant(millis: Long?): Instant? = millis?.let(Instant::fromEpochMilliseconds)
}
