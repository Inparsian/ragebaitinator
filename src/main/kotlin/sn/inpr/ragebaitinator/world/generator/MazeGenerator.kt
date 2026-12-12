package sn.inpr.ragebaitinator.world.generator

import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.World
import org.bukkit.generator.WorldInfo
import sn.inpr.ragebaitinator.Main
import sn.inpr.ragebaitinator.utility.MathUtil
import sn.inpr.ragebaitinator.world.PocketDimensionGenerator
import java.util.*

class MazeGenerator(private val pathWidth: Int, private val wallHeight: Int, private val wallThickness: Int) : PocketDimensionGenerator() {
    override val name = "Maze"

    private companion object {
        const val FLOOR_Y = 0
        const val CONFIG_KEY = "commands.maze"
        val DEFAULT_FLOOR = Material.SMOOTH_STONE
        val DEFAULT_WALL = Material.STONE_BRICKS
        val DEFAULT_CEILING = Material.BARRIER
    }

    // get these from the config once and use them for the rest of the generator's lifetime,
    // so there's no overhead from per-block config fetching + config changes don't cause generation
    // inconsistencies
    private val floor = Main.configuration.stringOr("$CONFIG_KEY.floor", DEFAULT_FLOOR.name).let { Material.matchMaterial(it) ?: DEFAULT_FLOOR }
    private val wall = Main.configuration.stringOr("$CONFIG_KEY.wall", DEFAULT_WALL.name).let { Material.matchMaterial(it) ?: DEFAULT_WALL }
    private val ceiling = Main.configuration.stringOr("$CONFIG_KEY.ceiling", DEFAULT_CEILING.name).let { Material.matchMaterial(it) ?: DEFAULT_CEILING }

    private val pitch = pathWidth + wallThickness

    override fun generateSurface(worldInfo: WorldInfo, chunkX: Int, chunkZ: Int, chunkData: ChunkData) {
        val layout = MazeLayout(worldInfo.seed)
        val top = FLOOR_Y + wallHeight + 1
        for (x in 0..15) {
            for (z in 0..15) {
                chunkData.setBlock(x, FLOOR_Y, z, floor)
                chunkData.setBlock(x, top, z, ceiling)
                if (isWall(layout, chunkX * 16 + x, chunkZ * 16 + z))
                    chunkData.setRegion(x, FLOOR_Y + 1, z, x + 1, top, z + 1, wall)
            }
        }
    }

    private fun isWall(layout: MazeLayout, x: Int, z: Int): Boolean {
        val cellX = Math.floorDiv(x, pitch)
        val cellZ = Math.floorDiv(z, pitch)
        val west = Math.floorMod(x, pitch) < wallThickness
        val north = Math.floorMod(z, pitch) < wallThickness
        return when {
            west && north -> true
            west -> !layout.isOpen(cellX - 1, cellZ, east = true)
            north -> !layout.isOpen(cellX, cellZ - 1, east = false)
            else -> false
        }
    }

    override fun getFixedSpawnLocation(world: World, random: Random): Location {
        val middle = (wallThickness + pathWidth / 2).toDouble()
        return Location(world, middle, FLOOR_Y + 1.0, middle)
    }
}

class MazeLayout(private val seed: Long) {
    private companion object {
        const val REGION = 24
        const val WIGGLE = 6
        const val BRANCHING = 4
        const val SHIFT = BRANCHING / 2
        const val LINE = 0x6C696E65L
        const val CELLS = 0x63656C6CL
        const val TREE = 0x7472656CL
        const val DOOR = 0x646F6F72L
    }

    private class Tree(val minX: Long, val minZ: Long, val size: Int, val east: BooleanArray, val south: BooleanArray) {
        fun isOpen(x: Long, z: Long, east: Boolean): Boolean {
            val index = ((x - minX) * size + (z - minZ)).toInt()
            return if (east) this.east[index] else south[index]
        }
    }

    private data class Key(val kind: Int, val level: Int, val x: Long, val z: Long)

    private val lines = HashMap<Key, IntArray>()
    private val trees = HashMap<Key, Tree>()

    fun isOpen(x: Int, z: Int, east: Boolean): Boolean {
        val x1 = x.toLong()
        val z1 = z.toLong()
        val x2 = if (east) x1 + 1 else x1
        val z2 = if (east) z1 else z1 + 1
        val regionX = regionX(x1, z1)
        val regionZ = regionZ(x1, z1)
        if (regionX == regionX(x2, z2) && regionZ == regionZ(x2, z2))
            return regionTree(regionX, regionZ).isOpen(x1, z1, east)

        if (east && (regionX(x2, z2) != regionX + 1 || regionZ(x2, z2) != regionZ))
            return false
        if (!east && (regionZ(x2, z2) != regionZ + 1 || regionX(x2, z2) != regionX))
            return false

        val alongCell = if (east) z1 else x1
        var first = if (east) regionX else regionZ
        var row = if (east) regionZ else regionX

        var level = 0
        while (true) {
            val parentFirst = Math.floorDiv(first + SHIFT, BRANCHING.toLong())
            val parentSecond = Math.floorDiv(first + 1 + SHIFT, BRANCHING.toLong())
            val parentRow = Math.floorDiv(row + SHIFT, BRANCHING.toLong())
            if (parentFirst == parentSecond) {
                val localFirst = first + SHIFT - parentFirst * BRANCHING
                val localRow = row + SHIFT - parentRow * BRANCHING
                val linked = if (east)
                    blockTree(level + 1, parentFirst, parentRow).isOpen(localFirst, localRow, true)
                else
                    blockTree(level + 1, parentRow, parentFirst).isOpen(localRow, localFirst, false)
                if (!linked)
                    return false

                val length = pow(level) * REGION
                val door = Math.floorMod(hash(DOOR, level.toLong(), first, row, if (east) 1L else 0L), length)
                return alongCell - start(level, row) * REGION == door
            }
            first = parentFirst
            row = parentRow
            level++
        }
    }

    fun regionX(x: Long, z: Long): Long {
        val region = Math.floorDiv(x, REGION.toLong())
        return when {
            x < region * REGION + offset(0, region, z) -> region - 1
            x >= (region + 1) * REGION + offset(0, region + 1, z) -> region + 1
            else -> region
        }
    }

    fun regionZ(x: Long, z: Long): Long {
        val region = Math.floorDiv(z, REGION.toLong())
        return when {
            z < region * REGION + offset(1, region, x) -> region - 1
            z >= (region + 1) * REGION + offset(1, region + 1, x) -> region + 1
            else -> region
        }
    }

    private fun offset(kind: Int, line: Long, along: Long): Int {
        val position = Math.floorMod(along, REGION.toLong()).toInt()
        val segment = Math.floorDiv(along, REGION.toLong())
        return lines.getOrPut(Key(kind, 0, line, segment)) {
            val offsets = IntArray(REGION)
            var offset = 0
            var move = 0
            for (step in 1 until REGION) {
                val bound = minOf(WIGGLE, (minOf(step, REGION - step) - 1) / 2)
                move = when ((hash(LINE, kind.toLong(), line, segment, step.toLong()) ushr 62).toInt()) {
                    0 -> -1
                    1 -> 0
                    2 -> 1
                    else -> move
                }
                offset = (offset + move).coerceIn(-bound, bound)
                offsets[step] = offset
            }
            offsets
        }[position]
    }

    private fun regionTree(regionX: Long, regionZ: Long): Tree = trees.getOrPut(Key(2, 0, regionX, regionZ)) {
        val size = REGION + 2 * WIGGLE
        val minX = regionX * REGION - WIGGLE
        val minZ = regionZ * REGION - WIGGLE
        val inside = BooleanArray(size * size) {
            val x = minX + it / size
            val z = minZ + it % size
            regionX(x, z) == regionX && regionZ(x, z) == regionZ
        }
        spanningTree(minX, minZ, size, hash(CELLS, regionX, regionZ)) { inside[it] }
    }

    private fun blockTree(level: Int, x: Long, z: Long): Tree = trees.getOrPut(Key(3, level, x, z)) {
        spanningTree(0, 0, BRANCHING, hash(TREE, level.toLong(), x, z)) { true }
    }

    private fun spanningTree(minX: Long, minZ: Long, size: Int, seed: Long, inside: (Int) -> Boolean): Tree {
        val cells = size * size
        val edges = buildList {
            for (cell in 0 until cells) {
                if (!inside(cell))
                    continue
                if (cell / size < size - 1 && inside(cell + size)) add(cell)
                if (cell % size < size - 1 && inside(cell + 1)) add(cells + cell)
            }
        }.toMutableList()
        edges.shuffle(Random(seed))

        val parent = IntArray(cells) { it }
        fun root(cell: Int): Int {
            var current = cell
            while (parent[current] != current) {
                parent[current] = parent[parent[current]]
                current = parent[current]
            }
            return current
        }

        val east = BooleanArray(cells)
        val south = BooleanArray(cells)
        for (edge in edges) {
            val isEast = edge < cells
            val from = edge % cells
            val a = root(from)
            val b = root(if (isEast) from + size else from + 1)
            if (a == b)
                continue
            parent[a] = b
            if (isEast) east[from] = true else south[from] = true
        }
        return Tree(minX, minZ, size, east, south)
    }

    private fun start(level: Int, index: Long): Long {
        var region = index
        repeat(level) { region = region * BRANCHING - SHIFT }
        return region
    }

    private fun pow(level: Int): Long {
        var size = 1L
        repeat(level) { size *= BRANCHING }
        return size
    }

    private fun hash(vararg parts: Long): Long {
        var state = seed
        for (part in parts)
            state = MathUtil.mix64(state xor MathUtil.mix64(part))
        return state
    }
}
