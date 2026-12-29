import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import su.funtime.events.event.location.terrain.TerrainSmoother
import su.funtime.events.event.location.LocationBuffer
import su.funtime.events.configuration.SpawnArea

class TerrainTest {
    @Test fun slope() {
        val smoother = TerrainSmoother(1)
        assertTrue(smoother.accepts(-40, -41, -40, -40, -41))
        assertFalse(smoother.accepts(70, 71, 69, 70, 70))
        assertFalse(smoother.accepts(70, 70, 70, 70, 45))
        assertFalse(TerrainSmoother(0).accepts(5, 5, 5, 6, 5))
    }

    @Test fun boundedSearch() {
        val smoother = TerrainSmoother(1)
        var calls = 0
        assertEquals(12, smoother.find(10, -5) { x, _ -> calls++; x.takeIf { it == 12 } })
        assertEquals(2, calls)
        calls = 0
        assertNull(smoother.find<Int>(10, -5) { _, _ -> calls++; null })
        assertEquals(5, calls)
    }

    @Test fun cancellationAndTimeout() {
        val buffer = LocationBuffer(SpawnArea().apply { bufferSize = 0 })
        val finder = buffer.search(null, 0)
        assertThrows(IllegalStateException::class.java) { finder.poll(30000) }
        finder.cancel()
        buffer.tick(30001)
        buffer.close()
        assertThrows(IllegalStateException::class.java) { buffer.search(null, 30002) }
    }
}
