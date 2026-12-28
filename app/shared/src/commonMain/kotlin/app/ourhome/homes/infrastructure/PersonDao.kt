package app.ourhome.homes.infrastructure

import androidx.room.Dao
import androidx.room.Upsert

@Dao
interface PersonDao {
    @Upsert
    suspend fun save(people: List<PersonEntity>)
}
