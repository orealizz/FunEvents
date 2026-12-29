package su.funtime.events.event.hologram

import net.kyori.adventure.text.Component
import su.funtime.library.hook.impl.hologram.HologramHook

interface HologramProvider {
    val name: String
    fun hook(): HologramHook?
    fun serialize(line: Component): String
}
