package sn.inpr.ragebaitinator.database

import sn.inpr.ragebaitinator.database.SQLite.execute
import sn.inpr.ragebaitinator.database.SQLite.perform
import java.util.*

/**
 * Not responsible for world management by itself, only for keeping track of pocket dimensions
 * so we can detect dangling worlds
 */
object Worlds {
    data class WorldEntry(val uuid: String, val name: String)

    fun initialize() {
        // assert table exists
        perform("CREATE TABLE IF NOT EXISTS worlds (" +
                "uuid VARCHAR(36) PRIMARY KEY," +
                "name VARCHAR(255) NOT NULL" +
                ");")
    }

    fun addWorld(uuid: String, name: String) {
        SQLite.prepare("INSERT OR REPLACE INTO worlds (uuid, name) VALUES (?, ?);") { statement ->
            statement.setString(1, uuid)
            statement.setString(2, name)
            statement.execute()
        }
    }

    fun addWorld(uuid: UUID, name: String) = addWorld(uuid.toString(), name)

    fun removeWorld(uuid: String) {
        SQLite.prepare("DELETE FROM worlds WHERE uuid = ?;") { statement ->
            statement.setString(1, uuid)
            statement.execute()
        }
    }

    fun removeWorld(uuid: UUID) = removeWorld(uuid.toString())

    fun getAllWorlds(): List<WorldEntry> {
        val resultSet = execute("SELECT * FROM worlds;") ?: return emptyList()
        val worlds = mutableListOf<WorldEntry>()
        while (resultSet.next()) {
            worlds.add(WorldEntry(
                uuid = resultSet.getString("uuid"),
                name = resultSet.getString("name")
            ))
        }
        return worlds
    }

    fun clear() {
        SQLite.prepare("DELETE FROM worlds;") { it.execute() }
    }
}