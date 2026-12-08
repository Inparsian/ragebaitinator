package sn.inpr.ragebaitinator.command.impl.toggletroll

import org.bukkit.GameMode
import org.bukkit.Material
import org.bukkit.command.CommandSender
import sn.inpr.ragebaitinator.command.def.Args
import sn.inpr.ragebaitinator.command.def.CommandInfo
import sn.inpr.ragebaitinator.command.def.RemoveReason
import sn.inpr.ragebaitinator.command.def.common.BasePlayerWorldTroll
import sn.inpr.ragebaitinator.type.Placeholders
import sn.inpr.ragebaitinator.type.RbPlayer
import sn.inpr.ragebaitinator.world.PlayerWorldManager
import sn.inpr.ragebaitinator.world.generator.BackroomsGenerator

@CommandInfo(
    name = "backrooms",
    category = CommandInfo.Category.WORLD,
    icon = Material.YELLOW_TERRACOTTA,
    description = "Noclips a player into Level 0 of the backrooms.",
    removeOn = [ CommandInfo.RemoveOn.LOGOUT ]
)
class Backrooms : BasePlayerWorldTroll() {
    private companion object {
        const val HUM = "minecraft:block.beacon.ambient"
        const val HUM_PERIOD = 80L
    }

    override fun generator() = BackroomsGenerator()

    override fun enter(sender: CommandSender, target: RbPlayer, args: Args): Placeholders {
        setField(target, "oldGameMode", target.gameMode)
        target.gameMode = GameMode.ADVENTURE

        setTaskTimer(target, "hum", {
            val location = target.location
            val world = PlayerWorldManager.worlds[target]
            if (world != null && location.world == world)
                target.playSound(location, HUM, 0.25f, 0.5f)
        }, 0, HUM_PERIOD)

        return placeholdersOr("init", "%prefix% %c1%%player% %c2%noclipped into the backrooms", target)
    }

    override fun deinit(sender: CommandSender, target: RbPlayer): Placeholders =
        placeholdersOr("deinit", "%prefix% %c1%%player% %c2%has escaped the backrooms", target)

    override fun leave(player: RbPlayer, reason: RemoveReason) {
        getField<GameMode>(player, "oldGameMode")?.let { player.gameMode = it }
    }
}
