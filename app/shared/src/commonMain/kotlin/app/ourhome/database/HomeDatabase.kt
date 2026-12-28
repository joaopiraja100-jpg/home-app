package app.ourhome.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import app.ourhome.tasks.data.CompletionEntity
import app.ourhome.tasks.data.RoutineEntity
import app.ourhome.tasks.data.TaskDao
import kotlinx.coroutines.CoroutineDispatcher

@Database(entities = [RoutineEntity::class, CompletionEntity::class], version = 1)
@TypeConverters(Converters::class)
@ConstructedBy(HomeDatabaseConstructor::class)
abstract class HomeDatabase : RoomDatabase() {
    abstract fun tasks(): TaskDao
}

// Room generates the actual implementations.
@Suppress("KotlinNoActualForExpect")
expect object HomeDatabaseConstructor : RoomDatabaseConstructor<HomeDatabase> {
    override fun initialize(): HomeDatabase
}

fun RoomDatabase.Builder<HomeDatabase>.open(queryContext: CoroutineDispatcher): HomeDatabase =
    setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(queryContext).build()
