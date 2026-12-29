package su.funtime.events.event.data.phase

class PhaseManager(val phases: List<EventPhase>) {
    init { require(phases.isNotEmpty() && phases.distinct().size == phases.size) }
    var index: Int = 0
        private set
    val current get() = phases[index]
    fun next(): Boolean {
        if (index == phases.lastIndex) return false
        index++
        return true
    }
}
