package sn.inpr.ragebaitinator.command.def.common

import org.bukkit.GameMode
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.command.CommandSender
import org.bukkit.event.player.PlayerMoveEvent
import org.bukkit.event.player.PlayerTeleportEvent
import sn.inpr.ragebaitinator.command.CommandManager
import sn.inpr.ragebaitinator.command.def.Args
import sn.inpr.ragebaitinator.command.def.BaseToggleTroll
import sn.inpr.ragebaitinator.command.def.RemoveReason
import sn.inpr.ragebaitinator.listeners.PlayerMoveSubscriber
import sn.inpr.ragebaitinator.type.Placeholders
import sn.inpr.ragebaitinator.type.RbPlayer
import sn.inpr.ragebaitinator.utility.Tasks
import sn.inpr.ragebaitinator.world.PocketDimension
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
) : BaseToggleTroll(), PlayerMoveSubscriber {
    private companion object {
        const val OLD_LOCATION = "oldLocation"
        const val OLD_GAME_MODE = "oldGameMode"
        const val WORLD = "world"
    }

    protected abstract fun generator(): PocketDimension

    protected abstract fun enter(sender: CommandSender, target: RbPlayer, args: Args): Placeholders

    final override fun init(sender: CommandSender, target: RbPlayer, args: Args): Placeholders {
        for (other in CommandManager.toggleTrolls.filterIsInstance<BasePlayerWorldTroll>())
            if (other !== this)
                other.removePlayer(target, RemoveReason.INCOMPATIBLE)

        setField(target, OLD_LOCATION, target.location)
        val world = PocketDimensionManager.make(target, generator())
        return if (world == null)
            errPlaceholdersOr("worldCreationFailed", "%prefix% &cFailed to create world for %player%", target)
        else {
            setField(target, WORLD, world)
            if (gameMode != null) {
                setField(target, OLD_GAME_MODE, target.gameMode)
                target.gameMode = gameMode
            }
            enter(sender, target, args)
        }
    }

    final override fun onRemovePlayer(player: RbPlayer, reason: RemoveReason) {
        PocketDimensionManager.release(player)
        getField<Location>(player, OLD_LOCATION)?.let { player.teleport(it) }
        getField<GameMode>(player, OLD_GAME_MODE)?.let { Tasks.runTaskLater({ player.gameMode = it }, 1) }
    }

    override fun onPlayerMove(event: PlayerMoveEvent) {
        if (!escapable) {
            val player = event.player
            val world = getField<World>(player, WORLD)
            if (world != null && PocketDimensionManager.worlds.containsValue(world))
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
}
