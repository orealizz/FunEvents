import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.io.TempDir
import java.nio.file.*
import su.funtime.library.configuration.ConfigurationManager
import su.funtime.events.configuration.*
import su.funtime.events.event.EventRegistry
import su.funtime.events.event.*
import su.funtime.events.event.data.type.*
import su.funtime.events.event.data.phase.*

class EventsTest {
    @Test fun independentLifecycle() {
        val config = EventConfiguration().apply {
            states = listOf(PhaseSettings(), PhaseSettings().apply { phase = EventPhase.VOTING })
            validate()
        }
        val history = mutableListOf<String>()
        val factory = EventFactory(EventType.VOTE, config) { ctx ->
            object : AbstractEvent(ctx) {
                override fun onEnter(phase: EventPhase, now: Long) { history.add(phase.name) }
                override fun onStop() { history.add("stop") }
            }
        }
        val ctx = EventContext(factory.type, 1, config, EventOrigin.CALLED, null, null, null)
        val event = factory.create(ctx)
        event.begin(false, 0, null)
        assertTrue(event.tick(999, null))
        assertTrue(event.tick(1000, null))
        assertFalse(event.advance(1100, null))
        event.finish()
        event.finish()
        assertEquals(listOf("STARTING", "VOTING", "stop"), history)
        val instant = factory.create(ctx)
        instant.begin(true, 0, null)
        assertEquals(EventPhase.VOTING, instant.state.phase)
        instant.finish()
    }
    @Test fun numbers() {
        val registry = EventRegistry<Int>()
        repeat(3) { registry.add("MYSTIC") { it } }
        val before = registry.all()
        registry.remove("MYSTIC", 1)
        assertEquals(listOf(1, 2, 3), before)
        assertEquals(listOf(2, 3), registry.all())
        assertEquals(2, registry.get("MYSTIC"))
        assertEquals(1, registry.add("MYSTIC") { it })
        assertEquals(1, registry.add("VOTE") { it })
        assertEquals(4, registry.size)
        assertEquals(4, registry.all().size)
        assertEquals(3, registry.get("MYSTIC", 3))
    }

    @Test fun resources(@TempDir dir: Path) {
        for (file in listOf("config.yml","events/mystic.yml")) {
            Files.copy(Path.of("src/main/resources", file), dir.resolve(Path.of(file).fileName))
        }
        val configs = ConfigurationManager(dir)
        val main = configs.load<PluginConfiguration>("config.yml").value
        val mystic = configs.load<MysticConfiguration>("mystic.yml").value
        assertEquals(1800L, main.scheduler.time.seconds)
        assertEquals(5, main.lootTiers.size)
        val gps = AbstractEvent.gps("-2250 72 -785")
        assertEquals(net.kyori.adventure.text.event.ClickEvent.runCommand("/gps -2250 72 -785"), gps.clickEvent())
        assertNotNull(gps.hoverEvent())
        val label = main.lootTiers.last().label()
        assertEquals("Легендарный", net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(label))
        assertNotNull(label.hoverEvent())
        main.lootTiers.forEach { assertTrue(Files.exists(Path.of("distribution/FunLoots/loots", it.table + ".json"))) }
        assertEquals(listOf(180L,1L,300L,90L), mystic.states.map { it.duration.seconds })
        assertTrue(mystic.states[2].playerNotification.any { "<player>" in it })
        val phases = PhaseManager(mystic.states.map { it.phase })
        repeat(3) { assertTrue(phases.next()) }
        assertEquals(EventPhase.OPENED, phases.current)
        assertFalse(phases.next())
    }
}


