package su.funtime.events.event.hologram

import net.kyori.adventure.text.Component
import org.bukkit.Location
import su.funtime.library.hook.impl.hologram.HologramHook
import java.util.logging.Level
import java.util.logging.Logger

class EventHologram internal constructor(
    private val id: String,
    private val position: Location,
    private val providers: List<HologramProvider>,
    private val logger: Logger
) : AutoCloseable {
    private var owner: HologramHook? = null
    private var previous: List<Component>? = null
    private var closed = false
    private val failed = mutableSetOf<HologramHook>()

    fun update(lines: List<Component>) {
        if (closed) return
        for (provider in providers) {
            val hook = provider.hook() ?: continue
            if (hook in failed) continue
            try {
                if (owner !== hook) removeOwned()
                if (owner === hook && previous == lines && hook.exists(id)) return
                val text = lines.map(provider::serialize)
                if (owner !== hook || !hook.update(id, text)) {
                    check(hook.create(id, position, text)) { "Не удалось создать $id" }
                    owner = hook
                }
                previous = lines
                return
            } catch (ex: Exception) {
                failed.add(hook)
                logger.log(Level.WARNING, "${provider.name}: $id", ex)
                removeOwned()
            }
        }
        removeOwned()
    }

    private fun removeOwned() {
        val hook = owner ?: return
        owner = null
        previous = null
        try {
            if (providers.any { it.hook() === hook }) hook.remove(id)
        } catch (ex: Exception) {
            logger.log(Level.WARNING, "Не удалось удалить $id", ex)
        }
    }

    override fun close() {
        closed = true
        removeOwned()
    }
}
