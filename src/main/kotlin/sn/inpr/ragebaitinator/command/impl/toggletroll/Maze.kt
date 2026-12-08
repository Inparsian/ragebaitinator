package sn.inpr.ragebaitinator.command.impl.toggletroll

import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.command.CommandSender
import sn.inpr.ragebaitinator.command.def.Args
import sn.inpr.ragebaitinator.command.def.BaseToggleTroll
import sn.inpr.ragebaitinator.command.def.CommandInfo
import sn.inpr.ragebaitinator.command.def.RemoveReason
import sn.inpr.ragebaitinator.type.Placeholders
import sn.inpr.ragebaitinator.type.RbPlayer
import sn.inpr.ragebaitinator.world.PlayerWorldManager
import sn.inpr.ragebaitinator.world.generator.MazeGenerator

@CommandInfo(
    name = "maze",
    category = CommandInfo.Category.WORLD,
    icon = Material.CLAY,
    description = "Puts a player in an endless maze.",
    removeOn = [ CommandInfo.RemoveOn.LOGOUT ]
)
class Maze : BaseToggleTroll() {
    override fun init(sender: CommandSender, target: RbPlayer, args: Args): Placeholders {
        setField(target, "oldLocation", target.location)
        PlayerWorldManager.make(target, MazeGenerator(5))
        return placeholdersOr("init", "%prefix% %c1%%player% %c2%is now in a maze", target)
    }

    override fun deinit(sender: CommandSender, target: RbPlayer): Placeholders =
        placeholdersOr("deinit", "%prefix% %c1%%player% %c2%is no longer in a maze", target)

    override fun onRemovePlayer(player: RbPlayer, reason: RemoveReason) {
        val oldLocation = getField(player, "oldLocation") as? Location
        oldLocation?.let { player.teleport(it) }
    }
}