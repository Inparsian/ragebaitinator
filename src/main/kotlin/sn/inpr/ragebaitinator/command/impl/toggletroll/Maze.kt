package sn.inpr.ragebaitinator.command.impl.toggletroll

import org.bukkit.Material
import org.bukkit.command.CommandSender
import sn.inpr.ragebaitinator.command.def.Args
import sn.inpr.ragebaitinator.command.def.CommandInfo
import sn.inpr.ragebaitinator.command.def.common.BasePlayerWorldTroll
import sn.inpr.ragebaitinator.type.Placeholders
import sn.inpr.ragebaitinator.type.RbPlayer
import sn.inpr.ragebaitinator.world.generator.MazeGenerator

@CommandInfo(
    name = "maze",
    category = CommandInfo.Category.WORLD,
    icon = Material.CLAY,
    description = "Puts a player in an endless maze.",
    removeOn = [ CommandInfo.RemoveOn.LOGOUT ]
)
class Maze : BasePlayerWorldTroll() {
    override fun generator() = MazeGenerator(
        configIntOr("pathWidth", 3),
        configIntOr("wallHeight", 4),
        configIntOr("wallThickness", 1)
    )

    override fun enter(sender: CommandSender, target: RbPlayer, args: Args): Placeholders =
        placeholdersOr("init", "%prefix% %c1%%player% %c2%is now in a maze", target)

    override fun deinit(sender: CommandSender, target: RbPlayer): Placeholders =
        placeholdersOr("deinit", "%prefix% %c1%%player% %c2%is no longer in a maze", target)
}
