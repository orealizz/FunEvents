package su.funtime.events.event.hologram.impl

import net.kyori.adventure.text.Component
import su.funtime.events.event.hologram.HologramProvider
import su.funtime.library.hook.HookManager
import su.funtime.library.text.TextFormat
import su.funtime.library.text.TextFormatter

class DHProvider(private val hooks: HookManager) : HologramProvider {
    override val name = "DecentHolograms"
    override fun hook() = hooks.decent
    override fun serialize(line: Component) = TextFormatter.serialize(line, TextFormat.LEGACY)
}
