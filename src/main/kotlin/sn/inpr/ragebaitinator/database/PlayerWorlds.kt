package sn.inpr.ragebaitinator.database

import sn.inpr.ragebaitinator.database.SQLite.execute
import sn.inpr.ragebaitinator.database.SQLite.perform
import java.util.*

/**
 * Not responsible for world management by itself, only for keeping track of player worlds
 * so we can detect dangling worlds
 */
object PlayerWorlds {
    data class PlayerWorldEntry(val uuid: String, val name: String)

    fun initialize() {
        // assert table exists
        perform("CREATE TABLE IF NOT EXISTS worlds (" +
                "uuid VARCHAR(36) PRIMARY KEY," +
                "name VARCHAR(255) NOT NULL" +
                ");")
    }

    fun addPlayerWorld(uuid: String, name: String) {
        SQLite.prepare("INSERT OR REPLACE INTO worlds (uuid, name) VALUES (?, ?);") { statement ->
            statement.setString(1, uuid)
            statement.setString(2, name)
            statement.execute()
        }
    }

    fun addPlayerWorld(uuid: UUID, name: String) = addPlayerWorld(uuid.toString(), name)

    fun removePlayerWorld(uuid: String) {
        SQLite.prepare("DELETE FROM worlds WHERE uuid = ?;") { statement ->
            statement.setString(1, uuid)
            statement.execute()
        }
    }

    fun removePlayerWorld(uuid: UUID) = removePlayerWorld(uuid.toString())

    fun getAllPlayerWorlds(): List<PlayerWorldEntry> {
        val resultSet = execute("SELECT * FROM worlds;") ?: return emptyList()
        val worlds = mutableListOf<PlayerWorldEntry>()
        while (resultSet.next()) {
            worlds.add(PlayerWorldEntry(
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