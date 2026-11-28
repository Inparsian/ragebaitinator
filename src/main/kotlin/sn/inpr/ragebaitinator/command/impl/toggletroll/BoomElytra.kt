package sn.inpr.ragebaitinator.command.impl.toggletroll

import org.bukkit.Material
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.event.entity.EntityToggleGlideEvent
import sn.inpr.ragebaitinator.command.def.Args
import sn.inpr.ragebaitinator.command.def.CommandInfo
import sn.inpr.ragebaitinator.command.def.common.BaseBoomTroll
import sn.inpr.ragebaitinator.listeners.EntityToggleGlideSubscriber
import sn.inpr.ragebaitinator.type.Placeholders
import sn.inpr.ragebaitinator.type.RbPlayer

@CommandInfo(
    name = "boomelytra",
    category = CommandInfo.Category.EXPLOSIVES,
    icon = Material.ELYTRA,
    description = "Makes a player explode next (or every) time they try to use their elytra.",
    attributes = [ CommandInfo.Attribute.LOGOUT ]
)
class BoomElytra : BaseBoomTroll(), EntityToggleGlideSubscriber {
    private val persistent = param<Boolean>("Persistent", "Should this continue to be active after the player tries to use their elytra?", default = false)
    private val destructive = param<Boolean>("Destructive", "Should explosions be destructive?", default = false)

    override val syntax = withTarget(persistent, destructive)

    override fun init(sender: CommandSender, target: RbPlayer, args: Args): Placeholders {
        addFlagsIf(target, args[persistent] to "persistent", args[destructive] to "destructive")
        return placeholdersOr("init", "%prefix% %c1%%player% %c2%will now explode %next% time they start gliding", target)
            .nextPlaceholders(args[persistent])
    }

    override fun deinit(sender: CommandSender, target: RbPlayer): Placeholders
        = placeholdersOr("deinit", "%prefix% %c1%%player% %c2%will no longer explode next time they start gliding", target)

    override fun onEntityToggleGlide(event: EntityToggleGlideEvent) {
        val player = event.entity as? Player ?: return
        kaboom(event, player, player.location)
    }
}