package sn.inpr.ragebaitinator.world

import org.bukkit.block.Biome
import org.bukkit.generator.BiomeProvider
import org.bukkit.generator.ChunkGenerator
import org.bukkit.generator.WorldInfo
import java.util.*

abstract class PocketDimensionGenerator : ChunkGenerator() {
    abstract val name: String

    @Suppress("OVERRIDE_DEPRECATION")
    final override fun generateSurface(worldInfo: WorldInfo, random: Random, chunkX: Int, chunkZ: Int, chunkData: ChunkData) {
        generateSurface(worldInfo, chunkX, chunkZ, chunkData)
    }

    abstract fun generateSurface(worldInfo: WorldInfo, chunkX: Int, chunkZ: Int, chunkData: ChunkData)

    /**
     * Pocket dimensions should be able to generate surface at the very least.
     * Other aspects of world generation are up to the generator implementation.
     */
    final override fun shouldGenerateSurface(): Boolean = true

    open val biome: Biome = Biome.THE_VOID

    override fun getDefaultBiomeProvider(worldInfo: WorldInfo): BiomeProvider = object : BiomeProvider() {
        override fun getBiome(worldInfo: WorldInfo, x: Int, y: Int, z: Int): Biome = biome
        override fun getBiomes(worldInfo: WorldInfo): List<Biome> = listOf(biome)
    }
}