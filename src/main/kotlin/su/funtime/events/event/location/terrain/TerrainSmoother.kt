package su.funtime.events.event.location.terrain

class TerrainSmoother(private val maxStep: Int) {
    fun accepts(center: Int, north: Int, south: Int, west: Int, east: Int): Boolean {
        val low = minOf(center, north, south, west, east)
        val high = maxOf(center, north, south, west, east)
        return high - low <= maxStep
    }

    inline fun <T : Any> find(x: Int, z: Int, probe: (Int, Int) -> T?): T? {
        probe(x, z)?.let { return it }
        probe(x + 2, z)?.let { return it }
        probe(x - 2, z)?.let { return it }
        probe(x, z + 2)?.let { return it }
        return probe(x, z - 2)
    }
}
