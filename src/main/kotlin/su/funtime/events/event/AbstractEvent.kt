package su.funtime.events.event

import su.funtime.library.text.TextFormatter
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.bossbar.BossBar
import org.bukkit.entity.Player
import su.funtime.events.event.hologram.EventHologram
import net.kyori.adventure.text.Component
import org.bukkit.Location
import org.bukkit.Bukkit
import su.funtime.events.event.data.phase.*
import su.funtime.events.event.hologram.HologramManager

abstract class AbstractEvent(val context: EventContext) {
    val type get() = context.type
    val number get() = context.number
    val summoner get() = context.summoner
    val settings get() = context.settings
    private val phases = PhaseManager(settings.states.map { it.phase })
    val state get() = settings.states[phases.index]
    var location: Location? = null
        protected set(value) {
            field = value
            coordinates = value?.let { gps("${it.blockX} ${it.blockY} ${it.blockZ}") } ?: Component.empty()
        }
    var coordinates: Component = Component.empty()
        private set
    open val lootLabel: Component = Component.empty()
    private var hologram: EventHologram? = null
    private var bar: BossBar? = null
    private val viewers = mutableSetOf<Player>()
    private var spec = emptyList<String>()
    private var deadline = 0L
    var remainingSeconds = 0L
        private set
    var stopped = false
        private set

    protected abstract fun onEnter(phase: EventPhase, now: Long)
    protected open fun onExit(phase: EventPhase) {}
    protected open fun onTick(now: Long) {}
    protected open val ready get() = true
    protected abstract fun onStop()

    internal fun begin(instant: Boolean, now: Long, holograms: HologramManager?) {
        if (instant) check(phases.next())
        enter(now, holograms)
    }

    private fun enter(now: Long, holograms: HologramManager?) {
        val duration = state.duration.toMillis()
        deadline = now + duration
        remainingSeconds = (duration + 999) / 1000
        onEnter(state.phase, now)
        val lines = if (summoner != null) state.playerNotification.ifEmpty { state.notification } else state.notification
        if (lines.isNotEmpty()) Bukkit.getServer().sendMessage(render(lines.joinToString("\n")))
        if (location != null && (state.bossbar.isNotEmpty() || state.hologram.isNotEmpty())) {
            if (state.hologram.isNotEmpty()) hologram = holograms?.create(this)
            if (state.bossbar.isNotBlank()) spec = state.bossbar.split('|')
            updateVisuals(duration)
        }
    }

    internal fun advance(now: Long, holograms: HologramManager?): Boolean {
        if (!ready) {
            deadline = now
            return true
        }
        if (phases.index == phases.phases.lastIndex) return false
        clearVisuals()
        onExit(state.phase)
        phases.next()
        enter(now, holograms)
        return true
    }

    internal fun tick(now: Long, holograms: HologramManager?): Boolean {
        onTick(now)
        if (!ready) return true
        val left = deadline - now
        if (left <= 0) return advance(now, holograms)
        if ((left + 999) / 1000 != remainingSeconds) {
            remainingSeconds = (left + 999) / 1000
            updateVisuals(left)
        }
        return true
    }

    internal fun finish() {
        if (stopped) return
        stopped = true
        try { onExit(state.phase) } finally {
            try { clearVisuals() } finally { onStop() }
        }
    }

    internal companion object {
        fun gps(coordinates: String) = Component.text(coordinates)
            .clickEvent(ClickEvent.runCommand("/gps $coordinates"))
            .hoverEvent(TextFormatter.miniMessage("<#00CCFF>➥ Нажмите<#FFFFE6>, чтобы установить <#00CCFF>GPS<newline>" +
                "<#FFFFE6>Стрелка компаса будет<newline>указывать на место ивента."))
    }

    protected open fun render(text: String): Component {
        val loc = location
        return TextFormatter.miniMessage(text, "name" to settings.name, "number" to number,
            "player" to summoner.orEmpty(), "loot" to lootLabel,
            "location" to coordinates, "x" to (loc?.blockX ?: 0), "y" to (loc?.blockY ?: 0),
            "z" to (loc?.blockZ ?: 0), "time" to remainingSeconds,
            "formattedtime" to remainingSeconds.toString() + " сек")
    }

    private fun updateVisuals(left: Long) {
        if (spec.isNotEmpty()) {
            val center = requireNotNull(location).clone().add(.5, .5, .5)
            val title = render(spec[0])
            val progress = (left.toFloat() / state.duration.toMillis()).coerceIn(0f, 1f)
            val current = bar ?: BossBar.bossBar(title, progress, BossBar.Color.valueOf(spec[1]),
                BossBar.Overlay.valueOf(spec[2].replace("SEGMENTED_", "NOTCHED_"))).also { bar = it }
            current.name(title).progress(progress)
            val radius = settings.bossbarRadius
            val nearby = center.world.getNearbyPlayers(center, radius).filterTo(hashSetOf()) {
                it.location.distanceSquared(center) <= radius * radius
            }
            viewers.removeIf { if (it in nearby) false else { it.hideBossBar(current); true } }
            nearby.forEach { if (viewers.add(it)) it.showBossBar(current) }
        }
        hologram?.update(state.hologram.map(::render))
    }

    private fun clearVisuals() {
        bar?.let { current -> viewers.forEach { it.hideBossBar(current) } }
        viewers.clear()
        bar = null
        spec = emptyList()
        hologram?.close()
        hologram = null
    }
}
