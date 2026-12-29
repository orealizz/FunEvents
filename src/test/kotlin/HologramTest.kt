import net.kyori.adventure.text.Component
import org.bukkit.Location
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import su.funtime.events.event.hologram.*
import su.funtime.library.hook.impl.hologram.ManagedHolograms
import java.util.logging.Logger

class HologramTest {
    private class Hook : ManagedHolograms<Any>() {
        val entries = mutableMapOf<String, Any>()
        var edits = 0
        override fun find(id: String) = entries[id]
        override fun spawn(id: String, location: Location, lines: List<String>) = Any().also { entries[id] = it }
        override fun edit(hologram: Any, lines: List<String>) { edits++ }
        override fun relocate(hologram: Any, location: Location) = Unit
        override fun delete(id: String, hologram: Any) { entries.remove(id) }
    }
    private class Provider(override val name: String, var current: Hook?) : HologramProvider {
        override fun hook() = current
        override fun serialize(line: Component) = name + line.toString()
    }

    @Test fun fallbackAndCleanup() {
        val first = Provider("first", null)
        val second = Hook()
        val display = EventHologram("test", Location(null, 0.0, 0.0, 0.0),
            listOf(first, Provider("second", second)), Logger.getAnonymousLogger())
        val lines = listOf(Component.text("5"))
        display.update(lines)
        display.update(lines)
        assertTrue(second.exists("test"))
        assertEquals(0, second.edits)
        display.update(listOf(Component.text("4")))
        assertEquals(1, second.edits)
        val preferred = Hook()
        first.current = preferred
        display.update(lines)
        assertFalse(second.exists("test"))
        assertTrue(preferred.exists("test"))
        preferred.entries.clear()
        display.update(lines)
        assertTrue(preferred.exists("test"))
        display.close()
        display.update(lines)
        assertFalse(preferred.exists("test"))
    }
}
