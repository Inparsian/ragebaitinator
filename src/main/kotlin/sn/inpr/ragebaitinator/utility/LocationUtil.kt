package sn.inpr.ragebaitinator.utility

import com.github.retrooper.packetevents.PacketEvents
import com.github.retrooper.packetevents.manager.server.ServerVersion
import org.bukkit.*
import org.bukkit.block.Block
import org.bukkit.entity.Entity
import org.bukkit.util.Vector
import sn.inpr.ragebaitinator.Log.warn
import sn.inpr.ragebaitinator.type.RbPlayer
import sn.inpr.ragebaitinator.utility.MathUtil.rcos
import sn.inpr.ragebaitinator.utility.MathUtil.rsin
import kotlin.math.floor

object LocationUtil {
    // The vertical height limit was extended 64 blocks in both directions starting in 1.18
    val downHeightLimit = if (PacketEvents.getAPI().serverManager.version.isNewerThanOrEquals(ServerVersion.V_1_18)) -64 else 0
    val upHeightLimit = if (PacketEvents.getAPI().serverManager.version.isNewerThanOrEquals(ServerVersion.V_1_18)) 319 else 255

    private fun vectorRelativeYaw(baseYaw: Float, radians: Int, distance: Double): Vector {
        val yaw: Double = baseYaw.toDouble() + radians
        return Vector(-rsin(yaw) * distance, 0.0, rcos(yaw) * distance)
    }

    fun vectorRelativeYaw(player: RbPlayer, radians: Int, distance: Double): Vector {
        return vectorRelativeYaw(player.location.yaw, radians, distance)
    }

    fun vectorRelativeYaw(entity: Entity, radians: Int, distance: Double): Vector {
        return vectorRelativeYaw(entity.location.yaw, radians, distance)
    }

    fun locationRelativeYaw(player: RbPlayer, radians: Int, distance: Double): Location {
        return vectorRelativeYaw(player, radians, distance).toLocation(player.world).add(player.location)
    }

    fun locationRelativeYaw(entity: Entity, radians: Int, distance: Double): Location {
        return vectorRelativeYaw(entity, radians, distance).toLocation(entity.world).add(entity.location)
    }

    @Suppress("UNCHECKED_CAST")
    fun <T : Any> World.trySetGameRule(rule: String, value: T) {
        val gameRule = Registry.GAME_RULE.get(NamespacedKey.minecraft(rule)) as? GameRule<T>
        if (gameRule != null)
            setGameRule(gameRule, value)
        else
            warn("Couldn't find game rule $rule. This may be a bug.")
    }

    fun Location.randomInHollowCylinder(radius: Double, yOffset: Double = 0.0): Location {
        val yaw = MathUtil.random(0.0, 360.0)
        val x = rcos(yaw) * radius
        val z = rsin(yaw) * radius
        return this.clone().add(x, yOffset, z)
    }

    fun chunkify(vector: Vector): Vector {
        return Vector(vector.x.toInt() shr 4, vector.y.toInt(), vector.z.toInt() shr 4)
    }

    fun chunkify(location: Location): Vector {
        return chunkify(location.toVector())
    }

    fun blockify(location: Location, pointFive: Boolean): Location {
        val factor = if (pointFive) 0.5 else 0.0
        return Location(
            location.world,
            location.blockX + factor, location.blockY + factor, location.blockZ + factor,
            location.yaw, location.pitch
        )
    }

    fun getSkyDarkening(world: World): Int {
        val clear = when(val time = (world.time % 24000).toInt()) {
            in 0 until 12040 -> 15
            in 12040..13670 -> 15 - ((time - 12040) * 11 + 815) / 1630
            in 13671..22330 -> 4
            in 22331..23961 -> 4 + ((time - 22331) * 11 + 815) / 1630
            else -> 15
        }
        if (world.isThundering) return minOf(clear, 10)
        if (world.hasStorm()) return minOf(clear, 12)
        return clear
    }

    fun getInternalSkyLight(block: Block): Int {
        val sky = block.lightFromSky.toInt()
        if (block.world.environment != World.Environment.NORMAL) return 0
        val darkening = getSkyDarkening(block.world)
        return darkening - (15 - sky)
    }

    fun getHighestBlockBelow(location: Location): Location? {
        val world = location.world
        val x = location.blockX
        val z = location.blockZ

        // The chunk must be loaded, if not, then we won't load it *just* for this
        if (!world!!.isChunkLoaded(x shr 4, z shr 4))
            return null

        for (y in location.blockY downTo 0) {
            if (!world.getBlockAt(x, y, z).isEmpty)
                return Location(world, x.toDouble(), y.toDouble(), z.toDouble())
        }

        return null
    }

    // thx nik
    private fun chunkRadiusMin(x: Double, radius: Double) = floor((x - radius) / 16.0).toInt()
    private fun chunkRadiusMax(x: Double, radius: Double) = floor((x + radius) / 16.0).toInt()
    fun getEntitiesWithinRadius(location: Location, radius: Double): List<Entity> {
        if (location.world == null) return emptyList()

        val entities: MutableList<Entity> = mutableListOf()
        for (x in chunkRadiusMin(location.x, radius)..chunkRadiusMax(location.x, radius)) {
            for (z in chunkRadiusMin(location.z, radius)..chunkRadiusMax(location.z, radius)) {
                if (!location.world!!.isChunkLoaded(x, z)) continue

                for (entity in location.world!!.getChunkAt(x, z).entities)
                    if (entity != null && entity.location.distanceSquared(location) <= radius * radius)
                        entities.add(entity)
            }
        }

        return entities.toList()
    }

    fun createSafeExplosion(location: Location, power: Float) {
        location.world?.createExplosion(location.x, location.y, location.z, power, false, false)
    }

    fun isFinite(vector: Vector): Boolean = vector.x.isFinite() && vector.y.isFinite() && vector.z.isFinite()

    private fun msqrt(x: Int, y: Int) = (x - y) * (x - y)
    fun cylinder(center: Vector, radius: Double, height: Int): Set<Vector> {
        val blocks: MutableSet<Vector> = mutableSetOf()

        for (x in center.blockX - radius.toInt()..center.blockX + radius.toInt()) {
            for (z in center.blockZ - radius.toInt()..center.blockZ + radius.toInt()) {
                for (y in center.blockY..<center.blockY + height) {
                    val dist = msqrt(center.blockX, x) + msqrt(center.blockZ, z)
                    if (dist < radius * radius) {
                        blocks.add(Vector(x, y, z))
                    }
                }
            }
        }

        return blocks.toSet()
    }

    fun sphere(center: Vector, radius: Double): Set<Vector> {
        val blocks: MutableSet<Vector> = mutableSetOf()

        for (x in center.blockX - radius.toInt()..center.blockX + radius.toInt()) {
            for (z in center.blockZ - radius.toInt()..center.blockZ + radius.toInt()) {
                for (y in center.blockY - radius.toInt()..center.blockY + radius.toInt()) {
                    val dist = msqrt(center.blockX, x) + msqrt(center.blockZ, z) + msqrt(center.blockY, y)
                    if (dist < radius * radius) {
                        blocks.add(Vector(x, y, z))
                    }
                }
            }
        }

        return blocks.toSet()
    }
}