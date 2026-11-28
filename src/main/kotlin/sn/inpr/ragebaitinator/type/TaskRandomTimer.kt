package sn.inpr.ragebaitinator.type

import org.bukkit.Bukkit
import org.bukkit.plugin.Plugin
import org.bukkit.scheduler.BukkitTask
import sn.inpr.ragebaitinator.utility.MathUtil

class TaskRandomTimer(
    private val plugin: Plugin,
    private val task: Runnable,
    private val minTicks: Long,
    private val maxTicks: Long,
    delay: Long
) : Runnable, BukkitTask {
    @Volatile private var bukkitTask: BukkitTask
    private val lock = Any()
    @Volatile private var cancelled = false

    init {
        bukkitTask = Bukkit.getScheduler().runTaskLater(plugin, this, delay)
    }

    override fun run() {
        task.run()

        synchronized(lock) {
            if (!cancelled) {
                bukkitTask = Bukkit.getScheduler().runTaskLater(plugin, this, MathUtil.random(minTicks, maxTicks))
            }
        }
    }

    override fun getTaskId(): Int {
        return bukkitTask.taskId
    }

    override fun getOwner(): Plugin {
        return bukkitTask.owner
    }

    override fun isSync(): Boolean {
        return bukkitTask.isSync
    }

    override fun isCancelled(): Boolean {
        return cancelled || bukkitTask.isCancelled
    }

    override fun cancel() {
        synchronized(lock) {
            cancelled = true
            bukkitTask.cancel()
        }
    }
}