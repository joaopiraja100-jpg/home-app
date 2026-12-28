package app.ourhome.desktop

import androidx.room.Room
import app.ourhome.data.HomeDatabase
import app.ourhome.data.open
import kotlinx.coroutines.Dispatchers
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.pathString

internal fun openDatabase(folder: Path): HomeDatabase =
    Room.databaseBuilder<HomeDatabase>(folder.createDirectories().resolve("home.db").pathString).open(Dispatchers.IO)
