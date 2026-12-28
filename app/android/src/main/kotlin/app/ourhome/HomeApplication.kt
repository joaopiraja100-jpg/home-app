package app.ourhome

import android.app.Application
import android.util.Log
import androidx.room.Room
import app.ourhome.database.HomeDatabase
import app.ourhome.database.open
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.TimeZoneContext
import kotlin.time.Clock

open class HomeApplication : Application() {
    /** Shared by the screens and by [SendChanges], so that only one of them sends at a time. */
    val dependencies by lazy {
        AppDependencies(
            database = Room.databaseBuilder<HomeDatabase>(this, "home.db").open(Dispatchers.IO),
            surroundings =
                Surroundings(
                    clock = Clock.System,
                    timeZone = TimeZoneContext.System.currentTimeZone(),
                    connectionReturned = connectionReturned(),
                    sendLater = { SendChanges.schedule(this) },
                    log = { Log.i("sync", it.toString()) },
                ),
            session = session(),
        )
    }

    /** Nobody can sign in yet. The tests on the emulator can. */
    protected open fun session(): Session? = null
}
