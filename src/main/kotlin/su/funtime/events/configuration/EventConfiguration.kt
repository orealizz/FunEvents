package su.funtime.events.configuration

import su.funtime.library.configuration.Configuration
import su.funtime.events.event.data.phase.EventPhase
import java.time.Duration

open class EventConfiguration : Configuration() {
    var name = "Ивент"
    var location = SpawnArea()
    var bossbarRadius = 64.0
    var hologramHeight = 2.5
    var states = listOf<PhaseSettings>()
    override fun validate() {
        require(bossbarRadius in 1.0..512.0 && hologramHeight.isFinite())
        require(states.size >= 2 && states.first().phase == EventPhase.STARTING)
        require(states.distinctBy { it.phase }.size == states.size)
        require(states.all { it.duration.toMillis() > 0 })
        states.filter { it.bossbar.isNotBlank() }.forEach {
            val parts = it.bossbar.split('|')
            require(parts.size == 3)
            net.kyori.adventure.bossbar.BossBar.Color.valueOf(parts[1])
            net.kyori.adventure.bossbar.BossBar.Overlay.valueOf(parts[2].replace("SEGMENTED_", "NOTCHED_"))
        }
        with(location) {
            require(bufferSize in 0..64 && parallelLoads in 1..8 && maxHeightDifference in 0..16)
            biomes = biomes.map { it.lowercase().removePrefix("minecraft:") }
            forbiddenBlocks = forbiddenBlocks.map { it.uppercase().removePrefix("MINECRAFT:") }
            require(minX <= maxX && minZ <= maxZ && maxAttempts in 1..1024 && timeout.toMillis() > 0)
            require(minX >= -29999984 && minZ >= -29999984 && maxX <= 29999984 && maxZ <= 29999984)
        }
    }
}
class SpawnArea {
    var bufferSize = 4
    var parallelLoads = 2
    var maxHeightDifference = 1
    var world = "world"
    var minX = -2500
    var maxX = 2500
    var minZ = -2500
    var maxZ = 2500
    var maxAttempts = 64
    var timeout = Duration.ofSeconds(30)
    var biomes = listOf<String>()
    var forbiddenBlocks = listOf<String>()
}
class PhaseSettings {
    var phase = EventPhase.STARTING
    var duration = Duration.ofSeconds(1)
    var notification = listOf<String>()
    var playerNotification = listOf<String>()
    var bossbar = ""
    var hologram = listOf<String>()
}

class MysticConfiguration : EventConfiguration() {
    var activatorIdentifier = "mystic-loot1"
    var additionalActivators = listOf<String>()
    var inventorySize = 54
    var lootPool = listOf<String>()
    override fun validate() {
        super.validate()
        require(inventorySize in 9..54 && inventorySize % 9 == 0 && lootPool.isNotEmpty())
        require(states.map { it.phase } == listOf(EventPhase.STARTING, EventPhase.CLOSED, EventPhase.ACTIVATING, EventPhase.OPENED))
    }
}
