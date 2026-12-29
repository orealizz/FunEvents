package su.funtime.events.event.hologram

import su.funtime.events.event.AbstractEvent
import su.funtime.events.event.hologram.impl.*
import su.funtime.library.hook.HookManager
import java.util.logging.Logger

class HologramManager(preferred: String, hooks: HookManager, private val logger: Logger) {
    private val providers = listOf(FHProvider(hooks), DHProvider(hooks))
        .sortedByDescending { it.name.equals(preferred, true) }

    init {
        require(providers.any { it.name.equals(preferred, true) }) {
            "hologram-provider: FancyHolograms или DecentHolograms"
        }
        if (providers.first().hook() == null) {
            val fallback = providers.last().takeIf { it.hook() != null }
            logger.warning(if (fallback == null) "Нет доступных провайдеров голограмм"
                else "$preferred недоступен, используется ${fallback.name}")
        }
    }

    fun create(event: AbstractEvent): EventHologram {
        val id = "funevents_${event.type.name.lowercase()}_${event.number}"
        val position = requireNotNull(event.location).clone().add(.5, event.settings.hologramHeight, .5)
        return EventHologram(id, position, providers, logger)
    }
}
