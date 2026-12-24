@file:Suppress("UsePropertyAccessSyntax")

package sn.inpr.ragebaitinator

import com.github.retrooper.packetevents.PacketEvents
import com.github.retrooper.packetevents.event.PacketListenerAbstract
import org.bstats.bukkit.Metrics
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.plugin.java.JavaPlugin
import sn.inpr.ragebaitinator.Log.info
import sn.inpr.ragebaitinator.Log.warn
import sn.inpr.ragebaitinator.command.CommandManager
import sn.inpr.ragebaitinator.command.def.BaseToggleTroll
import sn.inpr.ragebaitinator.database.Blocks
import sn.inpr.ragebaitinator.database.SQLite
import sn.inpr.ragebaitinator.gui.GuiHandler
import sn.inpr.ragebaitinator.gui.def.Menu
import sn.inpr.ragebaitinator.integrations.PAPI
import sn.inpr.ragebaitinator.integrations.PAPIExpansion
import sn.inpr.ragebaitinator.listeners.BukkitEventListener
import sn.inpr.ragebaitinator.listeners.PacketListener
import sn.inpr.ragebaitinator.utility.TimeUtil
import sn.inpr.ragebaitinator.world.PocketDimensionManager

private const val BSTATS_SERVICE_ID = 35304

class Main : JavaPlugin() {
    companion object {
        var configuration = Config()
        var language: LanguageConfig = LanguageConfig()
        val plugin get() = getPlugin(Main::class.java)

        fun namespacedKey(key: String) = NamespacedKey(plugin, key)
    }

    private var listener: PacketListenerAbstract? = null

    override fun onLoad() {
        configuration = Config("config.yml")
        language = LanguageConfig("language.yml")
        listener = PacketListener()
    }

    override fun onEnable() {
        if (!TimeUtil.cpuTimeSupported)
            warn("&6CPU time is not supported on this system, timing may be inaccurate.")

        val time: String = TimeUtil.formatNano(TimeUtil.timeTask {
            synchronized(this) {
                Bukkit.getPluginManager().registerEvents(BukkitEventListener, this)
                Bukkit.getPluginManager().registerEvents(GuiHandler, this)

                if (configuration.booleanOr("bstats.enabled", true)) {
                    val _ = Metrics(this, BSTATS_SERVICE_ID)

                    if (configuration.booleanOr("bstats.startupWarning", true))
                        info("&6This plugin uses bStats to collect anonymous usage metrics. To opt out, set bstats.enabled to false in your config.")
                }

                if (SQLite.connect() != null)
                    info("&aSQLite connection established")
                else
                    warn("&cFailed to connect to SQLite database")

                if (PAPI.present) {
                    PAPIExpansion().register()
                    info("&aPlaceholderAPI integration complete")
                }

                PacketEvents.getAPI().eventManager.registerListener(listener)

                getCommand("ragebaitinator")?.setExecutor(CommandManager)
                CommandManager.registerCommands()
            }
        })

        info("&aPlugin initialized in $time")
    }

    override fun onDisable() {
        for (command in CommandManager.commands) {
            (command as? BaseToggleTroll)?.clearPlayers()
            command.onDisable()
        }

        Blocks.shutdown()

        // close all menus
        for (player in Bukkit.getOnlinePlayers()) {
            if (player.openInventory.topInventory.holder is Menu)
                player.closeInventory()
        }

        PocketDimensionManager.releaseAll()

        PacketEvents.getAPI().eventManager.unregisterListener(listener)
        info("Goodbye!")
    }
}