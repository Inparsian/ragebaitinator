package sn.inpr.ragebaitinator.command.impl.toggletroll

import org.bukkit.Material
import org.bukkit.attribute.Attribute
import org.bukkit.command.CommandSender
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.entity.EntityRegainHealthEvent
import org.bukkit.event.entity.PlayerDeathEvent
import sn.inpr.ragebaitinator.Main.Companion.language
import sn.inpr.ragebaitinator.Main.Companion.runTaskLater
import sn.inpr.ragebaitinator.command.def.*
import sn.inpr.ragebaitinator.listeners.EntityDamageSubscriber
import sn.inpr.ragebaitinator.listeners.EntityRegainHealthSubscriber
import sn.inpr.ragebaitinator.listeners.PlayerDeathSubscriber
import sn.inpr.ragebaitinator.type.Placeholders
import sn.inpr.ragebaitinator.type.RbPlayer
import sn.inpr.ragebaitinator.type.asRb

@CommandInfo(
    name = "soullink",
    category = CommandInfo.Category.SURVIVAL,
    icon = Material.HEART_OF_THE_SEA,
    description = "Links the souls of two players. If one dies, so does the other.",
    attributes = [
        CommandInfo.Attribute.LOGOUT
    ]
)
class SoulLink : BaseToggleTroll(), PlayerDeathSubscriber, EntityDamageSubscriber, EntityRegainHealthSubscriber {
    companion object {
        const val FIELD_NAME = "soulmate"
    }

    override val canUseMultiTarget: Boolean = false

    private val other = required<Targets>("Player", "The second player.")

    override val syntax = withTarget(other)

    private val mirroring = mutableSetOf<RbPlayer>()
    private val pending = mutableSetOf<RbPlayer>()
    private var killing = false

    override fun init(sender: CommandSender, target: RbPlayer, args: Args): Placeholders {
        val target2 = args.getOrNull(other)?.first() ?: return language.playerNotFound.placeholders()
        if (target == target2)
            return language.samePlayers.placeholders()
        setField(target, FIELD_NAME, target2)
        setPlayer(target2)
        setField(target2, FIELD_NAME, target)
        return placeholdersOr("init", "%prefix% %c1%%playerA% %c2%and %c1%%playerB% %c2%are now soul-linked", target)
            .put("playerA", target.name)
            .put("playerB", target2.name)
    }

    override fun deinit(sender: CommandSender, target: RbPlayer): Placeholders {
        val target2 = getField<RbPlayer>(target, FIELD_NAME)?.name ?: "unknown"
        return placeholdersOr("deinit", "%prefix% %c1%%playerA% %c2%and %c1%%playerB% %c2%are no longer soul-linked", target)
            .put("playerA", target.name)
            .put("playerB", target2)
    }

    override fun onRemovePlayer(player: RbPlayer, reason: RemoveReason) {
        val target2 = takeField<RbPlayer>(player, FIELD_NAME) ?: return
        removePlayer(target2)
    }

    override fun onEntityDamage(event: EntityDamageEvent) {
        if (event.isCancelled)
            return
        val player = event.entity.asRb ?: return
        if (player in mirroring) {
            onlyBase(event)
            return
        }
        val soulmate = getField<RbPlayer>(player, FIELD_NAME) ?: return
        if (soulmate.isDead)
            return
        val health = player.health - event.finalDamage
        if (!mirroring.add(soulmate))
            return
        try {
            soulmate.damage(event.finalDamage, event.damageSource)
        } finally {
            mirroring.remove(soulmate)
        }
        if (health > 0)
            match(soulmate, health)
    }

    @Suppress("DEPRECATION")
    private fun onlyBase(event: EntityDamageEvent) {
        for (modifier in EntityDamageEvent.DamageModifier.entries)
            if (modifier != EntityDamageEvent.DamageModifier.BASE && event.isApplicable(modifier))
                event.setDamage(modifier, 0.0)
    }

    override fun onEntityRegainHealth(event: EntityRegainHealthEvent) {
        if (event.isCancelled)
            return
        val player = event.entity.asRb ?: return
        val soulmate = getField<RbPlayer>(player, FIELD_NAME) ?: return
        val max = player.bukkit?.getAttribute(Attribute.MAX_HEALTH)?.value ?: return
        match(soulmate, (player.health + event.amount).coerceAtMost(max))
    }

    private fun match(soulmate: RbPlayer, health: Double) {
        if (soulmate.isDead)
            return
        val max = soulmate.bukkit?.getAttribute(Attribute.MAX_HEALTH)?.value ?: return
        soulmate.health = health.coerceIn(0.0, max)
    }

    override fun onPlayerDeath(event: PlayerDeathEvent) {
        if (killing)
            return
        val player = event.entity.asRb ?: return
        if (pending.remove(player))
            return
        val soulmate = getField<RbPlayer>(player, FIELD_NAME) ?: return
        if (soulmate.isDead || !pending.add(soulmate))
            return
        runTaskLater({
            if (pending.remove(soulmate) && !soulmate.isDead) {
                killing = true
                try {
                    soulmate.health = 0.0
                } finally {
                    killing = false
                }
            }
        }, 1)
    }
}
