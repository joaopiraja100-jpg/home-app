package app.ourhome

import android.app.Application
import androidx.room.Room
import app.ourhome.data.HomeDatabase
import app.ourhome.data.open
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.TimeZoneContext
import kotlin.time.Clock

class HomeApplication : Application() {
    val dependencies by lazy {
        AppDependencies(
            database = Room.databaseBuilder<HomeDatabase>(this, "home.db").open(Dispatchers.IO),
            clock = Clock.System,
            timeZone = TimeZoneContext.System.currentTimeZone(),
        )
    }
}
