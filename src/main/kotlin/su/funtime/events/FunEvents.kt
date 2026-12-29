package su.funtime.events

import org.bukkit.plugin.java.JavaPlugin
import su.funtime.events.command.PluginCommand
import su.funtime.events.configuration.*
import su.funtime.events.event.*
import su.funtime.events.event.chest.ChestManager
import su.funtime.events.event.impl.MysticEvent
import su.funtime.events.event.location.LocationBuffer
import su.funtime.events.event.data.type.EventType
import su.funtime.events.event.chest.ChestListener
import su.funtime.library.FunLibrary
import su.funtime.library.configuration.ConfigurationManager
import su.funtime.library.command.CommandManager
import su.funtime.library.scheduler.ScheduleManager

class FunEvents : JavaPlugin() {
    private val commands = CommandManager(this)
    private var events: EventManager? = null
    private var locations: LocationBuffer? = null

    override fun onEnable() {
        val library = getPlugin(FunLibrary::class.java)
        val configs = ConfigurationManager(this)
        for (path in listOf("config.yml", "events/mystic.yml")) {
            if (!dataFolder.resolve(path).exists()) saveResource(path, false)
        }
        val main = configs.load<PluginConfiguration>("config.yml").value
        val mystic = configs.load<MysticConfiguration>("events/mystic.yml").value
        val chests = ChestManager(this)
        val buffer = LocationBuffer(mystic.location)
        locations = buffer
        val tiers = mystic.lootPool.distinct().map { code -> main.lootTiers.single { it.tier == code } }
        val manager = EventManager(this, main, library.hooks,
            EventFactory(EventType.MYSTIC, mystic) { MysticEvent(it, chests, library.hooks, tiers.random(), buffer) }
        )
        events = manager
        commands.register(PluginCommand(manager))
        server.pluginManager.registerEvents(ChestListener(manager, chests, mystic, library.hooks), this)
        ScheduleManager(this, library.asyncScheduler).timer(1L, 2L) {
            buffer.tick(System.nanoTime() / 1_000_000)
            manager.tick()
        }
    }

    override fun onDisable() {
        commands.close()
        events?.stopAll()
        locations?.close()
    }
}
