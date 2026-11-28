package sn.inpr.ragebaitinator.utility

import org.bukkit.Bukkit
import org.bukkit.scheduler.BukkitTask
import sn.inpr.ragebaitinator.Main.Companion.plugin
import sn.inpr.ragebaitinator.type.TaskRandomTimer

object Tasks {
    fun runTask(task: Runnable): BukkitTask {
        return Bukkit.getScheduler().runTask(plugin, task)
    }

    fun runTaskAsync(task: Runnable): BukkitTask {
        return Bukkit.getScheduler().runTaskAsynchronously(plugin, task)
    }

    fun runTaskIfNotPrimaryThread(task: Runnable): Any {
        return if (!Bukkit.isPrimaryThread()) runTask(task) else task.run()
    }

    fun runTaskLater(task: Runnable, delay: Long): BukkitTask {
        return Bukkit.getScheduler().runTaskLater(plugin, task, delay)
    }

    fun runTaskTimer(task: Runnable, delay: Long, period: Long): BukkitTask {
        return Bukkit.getScheduler().runTaskTimer(plugin, task, delay, period)
    }

    fun runTaskRandomTimer(task: Runnable, delay: Long, minTicks: Long, maxTicks: Long): BukkitTask {
        return TaskRandomTimer(plugin, task, minTicks, maxTicks, delay)
    }
}