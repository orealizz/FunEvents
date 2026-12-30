package su.funtime.events.event

class EventRegistry<T> {
    private val values = mutableMapOf<String, java.util.TreeMap<Int, T>>()
    private var snapshot: List<T>? = emptyList()
    var size = 0
        private set
    fun add(type: String, factory: (Int) -> T): T {
        val entries = values.getOrPut(type) { java.util.TreeMap() }
        var number = 1
        while (entries.containsKey(number)) number++
        return factory(number).also {
            entries[number] = it
            size++
            snapshot = null
        }
    }
    fun get(type: String, number: Int? = null): T? =
        values[type]?.let { if (number == null) it.firstEntry()?.value else it[number] }
    fun remove(type: String, number: Int) {
        val entries = values[type] ?: return
        if (!entries.containsKey(number)) return
        entries.remove(number)
        if (entries.isEmpty()) values.remove(type)
        size--
        snapshot = null
    }
    fun numbers(type: String): List<Int> = values[type]?.keys?.toList().orEmpty()
    fun all(): List<T> = snapshot ?: buildList(size) {
        for (entries in values.values) addAll(entries.values)
    }.also { snapshot = it }
}
