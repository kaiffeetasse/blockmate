package adris.altoclef.commands;

import adris.altoclef.AltoClef;
import adris.altoclef.commandsystem.ArgParser;
import adris.altoclef.commandsystem.Command;
import adris.altoclef.commandsystem.exception.CommandException;
import gg.kai.body.BoatLog;
import gg.kai.body.BoatTask;

/** B2.6: in das naechste Boot steigen. */
public class BoatCommand extends Command {
    public BoatCommand() throws CommandException {
        super("boat", "Gets into the nearest boat");
    }

    @Override
    protected void call(AltoClef mod, ArgParser parser) throws CommandException {
        BoatTask task = new BoatTask();
        mod.runUserTask(task, () -> {
            if (task.isFinished() && task.boatPos() != null) BoatLog.record(task.boatPos());
            finish();
        });
    }
}
