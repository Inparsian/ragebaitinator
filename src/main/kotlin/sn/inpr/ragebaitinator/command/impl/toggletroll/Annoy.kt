package sn.inpr.ragebaitinator.command.impl.toggletroll

import org.bukkit.Material
import org.bukkit.command.CommandSender
import sn.inpr.ragebaitinator.command.def.Args
import sn.inpr.ragebaitinator.command.def.BaseToggleTroll
import sn.inpr.ragebaitinator.command.def.CommandInfo
import sn.inpr.ragebaitinator.type.Placeholders
import sn.inpr.ragebaitinator.type.RbPlayer

@CommandInfo(
    name = "annoy",
    category = CommandInfo.Category.ILLUSIONS,
    icon = Material.VILLAGER_SPAWN_EGG,
    description = "Hrmm. Annoys a player with villager sounds.",
    attributes = [ CommandInfo.Attribute.LOGOUT ]
)
class Annoy : BaseToggleTroll() {
    companion object {
        const val SOUND = "entity.villager.ambient"
    }

    override fun init(sender: CommandSender, target: RbPlayer, args: Args): Placeholders {
        setTaskRandomTimer(target, {
            target.playSound(target.location, SOUND, 1f, 1f)
        }, 0, 100, 200)
        return placeholdersOr("init", "%prefix% %c1%%player% %c2%is now hearing voices in their head", target)
    }

    override fun deinit(sender: CommandSender, target: RbPlayer): Placeholders
        = placeholdersOr("deinit", "%prefix% %c2%The voices of the villagers have left %c1%%player% %c2%alone... for now", target)
}