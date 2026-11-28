@file:Suppress("UsePropertyAccessSyntax")

package sn.inpr.ragebaitinator.utility

import com.github.retrooper.packetevents.PacketEvents
import com.github.retrooper.packetevents.manager.server.ServerVersion
import com.github.retrooper.packetevents.protocol.world.damagetype.DamageTypes
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDamageEvent
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityAnimation
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityStatus
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player
import org.bukkit.event.block.Action
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.SkullMeta
import org.bukkit.permissions.Permissible
import org.bukkit.profile.PlayerProfile
import sn.inpr.ragebaitinator.Log
import sn.inpr.ragebaitinator.command.CommandManager
import sn.inpr.ragebaitinator.command.def.BaseToggleTroll
import sn.inpr.ragebaitinator.command.def.CommandInfo
import sn.inpr.ragebaitinator.type.RbPlayer
import sn.inpr.ragebaitinator.type.rb
import sn.inpr.ragebaitinator.type.rbPlayers
import sn.inpr.ragebaitinator.type.sendPacket

object PlayerUtil {
    private const val TROLL = "troll="
    private const val RANDOM = "random="
    private const val RADIUS = "radius="
    private const val WORLD = "world="

    // the maximum double that you can damage a player (i think). any higher will cause a weird glitch
    // that nullifies player damage until the server is restarted.
    const val MAX_POSSIBLE_DAMAGE: Double = 170_141_173_319_264_430_000_000_000_000_000_000_000.0

    fun inVoid(player: Player, offset: Double = 0.0): Boolean = player.rb.isInVoid(offset)

    fun getEnabledTrolls(player: Player): MutableList<String> = getEnabledTrolls(player.rb)

    fun getEnabledTrolls(player: RbPlayer): MutableList<String> {
        val enabled: MutableList<String> = mutableListOf()
        for (cmd in CommandManager.toggleTrolls) {
            val info: CommandInfo = cmd.info
            if (cmd.hasPlayer(player))
                enabled.add(info.name)
        }
        return enabled
    }

    /**
     * The head of a player. This is looked up by name only for a player who isn't known to the server, and only where
     * there is something to look them up in
     */
    fun getHead(name: String): ItemStack = head(name, Bukkit.getPlayerExact(name)?.playerProfile)

    fun getHead(player: OfflinePlayer): ItemStack {
        val name = player.name ?: return ItemStack(Material.BARRIER)
        return head(name, (player as? Player)?.playerProfile)
    }

    private fun head(name: String, profile: PlayerProfile?): ItemStack {
        val head = if (PacketEvents.getAPI().serverManager.version.isOlderThan(ServerVersion.V_1_13))
        // This is not deprecated <1.13
            @Suppress("DEPRECATION")
            ItemStack(Reflection.getMaterial("SKULL_ITEM") ?: return ItemStack(Material.BARRIER), 1, 3.toShort())
        else
            ItemStack(Material.PLAYER_HEAD, 1)

        // Asking for a skin must never be able to stop the head from being made. A name that's looked up has to be
        // something that exists, and on a server that isn't online-mode most of them have never had an account, so
        // there is nothing to find (and no point asking). Those get the default head
        val skinned = runCatching {
            val meta = head.itemMeta as SkullMeta
            meta.setDisplayName("§f$name")
            when {
                profile != null -> meta.ownerProfile = profile
                // IGNORE DEPRECATION WARNING!!! setOwningPlayer fetches skins sync!!!
                Bukkit.getOnlineMode() -> @Suppress("DEPRECATION")
                meta.owner = name
            }
            head.itemMeta = meta
        }

        if (skinned.isFailure) {
            Log.info("&cCouldn't get the skin for the head of $name, using the default one: ${skinned.exceptionOrNull()}")
            val meta = head.itemMeta as SkullMeta
            meta.setDisplayName("§f$name")
            head.itemMeta = meta
        }

        return head
    }

    fun isFireworkBoost(event: PlayerInteractEvent): Boolean {
        return if (event.player.isGliding && event.action == Action.RIGHT_CLICK_AIR) {
            val material = if(PacketEvents.getAPI().serverManager.version.isOlderThan(ServerVersion.V_1_13))
                Reflection.getMaterial("FIREWORK") ?: return false
            else
                Material.FIREWORK_ROCKET
            event.item?.type == material
        } else false
    }

    fun targetSuggestions(typed: String = ""): List<String> = buildList {
        Bukkit.getOnlinePlayers().mapTo(this) { it.name }
        addAll(listOf("@a", "@e", "@r", "@s", "trolled", TROLL, RANDOM, RADIUS, WORLD))
        addAll(if (typed.startsWith(WORLD, true)) Bukkit.getWorlds().map { "$WORLD${it.name}" } else emptyList())
        addAll(if (typed.startsWith(TROLL, true)) CommandManager.toggleTrolls.map { "$TROLL${it.info.name}" } else emptyList())
    }

    // works even without a source
    fun targetPlayers(input: String, source: Permissible? = null): List<Player> {
        val online = Bukkit.getOnlinePlayers()
        val tokens = input.split(",")

        // a token with a - in front takes whatever it selects out of everything else
        val excluded = tokens.filter { it.length > 1 && it.startsWith("-") }
            .flatMap { targetPlayers(it.removePrefix("-"), source) }
            .mapTo(mutableSetOf()) { it.uniqueId }

        return tokens.filterNot { it.length > 1 && it.startsWith("-") }.flatMap { token ->
            when {
                // everybody who has at least one troll on them
                token.equals("trolled", true) ->
                    online.filter { player -> CommandManager.toggleTrolls.any { it.hasPlayer(player) } }

                // everybody who has this troll on them
                token.startsWith(TROLL) -> {
                    val troll = CommandManager.getCommand(token.removePrefix(TROLL)) as? BaseToggleTroll
                    if (troll == null)
                        emptyList()
                    else online.filter { troll.hasPlayer(it) }
                }

                // self
                token.equals("@s", true) || token.equals("!", true) ->
                    listOfNotNull(source as? Player)

                // absolutely everybody
                token.equals("@e", true) || token.equals("**", true) ->
                    online

                // all players (excl. sender)
                token.equals("@a", true) || token.equals("*", true) ->
                    online.filter { it != source }

                // random player (incl. sender)
                token.equals("@r", true) || token.equals("?", true) ->
                    listOfNotNull(online.randomOrNull())

                // random X players
                token.startsWith(RANDOM) -> {
                    val count = token.removePrefix(RANDOM).toIntOrNull() ?: 0
                    if (count <= 0)
                        emptyList()
                    else online.shuffled().take(count)
                }

                // all players in a world (excl. sender)
                token.startsWith(WORLD) -> {
                    val world = token.removePrefix(WORLD)
                    online.filter { it != source && it.world.name.equals(world, true) }
                }

                // all players in X radius from sender, excl. sender
                token.startsWith(RADIUS) -> {
                    val radius = token.removePrefix(RADIUS).toIntOrNull() ?: 0
                    if (source !is Player)
                        emptyList()
                    else online.filter {
                        it != source && it.world == source.world && it.location.distance(source.location) <= radius
                    }
                }

                // specific player
                else -> listOfNotNull(Bukkit.getPlayer(token))
            }
        }.filter { it.uniqueId !in excluded }.distinctBy { it.uniqueId }
    }

    // my method of "damaging" players that bypasses creative, godmode, etc. and has only a one-tick cooldown
    fun packetDamage(rbPlayer: RbPlayer, damage: Double, local: Boolean = false) {
        val player = rbPlayer.bukkit ?: return
        if (player.health <= 0)
            return
        val fatal = player.health - damage <= 0
        player.health = (player.health - damage).coerceAtLeast(0.0)

        // all we need for post-1.19.4 is damage event, which is far more reliable
        // than entity status packets
        if (PacketEvents.getAPI().serverManager.version.isNewerThanOrEquals(ServerVersion.V_1_19_4)) {
            val damageEventPacket = WrapperPlayServerDamageEvent(
                player.entityId,
                DamageTypes.FALL, // sure
                0, 0, null
            )

            if (local)
                rbPlayer.sendPacket(damageEventPacket)
            else
                player.world.rbPlayers.sendPacket(damageEventPacket)
        } else {
            // the notchian server sends both animation & entity status packets
            val animationPacket = WrapperPlayServerEntityAnimation(player.entityId, WrapperPlayServerEntityAnimation.EntityAnimationType.HURT)

            // issues can occur if we send status 3 and the death gets canceled.
            // i'm not going to bother with checking if the death gets canceled for now, so we'll have to
            // deal with this possibly looking weird for the time being
            val statusPacket = WrapperPlayServerEntityStatus(player.entityId, 2)

            if (local)
                rbPlayer.sendPacket(animationPacket, statusPacket)
            else
                player.world.rbPlayers.sendPacket(animationPacket, statusPacket)
        }

        // neither packet plays the hurt/death sound for anyone else
        if (!local)
            for (p in player.world.rbPlayers.filter { it.uuid != rbPlayer.uuid }) {
                val sound = if (fatal) "death" else "hurt"
                p.playSound(player.location, "entity.player.$sound", 1f, 1f)
            }
    }
}