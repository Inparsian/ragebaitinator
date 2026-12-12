package sn.inpr.ragebaitinator.database

import org.bukkit.Bukkit
import sn.inpr.ragebaitinator.database.SQLite.execute
import sn.inpr.ragebaitinator.database.SQLite.perform
import sn.inpr.ragebaitinator.utility.Tasks
import java.util.*

/**
 * Not responsible for world management by itself, only for keeping track of pocket dimensions
 * so we can detect dangling worlds
 */
object PocketDimensions {
    fun initialize() {
        // assert tables exist
        perform("CREATE TABLE IF NOT EXISTS dimensions (" +
                "name VARCHAR(255) PRIMARY KEY" +
                ");")

        // our game mode cache. this is used in case unsupported plugin reloads (e.g. from plugman) happen,
        // and we need to restore the player's game mode after they leave a pocket dimension
        perform("CREATE TABLE IF NOT EXISTS old_gamemodes (" +
                "uuid VARCHAR(36) PRIMARY KEY," +
                "gamemode VARCHAR(255)" +
                ");")
        restoreGamemodes()
    }

    fun storeDimension(name: String) {
        SQLite.prepare("INSERT OR REPLACE INTO dimensions (name) VALUES (?);") { statement ->
            statement.setString(1, name)
            statement.execute()
        }
    }

    fun deleteDimension(name: String) {
        SQLite.prepare("DELETE FROM dimensions WHERE name = ?;") { statement ->
            statement.setString(1, name)
            statement.execute()
        }
    }

    fun queryAllDimensions(): List<String> {
        val resultSet = execute("SELECT * FROM dimensions;") ?: return emptyList()
        val worlds = mutableListOf<String>()
        while (resultSet.next()) {
            worlds.add(resultSet.getString("name"))
        }
        return worlds
    }

    fun clearDimensions() {
        SQLite.prepare("DELETE FROM dimensions;") { it.execute() }
    }

    fun saveGamemode(uuid: String, gamemode: String) {
        SQLite.prepare("INSERT OR REPLACE INTO old_gamemodes (uuid, gamemode) VALUES (?, ?);") { statement ->
            statement.setString(1, uuid)
            statement.setString(2, gamemode)
            statement.execute()
        }
    }

    fun saveGamemode(uuid: UUID, gamemode: String) {
        saveGamemode(uuid.toString(), gamemode)
    }

    fun restoreGamemodes() {
        Tasks.runTaskLater({
            val resultSet = execute("SELECT * FROM old_gamemodes;") ?: return@runTaskLater
            while (resultSet.next()) {
                val uuid = resultSet.getString("uuid")
                val player = Bukkit.getPlayer(UUID.fromString(uuid))
                if (player != null) {
                    player.gameMode = org.bukkit.GameMode.valueOf(resultSet.getString("gamemode"))
                    removeGamemode(uuid)
                }
            }
        }, 1)
    }

    fun restoreGamemode(uuid: String) {
        Tasks.runTaskLater({
            val resultSet = execute("SELECT * FROM old_gamemodes WHERE uuid = ?;") ?: return@runTaskLater
            if (resultSet.next()) {
                val player = Bukkit.getPlayer(UUID.fromString(uuid))
                if (player != null) {
                    player.gameMode = org.bukkit.GameMode.valueOf(resultSet.getString("gamemode"))
                    removeGamemode(uuid)
                }
            }
        }, 1)
    }

    fun restoreGamemode(uuid: UUID) {
        restoreGamemode(uuid.toString())
    }

    fun removeGamemode(uuid: String) {
        SQLite.prepare("DELETE FROM old_gamemodes WHERE uuid = ?;") { statement ->
            statement.setString(1, uuid)
            statement.execute()
        }
    }

    fun removeGamemode(uuid: UUID) {
        removeGamemode(uuid.toString())
    }
}