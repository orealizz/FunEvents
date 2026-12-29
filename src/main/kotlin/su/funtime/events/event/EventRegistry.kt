package su.funtime.events.event

class EventRegistry<T> {
    private val values = mutableMapOf<String, java.util.TreeMap<Int, T>>()
    val size get() = values.values.sumOf { it.size }
    fun add(type: String, factory: (Int) -> T): T {
        val entries = values.getOrPut(type) { java.util.TreeMap() }
        var number = 1
        while (entries.containsKey(number)) number++
        return factory(number).also { entries[number] = it }
    }
    fun get(type: String, number: Int? = null): T? =
        values[type]?.let { if (number == null) it.firstEntry()?.value else it[number] }
    fun remove(type: String, number: Int) {
        values[type]?.let { it.remove(number); if (it.isEmpty()) values.remove(type) }
    }
    fun numbers(type: String): List<Int> = values[type]?.keys?.toList().orEmpty()
    fun all(): List<T> = values.values.flatMap { it.values }
}
