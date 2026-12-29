package su.funtime.events.command

import su.funtime.library.extension.sendFormatted
import com.mojang.brigadier.arguments.IntegerArgumentType.*
import org.bukkit.*
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import su.funtime.events.event.EventManager
import su.funtime.library.command.AbstractCommand

class PluginCommand(private val manager: EventManager) : AbstractCommand("fevt") {
    override fun Branch.build() {
        permission("funevents.admin")
        executes { source.sendFormatted("<#FF6600>[i] <#FFFFE6>/fevt start|inststart [eventId] [here|x y z]<newline>/fevt stop|skip [eventId] [номер]<newline>/fevt stopall [eventId]") }
        for (verb in listOf("start", "inststart")) literal(verb) {
            for (id in manager.factories.keys) literal(id.lowercase()) {
                val instant = verb == "inststart"
                executes { launch(source, id, instant, null) }
                literal("here") {
                    requires { it is Player }
                    executes { launch(source, id, instant, (source as Player).location.toBlockLocation()) }
                }
                argument("x", integer(-29999984, 29999984)) {
                    argument("y", integer()) {
                        argument("z", integer(-29999984, 29999984)) {
                            executes {
                                val world = (source as? Player)?.world ?: Bukkit.getWorld(manager.factories.getValue(id).settings.location.world)
                                val y = getInteger(this, "y")
                                if (world == null || y !in world.minHeight until world.maxHeight)
                                    source.sendFormatted("<#FF0000>[✘] <#FFFFE6>Проверьте мир и высоту.")
                                else launch(source, id, instant, Location(world, getInteger(this, "x").toDouble(),
                                    y.toDouble(), getInteger(this, "z").toDouble()))
                            }
                        }
                    }
                }
            }
        }
        for (verb in listOf("skip", "stop")) literal(verb) {
            for (id in manager.factories.keys) literal(id.lowercase()) {
                executes { control(source, id, verb, null) }
                argument("number", integer(1), { manager.registry.numbers(id).map(Int::toString) }) {
                    executes { control(source, id, verb, getInteger(this, "number")) }
                }
            }
        }
        literal("stopall") {
            executes { stopAll(source) }
            for (id in manager.factories.keys) literal(id.lowercase()) { executes { stopAll(source, id) } }
        }
    }
    private fun stopAll(sender: CommandSender, id: String? = null) {
        sender.sendFormatted("<#00FF00>[✔] <#FFFFE6>Остановлено ивентов: <#FFFF00><count>", "count" to manager.stopAll(id))
    }
    private fun launch(sender: CommandSender, id: String, instant: Boolean, location: Location?) {
        try {
            val e = manager.start(id, instant, location, sender)
            sender.sendFormatted("<#00FF00>[✔] <#FFFFE6>Запущен ивент <#FFFF00>№<number>", "number" to e.number)
        } catch (ex: Exception) {
            sender.sendFormatted("<#FF0000>[✘] <#FFFFE6>Не удалось запустить ивент. <reason>", "reason" to ex.message.orEmpty())
        }
    }
    private fun control(sender: CommandSender, id: String, verb: String, number: Int?) {
        val e = manager.registry.get(id, number)
            ?: return sender.sendFormatted("<#FF0000>[✘] <#FFFFE6>Такого ивента нет.")
        if (verb == "skip") manager.skip(e) else manager.stop(e)
        val message = if (e.stopped) "Остановлен ивент" else "Пропущена фаза ивента"
        sender.sendFormatted("<#00FF00>[✔] <#FFFFE6><result> <#FFFF00>№<number>", "result" to message, "number" to e.number)
    }
}
