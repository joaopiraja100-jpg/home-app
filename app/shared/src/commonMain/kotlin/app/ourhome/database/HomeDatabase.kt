package app.ourhome.database

import androidx.room.AutoMigration
import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import app.ourhome.homes.infrastructure.PersonDao
import app.ourhome.homes.infrastructure.PersonEntity
import app.ourhome.shared.infrastructure.Converters
import app.ourhome.sync.infrastructure.CursorEntity
import app.ourhome.sync.infrastructure.PendingChangeDao
import app.ourhome.sync.infrastructure.PendingChangeEntity
import app.ourhome.tasks.infrastructure.CompletionEntity
import app.ourhome.tasks.infrastructure.RoutineEntity
import app.ourhome.tasks.infrastructure.TaskDao
import kotlinx.coroutines.CoroutineDispatcher

@Database(
    entities = [
        RoutineEntity::class,
        CompletionEntity::class,
        PersonEntity::class,
        PendingChangeEntity::class,
        CursorEntity::class,
    ],
    version = 2,
    // Version 1 had no queue, so the first sync removes what was made in it. It only ran on development machines.
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@TypeConverters(Converters::class)
@ConstructedBy(HomeDatabaseConstructor::class)
abstract class HomeDatabase : RoomDatabase() {
    abstract fun tasks(): TaskDao

    abstract fun people(): PersonDao

    abstract fun pendingChanges(): PendingChangeDao
}

// Room generates the actual implementations.
@Suppress("KotlinNoActualForExpect")
expect object HomeDatabaseConstructor : RoomDatabaseConstructor<HomeDatabase> {
    override fun initialize(): HomeDatabase
}

fun RoomDatabase.Builder<HomeDatabase>.open(queryContext: CoroutineDispatcher): HomeDatabase =
    setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(queryContext).build()
