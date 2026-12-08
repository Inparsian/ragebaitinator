package sn.inpr.ragebaitinator.command.def.common

import org.bukkit.Location
import org.bukkit.command.CommandSender
import sn.inpr.ragebaitinator.command.CommandManager
import sn.inpr.ragebaitinator.command.def.Args
import sn.inpr.ragebaitinator.command.def.BaseToggleTroll
import sn.inpr.ragebaitinator.command.def.RemoveReason
import sn.inpr.ragebaitinator.type.Placeholders
import sn.inpr.ragebaitinator.type.RbPlayer
import sn.inpr.ragebaitinator.world.PlayerWorldManager
import sn.inpr.ragebaitinator.world.WorldGenerator

/**
 * A toggle troll that puts its targets in a world of their own, made by [generator], and sends them back to where they
 * were when it's turned off.
 */
abstract class BasePlayerWorldTroll : BaseToggleTroll() {
    private companion object {
        const val OLD_LOCATION = "oldLocation"
    }

    protected abstract fun generator(): WorldGenerator

    protected abstract fun enter(sender: CommandSender, target: RbPlayer, args: Args): Placeholders

    protected open fun leave(player: RbPlayer, reason: RemoveReason) {}

    final override fun init(sender: CommandSender, target: RbPlayer, args: Args): Placeholders {
        for (other in CommandManager.toggleTrolls.filterIsInstance<BasePlayerWorldTroll>())
            if (other !== this)
                other.removePlayer(target, RemoveReason.INCOMPATIBLE)

        setField(target, OLD_LOCATION, target.location)
        PlayerWorldManager.make(target, generator())
        return enter(sender, target, args)
    }

    final override fun onRemovePlayer(player: RbPlayer, reason: RemoveReason) {
        leave(player, reason)
        getField<Location>(player, OLD_LOCATION)?.let { player.teleport(it) }
        PlayerWorldManager.release(player)
    }
}
