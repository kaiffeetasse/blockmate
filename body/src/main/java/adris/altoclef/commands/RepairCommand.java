package adris.altoclef.commands;

import adris.altoclef.AltoClef;
import adris.altoclef.commandsystem.ArgParser;
import adris.altoclef.commandsystem.Command;
import adris.altoclef.commandsystem.args.StringArg;
import adris.altoclef.commandsystem.exception.CommandException;
import adris.altoclef.commandsystem.exception.RuntimeCommandException;
import gg.kai.body.RepairLog;
import gg.kai.body.RepairTask;
import java.util.Locale;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/** B13.3: einen kaputten Gegenstand am Amboss reparieren. */
public class RepairCommand extends Command {
    public RepairCommand() throws CommandException {
        super("repair", "Repairs an item at the nearest anvil", new StringArg("item"));
    }

    @Override
    protected void call(AltoClef mod, ArgParser parser) throws CommandException {
        String name = parser.get(String.class).toLowerCase(Locale.ROOT);
        Identifier id = Identifier.tryParse("minecraft:" + name);
        Item item = id == null ? null : Registries.ITEM.get(id);
        if (item == null || !mod.getItemStorage().hasItem(item)) {
            throw new RuntimeCommandException("Ich habe keinen solchen Gegenstand: " + name);
        }
        RepairTask task = new RepairTask(item, name);
        mod.runUserTask(task, () -> {
            if (task.isFinished() && task.repairedCount() > 0) {
                RepairLog.record(task.repairedItem(), task.repairedCount(), task.beforeDamage(),
                        task.resultDamage(), task.resultPos());
            }
            finish();
        });
    }
}
