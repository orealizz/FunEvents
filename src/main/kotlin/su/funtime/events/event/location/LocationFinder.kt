package su.funtime.events.event.location

import org.bukkit.Location

class LocationFinder internal constructor(
    private val buffer: LocationBuffer, internal val target: Location?,
    internal val expires: Long, internal var attemptsLeft: Int
) {
    internal var result: Location? = null
    internal var failure: String? = null

    fun poll(now: Long): Location? {
        check(now < expires) { "Истекло время поиска места" }
        failure?.let { error(it) }
        val point = result ?: return null
        result = null
        if (buffer.valid(point, target != null)) return point
        check(target == null && attemptsLeft > 0) { "Точка уже занята" }
        buffer.retry(this)
        return null
    }

    fun cancel() = buffer.cancel(this)
}
