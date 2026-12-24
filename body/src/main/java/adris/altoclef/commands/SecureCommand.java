package adris.altoclef.commands;

import adris.altoclef.AltoClef;
import adris.altoclef.commandsystem.ArgParser;
import adris.altoclef.commandsystem.Command;
import adris.altoclef.commandsystem.exception.CommandException;
import adris.altoclef.commandsystem.exception.RuntimeCommandException;
import adris.altoclef.util.ItemTarget;
import gg.kai.body.SecureValuablesTask;

/** U6: Wertsachen (Augen von Ender, Diamanten, Blaze, Obsidian) in eine eigene Truhe legen. */
public class SecureCommand extends Command {
    public SecureCommand() throws CommandException {
        super("secure", "Puts the valuables into a nearby chest, or places a new one");
    }

    @Override
    protected void call(AltoClef mod, ArgParser parser) throws CommandException {
        ItemTarget[] targets = SecureValuablesTask.valuables(mod);
        if (targets.length == 0) throw new RuntimeCommandException("Nichts Wertvolles dabei");
        SecureValuablesTask task = new SecureValuablesTask(targets);
        mod.runUserTask(task, this::finish);
    }
}
