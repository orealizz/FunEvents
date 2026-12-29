package su.funtime.events.event.location

import org.bukkit.*
import su.funtime.events.configuration.SpawnArea
import su.funtime.events.event.location.terrain.Terrain
import java.util.concurrent.CompletableFuture
import kotlin.random.Random

class LocationBuffer(private val area: SpawnArea) : AutoCloseable {
    private val terrain = Terrain(area)
    private val ready = ArrayDeque<Location>()
    private val waiting = ArrayDeque<LocationFinder>()
    private val loading = mutableListOf<Load>()
    private var warmAttempts = area.maxAttempts
    private var closed = false

    private class Load(val owner: LocationFinder?, val world: World, val x: Int, val z: Int,
                       val expires: Long, val chunks: List<CompletableFuture<Chunk>>) {
        fun cancel() = chunks.forEach { it.cancel(false) }
    }

    fun search(target: Location?, now: Long): LocationFinder {
        check(!closed)
        val finder = LocationFinder(this, target, now + area.timeout.toMillis(), area.maxAttempts)
        if (target == null && ready.isNotEmpty()) {
            val point = ready.first()
            val world = Bukkit.getWorld(area.world)
            if (world != null && world.isChunkLoaded(point.blockX shr 4, point.blockZ shr 4)) {
                ready.removeFirst()
                warmAttempts = area.maxAttempts
                finder.attemptsLeft--
                finder.result = Location(world, point.x, point.y, point.z)
                return finder
            }
        }
        waiting.addLast(finder)
        return finder
    }

    internal fun cancel(finder: LocationFinder) {
        waiting.remove(finder)
        loading.removeIf {
            if (it.owner !== finder) false else {
                it.cancel()
                true
            }
        }
    }

    fun tick(now: Long) {
        if (closed) return
        if (loading.isEmpty() && waiting.isEmpty() && (ready.size >= area.bufferSize || warmAttempts == 0)) return
        val iterator = loading.iterator()
        while (iterator.hasNext()) {
            val load = iterator.next()
            if (now < load.expires && load.chunks.any { !it.isDone }) continue
            iterator.remove()
            try {
                if (now >= load.expires) {
                    load.cancel()
                    load.owner?.failure = "Истекло время поиска места"
                    continue
                }
                val result = resolve(load)
                val owner = load.owner
                if (owner == null) {
                    if (result != null && result !in ready && ready.size < area.bufferSize) ready.addLast(result)
                } else if (result != null) owner.result = result
                else if (owner.target != null || owner.attemptsLeft == 0) owner.failure = "Нет подходящего места для ивента"
                else waiting.addLast(owner)
            } catch (ex: Exception) {
                load.owner?.failure = ex.message ?: "Ошибка проверки чанка"
                if (load.owner == null) warmAttempts = 0
            }
        }
        repeat(area.parallelLoads - loading.size) {
            val owner = waiting.removeFirstOrNull()
            if (owner == null && (warmAttempts <= 0 || ready.size + loading.size >= area.bufferSize)) return
            val target = owner?.target
            val world = target?.world ?: Bukkit.getWorld(area.world)
            if (world == null) {
                owner?.failure = "Мир ${area.world} не загружен"
                return
            }
            if (owner == null) warmAttempts-- else owner.attemptsLeft--
            val cached = if (owner != null && target == null) ready.removeFirstOrNull() else null
            if (cached != null) {
                warmAttempts = area.maxAttempts
                if (world.isChunkLoaded(cached.blockX shr 4, cached.blockZ shr 4)) {
                    owner!!.result = Location(world, cached.x, cached.y, cached.z)
                    return@repeat
                }
            }
            val x = target?.blockX ?: cached?.blockX ?: Random.nextInt(area.minX, area.maxX + 1)
            val z = target?.blockZ ?: cached?.blockZ ?: Random.nextInt(area.minZ, area.maxZ + 1)
            if (!world.worldBorder.isInside(Location(world, x + .5, 0.0, z + .5))) {
                if (owner != null) {
                    if (target != null || owner.attemptsLeft == 0) owner.failure = "Точка за границей мира"
                    else waiting.addLast(owner)
                }
                return@repeat
            }
            val requests = mutableListOf<CompletableFuture<Chunk>>()
            try {
                fun request(cx: Int, cz: Int) {
                    if (!world.isChunkLoaded(cx, cz)) requests.add(world.getChunkAtAsync(cx, cz))
                }
                val cx = x shr 4
                val cz = z shr 4
                request(cx, cz)
                if (target == null) {
                    if ((x and 15) == 0) request(cx - 1, cz)
                    if ((x and 15) == 15) request(cx + 1, cz)
                    if ((z and 15) == 0) request(cx, cz - 1)
                    if ((z and 15) == 15) request(cx, cz + 1)
                }
                loading.add(Load(owner, world, x, z, owner?.expires ?: now + area.timeout.toMillis(), requests))
            } catch (ex: Exception) {
                requests.forEach { it.cancel(false) }
                owner?.failure = ex.message ?: "Ошибка загрузки чанка"
                if (owner == null) warmAttempts = 0
            }
        }
    }

    private fun resolve(load: Load): Location? {
        val world = load.world
        if (load.chunks.any { it.getNow(null) == null } || !world.isChunkLoaded(load.x shr 4, load.z shr 4)) return null
        val target = load.owner?.target
        if (target != null) return target.takeIf {
            it.blockY in world.minHeight until world.maxHeight && world.worldBorder.isInside(it) && it.block.type.isAir
        }
        return terrain.find(world, load.x, load.z)
    }

    internal fun valid(location: Location, exact: Boolean): Boolean {
        val world = location.world
        if (!world.isChunkLoaded(location.blockX shr 4, location.blockZ shr 4)) return false
        return if (exact) location.block.type.isAir && world.worldBorder.isInside(location)
        else terrain.surface(world, location.blockX, location.blockZ) == location
    }

    internal fun retry(finder: LocationFinder) { waiting.addLast(finder) }

    override fun close() {
        closed = true
        loading.forEach { it.cancel() }
        loading.clear()
        waiting.clear()
        ready.clear()
    }
}
