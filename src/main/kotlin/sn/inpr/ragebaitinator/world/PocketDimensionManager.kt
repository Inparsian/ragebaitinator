package sn.inpr.ragebaitinator.world

import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.WorldCreator
import org.bukkit.entity.Player
import org.bukkit.event.player.PlayerTeleportEvent
import sn.inpr.ragebaitinator.Log.info
import sn.inpr.ragebaitinator.Log.warn
import sn.inpr.ragebaitinator.database.PocketDimensions
import sn.inpr.ragebaitinator.type.RbPlayer
import sn.inpr.ragebaitinator.utility.LocationUtil.trySetGameRule

object PocketDimensionManager {
    data class PocketDimension(
        val world: World,
        /** If this is null, the world's specific generator is not per-player, and the world is shared between all players. */
        val player: RbPlayer?
    ) {
        fun isGlobalFor(generator: PocketDimensionGenerator): Boolean {
            return world.generator?.javaClass?.isInstance(generator::class.java) == true && player == null
        }

        /** Two PocketDimensions are equal if they are the same world. */
        override fun equals(other: Any?): Boolean {
            if (other is PocketDimension && world == other.world) return true
            if (other is World && world == other) return true
            return false
        }

        override fun hashCode(): Int {
            return world.hashCode()
        }
    }

    val dimensions: Set<PocketDimension> field = mutableSetOf()
    val oldLocations = mutableMapOf<Player, Location>()

    init {
        // Unload dangling worlds that maybe won't be used anymore. Maybe.
        val dangling = PocketDimensions.queryAllDimensions()
        for (name in dangling) {
            val world = Bukkit.getWorld(name)
            if (world != null) {
                Bukkit.unloadWorld(world, false)
                world.worldFolder.deleteRecursively()
                info("Unloaded dangling world $name")
            }
        }
        PocketDimensions.clearDimensions()

        // In case they somehow aren't caught by SQLite
        for (world in Bukkit.getWorlds()) {
            if (world.name.startsWith("ragebaitinator_")) {
                Bukkit.unloadWorld(world, false)
                world.worldFolder.deleteRecursively()
                warn("Unloaded dangling world ${world.name}. This was not caught by SQLite, so this may be a bug!")
            }
        }
    }

    fun onTeleport(player: Player, event: PlayerTeleportEvent) {
        if (dimensions.any { it == event.to?.world })
            oldLocations[player] = event.from
        else
            oldLocations.remove(player)
    }

    @Suppress("UNCHECKED_CAST")
    fun make(generator: PocketDimensionGenerator, player: RbPlayer?): World? {
        val name = "ragebaitinator_${generator.name.lowercase()}_${player?.uuid ?: "global"}"

        // If the generator is configured to be global (which we can check by seeing if it's associated
        // dimension has a non-null player), we shouldn't do anything to it at all
        if (player == null && dimensions.any { [w, p] -> w.name == name && p == null }) {
            val world = dimensions.find { it.world.name == name }!!.world
            return world
        }

        // Otherwise it's fine to re-create the world
        if (dimensions.any { it.world.name == name }) {
            val dimension = dimensions.find { it.world.name == name }!!
            release(dimension)
        }

        return if (dimensions.any { it.player == player || it.isGlobalFor(generator) }) {
            dimensions.find { it.player == player || it.isGlobalFor(generator) }!!.world
        } else {
            val world = WorldCreator.name(name)
                .generator(generator)
                .createWorld()

            if (world == null) {
                warn("Failed to create world $name${if (player != null) " (for player ${player.name})" else ""}")
            } else {
                world.apply {
                    trySetGameRule("spawn_mobs", false)
                    trySetGameRule("advance_time", false)
                    trySetGameRule("advance_weather", false)
                }

                dimensions.add(PocketDimension(world, player))
                PocketDimensions.storeDimension(name)
            }
            world
        }
    }

    fun release(dimension: PocketDimension) {
        (val world) = dimensions.find { it == dimension } ?: return

        // if our other methods of getting everyone out before unloading the world fail,
        // this is our hail mary to get everyone out before we unload the world so it can be
        for (player in world.players) {
            val location = oldLocations.remove(player) ?: Bukkit.getWorlds().first().spawnLocation.add(0.5, 0.0, 0.5)
            player.teleport(location)
        }

        val folder = world.worldFolder
        Bukkit.unloadWorld(world, false)
        folder.deleteRecursively()
        dimensions.remove(dimension)
        PocketDimensions.deleteDimension(world.name)
    }

    fun release(player: RbPlayer) {
        val dimension = dimensions.find { it.player == player } ?: return
        release(dimension)
    }

    fun releaseAll() {
        for (dimension in dimensions) {
            release(dimension)
        }
    }
}