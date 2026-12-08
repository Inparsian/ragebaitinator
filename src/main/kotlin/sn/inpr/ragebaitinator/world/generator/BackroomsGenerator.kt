package sn.inpr.ragebaitinator.world.generator

import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.World
import org.bukkit.generator.WorldInfo
import sn.inpr.ragebaitinator.world.WorldGenerator
import java.util.*

/** Level 0 */
class BackroomsGenerator(private val pathWidth: Int = 4) : WorldGenerator() {
    override val name = "Backrooms"

    private companion object {
        const val FLOOR_Y = 0
        const val CEILING_Y = 4

        val FLOOR = Material.YELLOW_TERRACOTTA
        val WALL = Material.SMOOTH_SANDSTONE
        val CEILING = Material.SMOOTH_QUARTZ
        val LIGHT = Material.OCHRE_FROGLIGHT
        val ROOF = Material.BARRIER

        const val WALL_CHANCE = 0.45
        const val PILLAR_CHANCE = 0.08
        const val DARK_SIZE = 3
        const val DARK_CHANCE = 0.15
        const val DEAD_CHANCE = 0.08

        const val SALT = 0x6261636BL
        const val WALL_TAG = 0x77616C6CL
        const val PILLAR_TAG = 0x70696C6CL
        const val DARK_TAG = 0x6461726BL
        const val DEAD_TAG = 0x64656164L
    }

    private val pitch = pathWidth + 1

    override fun generateSurface(worldInfo: WorldInfo, chunkX: Int, chunkZ: Int, chunkData: ChunkData) {
        val seed = worldInfo.seed xor SALT
        val layout = MazeLayout(seed)
        for (x in 0..15) {
            for (z in 0..15) {
                val worldX = chunkX * 16 + x
                val worldZ = chunkZ * 16 + z
                chunkData.setBlock(x, FLOOR_Y, z, FLOOR)
                chunkData.setBlock(x, CEILING_Y, z, if (isLight(seed, worldX, worldZ)) LIGHT else CEILING)
                chunkData.setBlock(x, CEILING_Y + 1, z, ROOF)
                if (isWall(layout, seed, worldX, worldZ))
                    chunkData.setRegion(x, FLOOR_Y + 1, z, x + 1, CEILING_Y, z + 1, WALL)
            }
        }
    }

    private fun wall(layout: MazeLayout, seed: Long, x: Int, z: Int, east: Boolean): Boolean =
        !layout.isOpen(x, z, east) && chance(seed, WALL_TAG, x, z, if (east) 1 else 0) < WALL_CHANCE

    private fun isWall(layout: MazeLayout, seed: Long, x: Int, z: Int): Boolean {
        val cellX = Math.floorDiv(x, pitch)
        val cellZ = Math.floorDiv(z, pitch)
        val west = Math.floorMod(x, pitch) == 0
        val north = Math.floorMod(z, pitch) == 0
        return when {
            west && north ->
                wall(layout, seed, cellX, cellZ - 1, east = false)
                        || wall(layout, seed, cellX - 1, cellZ - 1, east = false)
                        || wall(layout, seed, cellX - 1, cellZ, east = true)
                        || wall(layout, seed, cellX - 1, cellZ - 1, east = true)
                        || chance(seed, PILLAR_TAG, cellX, cellZ, 0) < PILLAR_CHANCE
            west -> wall(layout, seed, cellX - 1, cellZ, east = true)
            north -> wall(layout, seed, cellX, cellZ - 1, east = false)
            else -> false
        }
    }

    private fun isLight(seed: Long, x: Int, z: Int): Boolean {
        val middle = (pathWidth - 1) / 2..pathWidth / 2
        val localX = Math.floorMod(x, pitch) - 1
        val localZ = Math.floorMod(z, pitch) - 1
        if (localX !in middle || localZ !in middle)
            return false
        val cellX = Math.floorDiv(x, pitch)
        val cellZ = Math.floorDiv(z, pitch)
        return chance(seed, DARK_TAG, Math.floorDiv(cellX, DARK_SIZE), Math.floorDiv(cellZ, DARK_SIZE), 0) >= DARK_CHANCE
                && chance(seed, DEAD_TAG, cellX, cellZ, 0) >= DEAD_CHANCE
    }

    override fun getFixedSpawnLocation(world: World, random: Random): Location {
        val middle = (1 + pathWidth / 2).toDouble()
        return Location(world, middle, FLOOR_Y + 1.0, middle)
    }

    private fun chance(seed: Long, tag: Long, x: Int, z: Int, extra: Int): Double {
        var state = seed
        for (part in longArrayOf(tag, x.toLong(), z.toLong(), extra.toLong()))
            state = mix(state xor mix(part))
        return (state ushr 11) * (1.0 / (1L shl 53))
    }

    // SplitMix64's finalizer
    private fun mix(value: Long): Long {
        var z = value + -0x61c8864680b583ebL
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }
}
