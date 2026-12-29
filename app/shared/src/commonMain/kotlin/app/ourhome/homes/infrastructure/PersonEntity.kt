package app.ourhome.homes.infrastructure

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Stays when the person leaves the home, because what they completed still has their name. */
@Entity(tableName = "person")
data class PersonEntity(
    @PrimaryKey val id: String,
    val name: String,
)
