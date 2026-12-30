package su.funtime.events.event.impl

import org.bukkit.Location
import org.bukkit.Particle
import org.bukkit.SoundCategory
import org.bukkit.entity.Player
import su.funtime.events.event.data.phase.EventPhase
import kotlin.math.*

class MysticEffects {
    private var frame = 0L
    private var last = Long.MIN_VALUE
    private var countdown = Long.MAX_VALUE

    fun start(location: Location) {
        burst(location, Particle.SOUL, 60, .09)
        burst(location, Particle.END_ROD, 60, .09)
        sound(location, "entity.vex.ambient", .65f)
        sound(location, "entity.evoker.cast_spell", .8f)
    }

    fun tick(location: Location, phase: EventPhase, now: Long, remaining: Long) {
        val step = now / 200
        if (step == last) return
        last = step
        if (phase != EventPhase.ACTIVATING && phase != EventPhase.OPENED) return
        val opened = phase == EventPhase.OPENED
        val orbit = if (opened) Particle.WITCH else Particle.FLAME
        val ring = if (opened) Particle.DRAGON_BREATH else Particle.SMOKE
        val angle = ++frame * PI / 40
        val nearby = location.world.getNearbyPlayers(location, 34.0)
        if (nearby.isNotEmpty()) {
            val receivers = nearby.toList()
            val x = cos(angle)
            val z = sin(angle)
            point(location, receivers, orbit, x, z)
            point(location, receivers, orbit, -z, x)
            point(location, receivers, orbit, -x, -z)
            point(location, receivers, orbit, z, -x)
            var dx = 1.0
            var dz = 0.0
            repeat(27) {
                point(location, receivers, ring, dx, dz)
                val next = dx * cosine - dz * sine
                dz = dx * sine + dz * cosine
                dx = next
            }
        }
        val seconds = (remaining + 999) / 1000
        if (!opened && seconds in 1..5 && seconds != countdown) {
            countdown = seconds
            sound(location, "block.note_block.pling", .9f)
            if (seconds == 1L) burst(location, Particle.SOUL, 60, .15, 1.3)
        }
    }

    fun opened() { frame = 0; last = Long.MIN_VALUE }

    fun stop(location: Location) {
        location.world.spawnParticle(Particle.LARGE_SMOKE, location.x + .5, location.y + .5,
            location.z + .5, 45, .1, .1, .1, .1)
        sound(location, "entity.generic.extinguish_fire", 1f)
    }

    private companion object {
        val cosine = cos(PI / 13)
        val sine = sin(PI / 13)
    }

    private fun point(location: Location, receivers: List<Player>, particle: Particle, dx: Double, dz: Double) {
        location.world.spawnParticle(particle, receivers, null, location.x + .5 + dx, location.y + .1,
            location.z + .5 + dz, 0, 0.0, 0.0, 0.0, 0.0,
            if (particle == Particle.DRAGON_BREATH) 1f else null, false)
    }

    private fun burst(location: Location, particle: Particle, count: Int, speed: Double, height: Double = .5) {
        location.world.spawnParticle(particle, location.x + .5, location.y + height, location.z + .5,
            count, 0.0, 0.0, 0.0, speed)
    }

    private fun sound(location: Location, key: String, pitch: Float) {
        location.world.playSound(location.clone().add(.5, .5, .5), "minecraft:$key", SoundCategory.MASTER, 1f, pitch)
    }
}
