package su.funtime.events.configuration

import su.funtime.library.text.TextFormatter
import su.funtime.library.configuration.Configuration
import java.time.Duration

class PluginConfiguration : Configuration() {
    var hologramProvider = "FancyHolograms"
    var maxActiveEvents = 64
    var scheduler = Schedule()
    var lootTiers = listOf<LootSettings>()
    class Schedule {
        var enabled = true
        var time = Duration.ofMinutes(30)
        var pool = listOf("MYSTIC")
    }
    override fun validate() {
        require(maxActiveEvents in 1..1024 && scheduler.time.toMillis() >= 1000)
        require(!scheduler.enabled || scheduler.pool.isNotEmpty())
        require(lootTiers.map { it.tier }.distinct().size == lootTiers.size)
        require(lootTiers.all { it.stars in 0..5 && it.table.isNotBlank() })
    }
}
class LootSettings {
    var tier = ""
    var name = ""
    var stars = 1
    var color = "<#DEAD91>"
    var table = ""

    fun label(): net.kyori.adventure.text.Component {
        val hover = TextFormatter.miniMessage("<dark_gray>[<filled><gray><empty><dark_gray>]",
            "filled" to TextFormatter.miniMessage(color + "★".repeat(stars)), "empty" to "★".repeat(5 - stars))
        return TextFormatter.miniMessage(color + "<value>", "value" to name).hoverEvent(hover)
    }
}
