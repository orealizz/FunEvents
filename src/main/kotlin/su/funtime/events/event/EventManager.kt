package su.funtime.events.event

import su.funtime.library.extension.sendFormatted
import org.bukkit.Location
import org.bukkit.command.CommandSender
import org.bukkit.plugin.java.JavaPlugin
import su.funtime.events.configuration.PluginConfiguration
import su.funtime.events.event.data.type.*
import su.funtime.library.hook.HookManager
import su.funtime.events.event.hologram.HologramManager
import java.util.logging.Level

class EventManager(val plugin: JavaPlugin, config: PluginConfiguration, hooks: HookManager,
                   vararg registered: EventFactory) {
    val factories = registered.associateBy { it.type.name }
    val registry = EventRegistry<AbstractEvent>()
    private val limit = config.maxActiveEvents
    private val schedule = config.scheduler
    private val pool = if (schedule.enabled) schedule.pool.map { factories.getValue(it.uppercase()) } else emptyList()
    init { require(factories.size == registered.size) }
    private val holograms = HologramManager(config.hologramProvider, hooks, plugin.logger)
    private fun now() = System.nanoTime() / 1_000_000
    private var nextRun = now() + config.scheduler.time.toMillis()
    fun start(id: String, instant: Boolean, target: Location?, sender: CommandSender? = null,
              summoner: String? = null, origin: EventOrigin = EventOrigin.CALLED): AbstractEvent {
        check(registry.size < limit) { "Достигнут лимит ивентов" }
        val factory = factories.getValue(id.uppercase())
        val event = registry.add(factory.type.name) { number ->
            factory.create(EventContext(factory.type, number, factory.settings, origin, target, sender, summoner))
        }
        try {
            event.begin(instant, now(), holograms)
            return event
        } catch (ex: Exception) {
            stop(event)
            throw ex
        }
    }

    fun skip(e: AbstractEvent) {
        if (e.stopped) return
        try {
            if (!e.advance(now(), holograms)) stop(e)
        } catch (ex: Exception) {
            fail(e, ex)
        }
    }

    fun tick() {
        val time = now()
        if (schedule.enabled && time >= nextRun) {
            nextRun = time + schedule.time.toMillis()
            try {
                start(pool.random().type.name, false, null, origin = EventOrigin.SCHEDULED)
            } catch (ex: Exception) { plugin.logger.log(Level.SEVERE, "Ошибка запуска по расписанию", ex) }
        }
        if (registry.size == 0) return
        for (e in registry.all()) {
            if (e.stopped) continue
            try {
                if (!e.tick(time, holograms)) stop(e)
            } catch (ex: Exception) { fail(e, ex) }
        }
    }

    private fun fail(e: AbstractEvent, ex: Exception) {
        stop(e)
        plugin.logger.log(Level.WARNING, "${e.type} #${e.number}", ex)
        e.context.sender?.let { it.sendFormatted("<#FF0000>[✘] <#FFFFE6>Не удалось провести ивент <#FFFF00>№<number>", "number" to e.number) }
    }

    fun stop(e: AbstractEvent) {
        if (e.stopped) return
        registry.remove(e.type.name, e.number)
        try { e.finish() } catch (ex: Exception) { plugin.logger.log(Level.SEVERE, "Ошибка завершения ${e.type}", ex) }
    }

    fun stopAll(id: String? = null) = registry.all().filter { id == null || it.type.name == id }.also { it.forEach(::stop) }.size
}
