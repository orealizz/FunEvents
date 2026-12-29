package su.funtime.events.event

import org.bukkit.Location
import org.bukkit.command.CommandSender
import su.funtime.events.configuration.EventConfiguration
import su.funtime.events.event.data.type.*

data class EventContext(
    val type: EventType, val number: Int, val settings: EventConfiguration,
    val origin: EventOrigin, val target: Location?, val sender: CommandSender?, val summoner: String?
)

class EventFactory(
    val type: EventType,
    val settings: EventConfiguration,
    val create: (EventContext) -> AbstractEvent
)
