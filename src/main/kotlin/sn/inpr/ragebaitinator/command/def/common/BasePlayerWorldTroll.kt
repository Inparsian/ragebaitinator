package sn.inpr.ragebaitinator.command.def.common

import org.bukkit.GameMode
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.command.CommandSender
import org.bukkit.event.player.PlayerMoveEvent
import org.bukkit.event.player.PlayerRespawnEvent
import org.bukkit.event.player.PlayerTeleportEvent
import sn.inpr.ragebaitinator.Main
import sn.inpr.ragebaitinator.command.CommandManager
import sn.inpr.ragebaitinator.command.def.Args
import sn.inpr.ragebaitinator.command.def.BaseToggleTroll
import sn.inpr.ragebaitinator.command.def.RemoveReason
import sn.inpr.ragebaitinator.database.PocketDimensions
import sn.inpr.ragebaitinator.listeners.PlayerMoveSubscriber
import sn.inpr.ragebaitinator.listeners.PlayerRespawnSubscriber
import sn.inpr.ragebaitinator.type.Placeholders
import sn.inpr.ragebaitinator.type.RbPlayer
import sn.inpr.ragebaitinator.utility.Tasks
import sn.inpr.ragebaitinator.world.PocketDimensionGenerator
import sn.inpr.ragebaitinator.world.PocketDimensionManager

/**
 * A toggle troll that puts its targets in a world of their own, made by [generator], and sends them back to where they
 * were when it's turned off.
 * @param escapable Whether the player can be teleported out of the world by any means
 * @param gameMode The game mode to set the player to when they enter the world, or null to leave it unchanged
 */
abstract class BasePlayerWorldTroll(
    val escapable: Boolean = false,
    // most of our pocket dimension stuff's gonna put the player in adventure mode anyway
    val gameMode: GameMode? = GameMode.ADVENTURE
) : BaseToggleTroll(), PlayerMoveSubscriber, PlayerRespawnSubscriber {
    private companion object {
        const val OLD_LOCATION = "oldLocation"
        const val OLD_GAME_MODE = "oldGameMode"
        const val WORLD = "world"
    }

    protected abstract fun generator(): PocketDimensionGenerator

    protected abstract fun enter(sender: CommandSender, target: RbPlayer, args: Args): Placeholders

    final override fun init(sender: CommandSender, target: RbPlayer, args: Args): Placeholders {
        for (other in CommandManager.toggleTrolls.filterIsInstance<BasePlayerWorldTroll>())
            if (other !== this)
                other.removePlayer(target, RemoveReason.INCOMPATIBLE)

        setField(target, OLD_LOCATION, target.location)
        val world = PocketDimensionManager.make(generator(), if(configBooleanOr("global", false)) null else target)
        return if (world == null)
            errPlaceholdersOr("worldCreationFailed", "%prefix% &cFailed to create world for %player%", target)
        else {
            if (gameMode != null) {
                setField(target, OLD_GAME_MODE, target.gameMode)
                PocketDimensions.saveGamemode(target.uuid, target.gameMode.name)
                target.gameMode = gameMode
            }
            target.teleport(world.spawnLocation.add(0.5, 0.0, 0.5))
            setField(target, WORLD, world)
            enter(sender, target, args)
        }
    }

    final override fun onRemovePlayer(player: RbPlayer, reason: RemoveReason) {
        getField<Location>(player, OLD_LOCATION)?.let { player.teleport(it) }
        if (Main.plugin.isEnabled) {
            getField<GameMode>(player, OLD_GAME_MODE)?.let { Tasks.runTaskLater({ player.gameMode = it }, 1) }
            PocketDimensions.removeGamemode(player.uuid)
        }
        PocketDimensionManager.release(player)
    }

    override fun onPlayerMove(event: PlayerMoveEvent) {
        if (!escapable) {
            val player = event.player
            val world = getField<World>(player, WORLD)
            if (world != null && hasPlayer(event.player))
                when (event) {
                    is PlayerTeleportEvent -> if (event.to?.world !== world)
                        event.isCancelled = true
                    else -> if (player.world !== world) {
                        event.isCancelled = true
                        player.teleport(world.spawnLocation.add(0.5, 0.0, 0.5))
                    }
                }
        }
    }

    override fun onPlayerRespawn(event: PlayerRespawnEvent) {
        val player = event.player
        val world = getField<World>(player, WORLD)
        if (world != null && hasPlayer(player)) {
            event.respawnLocation = world.spawnLocation.add(0.5, 0.0, 0.5)
        }
    }
}
