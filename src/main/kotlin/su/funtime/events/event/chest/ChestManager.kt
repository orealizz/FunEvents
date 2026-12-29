package su.funtime.events.event.chest

import org.bukkit.*
import org.bukkit.plugin.java.JavaPlugin
import su.funtime.events.event.impl.MysticEvent

class ChestManager(private val plugin: JavaPlugin) {
    val blocks = mutableMapOf<Location, MysticEvent>()
    private val tickets = mutableMapOf<Chunk, Int>()

    fun place(e: MysticEvent, loc: Location) {
        check(loc !in blocks)
        val chunk = loc.chunk
        if (chunk !in tickets) chunk.addPluginChunkTicket(plugin)
        tickets[chunk] = (tickets[chunk] ?: 0) + 1
        blocks[loc] = e
        loc.block.setType(Material.ENDER_CHEST, false)
    }

    fun remove(loc: Location) {
        blocks.remove(loc)
        val chunk = loc.chunk
        if (loc.block.type == Material.ENDER_CHEST) loc.block.setType(Material.AIR, false)
        val count = tickets.getValue(chunk) - 1
        if (count == 0) {
            tickets.remove(chunk)
            chunk.removePluginChunkTicket(plugin)
        } else tickets[chunk] = count
    }
}
