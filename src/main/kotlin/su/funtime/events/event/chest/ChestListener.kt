package su.funtime.events.event.chest

import su.funtime.library.extension.sendFormatted
import org.bukkit.event.*
import org.bukkit.event.block.*
import org.bukkit.event.entity.EntityExplodeEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.EquipmentSlot
import su.funtime.events.event.*
import su.funtime.events.event.data.phase.EventPhase

class ChestListener(private val manager: EventManager, private val chests: ChestManager, private val settings: su.funtime.events.configuration.MysticConfiguration, private val hooks: su.funtime.library.hook.HookManager) : Listener {
    private val pending = java.util.IdentityHashMap<BlockPlaceEvent, AbstractEvent>()

    @EventHandler(priority = EventPriority.MONITOR)
    fun finish(event: BlockPlaceEvent) {
        val mystic = pending.remove(event) ?: return
        if (event.isCancelled || !event.canBuild()) manager.stop(mystic)
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun place(event: BlockPlaceEvent) {
        if (!event.canBuild()) return
        val id = hooks.funItems?.id(event.itemInHand) ?: return
        if (id != settings.activatorIdentifier && id !in settings.additionalActivators) return
        try {
            check(event.blockReplacedState.type.isAir)
            pending[event] = manager.start("MYSTIC", true, event.block.location, event.player, event.player.name)
        } catch (ex: Exception) {
            event.isCancelled = true
            event.player.sendFormatted("<#FF0000>[✘] <#FFFFE6>Не удалось призвать мистик.")
            manager.plugin.logger.warning(ex.toString())
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    fun interact(event: PlayerInteractEvent) {
        if (event.action != Action.RIGHT_CLICK_BLOCK) return
        val e = chests.blocks[event.clickedBlock?.location ?: return] ?: return
        val denied = event.useInteractedBlock() == Event.Result.DENY
        event.isCancelled = true
        if (denied || event.hand != EquipmentSlot.HAND) return
        if (e.state.phase == EventPhase.OPENED) event.player.openInventory(e.inventory)
        else event.player.sendFormatted("<#FF0000>[✘] <#FFFFE6>Мистик ещё закрыт.")
    }

    @EventHandler(ignoreCancelled = true)
    fun protect(event: BlockBreakEvent) {
        if (event.block.location in chests.blocks) event.isCancelled = true
    }
    @EventHandler(ignoreCancelled = true)
    fun explode(event: EntityExplodeEvent) { event.blockList().removeIf { it.location in chests.blocks } }
    @EventHandler(ignoreCancelled = true)
    fun explode(event: BlockExplodeEvent) { event.blockList().removeIf { it.location in chests.blocks } }
    @EventHandler(ignoreCancelled = true)
    fun piston(event: BlockPistonExtendEvent) {
        if (event.blocks.any { it.location in chests.blocks }) event.isCancelled = true
    }
    @EventHandler(ignoreCancelled = true)
    fun piston(event: BlockPistonRetractEvent) {
        if (event.blocks.any { it.location in chests.blocks }) event.isCancelled = true
    }
}
