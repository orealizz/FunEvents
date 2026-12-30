package su.funtime.events.event.impl

import su.funtime.library.text.TextFormatter
import org.bukkit.*
import su.funtime.events.configuration.*
import su.funtime.events.event.*
import su.funtime.events.event.chest.ChestManager
import su.funtime.events.event.data.phase.EventPhase
import su.funtime.events.event.location.LocationFinder
import su.funtime.events.event.location.LocationBuffer
import su.funtime.library.hook.HookManager

class MysticEvent(context: EventContext, private val chests: ChestManager,
                  hooks: HookManager, tier: LootSettings, private val buffer: LocationBuffer) : AbstractEvent(context) {
    override val lootLabel = tier.label()
    private var search: LocationFinder? = null
    private val effects = MysticEffects()
    private var effectDeadline = 0L
    override val ready get() = search == null
    val inventory = Bukkit.createInventory(null, (settings as MysticConfiguration).inventorySize, TextFormatter.miniMessage(settings.name))

    init {
        val loot = checkNotNull(hooks.funLoots?.takeIf { it.isReady() }?.generate(tier.table)) {
            "Недоступна таблица FunLoots ${tier.table}"
        }
        check(loot.size in 1..inventory.size) { "Неверное количество предметов в ${tier.table}" }
        val slots = (0 until inventory.size).shuffled()
        loot.forEachIndexed { index, item -> inventory.setItem(slots[index], item) }
    }

    override fun onEnter(phase: EventPhase, now: Long) {
        effectDeadline = now + state.duration.toMillis()
        if (phase == EventPhase.OPENED) effects.opened()
        if (phase != EventPhase.CLOSED) return
        if (summoner != null) place(requireNotNull(context.target))
        else search = buffer.search(context.target, now)
    }

    override fun onTick(now: Long) {
        location?.let { effects.tick(it, state.phase, now, effectDeadline - now) }
        val loc = search?.poll(now) ?: return
        place(loc)
        search = null
    }

    private fun place(loc: Location) {
        chests.place(this, loc)
        location = loc
        effects.start(loc)
    }

    override fun onStop() {
        search?.cancel()
        try {
            location?.let { loc ->
                try { effects.stop(loc) } finally { chests.remove(loc) }
            }
        } finally {
            inventory.viewers.toList().forEach { it.closeInventory() }
            inventory.clear()
        }
    }
}
