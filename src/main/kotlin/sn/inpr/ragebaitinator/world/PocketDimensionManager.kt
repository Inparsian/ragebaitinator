package sn.inpr.ragebaitinator.world

import org.bukkit.*
import org.bukkit.entity.Player
import org.bukkit.event.player.PlayerTeleportEvent
import sn.inpr.ragebaitinator.Log.info
import sn.inpr.ragebaitinator.database.PocketDimensions
import sn.inpr.ragebaitinator.type.RbPlayer

object PocketDimensionManager {
    val worlds = mutableMapOf<RbPlayer, World>()
    val oldLocations = mutableMapOf<Player, Location>()

    init {
        // Unload dangling worlds that maybe won't be used anymore. Maybe.
        val dangling = PocketDimensions.getAllWorlds()
        for ((val uuid, val name) in dangling) {
            val world = Bukkit.getWorld(name)
            if (world != null) {
                Bukkit.unloadWorld(world, false)
                world.worldFolder.deleteRecursively()
                info("Unloaded dangling world $name for player $uuid")
            }
        }
        PocketDimensions.clear()

        // In case they somehow aren't caught by SQLite
        for (world in Bukkit.getWorlds()) {
            if (world.name.startsWith("ragebaitinator_")) {
                Bukkit.unloadWorld(world, false)
                world.worldFolder.deleteRecursively()
                info("Unloaded dangling world ${world.name}. This was not caught by SQLite, so this may be a bug!")
            }
        }
    }

    fun onTeleport(player: Player, event: PlayerTeleportEvent) {
        if (worlds.values.any { it == event.to?.world })
            oldLocations[player] = event.from
        else
            oldLocations.remove(player)
    }

    @Suppress("UNCHECKED_CAST")
    fun make(player: RbPlayer, generator: PocketDimension): World? {
        val name = "ragebaitinator_${generator.name.lowercase()}_${player.uuid}"
        if (worlds[player]?.name?.let { it != name } == true)
            release(player)

        return if (worlds.containsKey(player)) {
            val world = worlds[player]!!
            player.teleport(world.spawnLocation.add(0.5, 0.0, 0.5))
            world
        } else {
            val world = WorldCreator.name(name)
                .generator(generator)
                .createWorld()

            if (world == null) {
                info("Failed to create world for ${player.name} (${player.uuid})")
            } else {
                world.apply {
                    // lol what
                    val spawnMobs = Registry.GAME_RULE.get(NamespacedKey.minecraft("spawn_mobs")) as GameRule<Boolean>
                    setGameRule(spawnMobs, false)
                    val advanceTime = Registry.GAME_RULE.get(NamespacedKey.minecraft("advance_time")) as GameRule<Boolean>
                    setGameRule(advanceTime, false)
                }

                worlds[player] = world
                PocketDimensions.addWorld(player.uuid, name)
                player.teleport(world.spawnLocation.add(0.5, 0.0, 0.5))
            }
            world
        }
    }

    fun release(player: RbPlayer) {
        val world = worlds.remove(player)
        if (world != null) {
            // if our other methods of getting everyone out before unloading the world fail,
            // this is our hail mary to get everyone out before we unload the world so it can be
            for (player in world.players) {
                val location = oldLocations.remove(player) ?: Bukkit.getWorlds().first().spawnLocation.add(0.5, 0.0, 0.5)
                player.teleport(location)
            }

            val folder = world.worldFolder
            Bukkit.unloadWorld(world, false)
            folder.deleteRecursively()
            PocketDimensions.removeWorld(player.uuid)
        }
    }

    fun releaseAll() {
        for (player in worlds.keys.toList()) {
            release(player)
        }
    }
}