package su.funtime.events.event.location.terrain

import org.bukkit.*
import su.funtime.events.configuration.SpawnArea

class Terrain(private val area: SpawnArea) {
    private val biomes = area.biomes.toHashSet()
    private val forbidden = area.forbiddenBlocks.toHashSet()
    private val smoother = TerrainSmoother(area.maxHeightDifference)

    fun find(world: World, x: Int, z: Int): Location? = smoother.find(x, z) { px, pz ->
        if (px !in area.minX..area.maxX || pz !in area.minZ..area.maxZ ||
            px shr 4 != x shr 4 || pz shr 4 != z shr 4) null
        else surface(world, px, pz)
    }

    fun surface(world: World, x: Int, z: Int): Location? {
        if (!world.worldBorder.isInside(Location(world, x + .5, 0.0, z + .5))) return null
        val y = height(world, x, z)
        if (y < world.minHeight || y + 2 >= world.maxHeight) return null
        val floor = world.getBlockAt(x, y, z)
        if (!floor.type.isSolid || floor.type.name in forbidden || floor.type == Material.ENDER_CHEST) return null
        if (biomes.isNotEmpty() && floor.biome.key.key !in biomes) return null
        if (!world.getBlockAt(x, y + 1, z).type.isAir) return null
        if (!smoother.accepts(y, height(world, x, z - 1), height(world, x, z + 1),
                height(world, x - 1, z), height(world, x + 1, z))) return null
        return Location(world, x.toDouble(), y + 1.0, z.toDouble())
    }

    private fun height(world: World, x: Int, z: Int): Int {
        if (!world.isChunkLoaded(x shr 4, z shr 4)) return Int.MIN_VALUE / 2
        return world.getHighestBlockYAt(x, z, HeightMap.WORLD_SURFACE)
    }
}
