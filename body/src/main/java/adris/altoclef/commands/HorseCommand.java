package adris.altoclef.commands;

import adris.altoclef.AltoClef;
import adris.altoclef.commandsystem.ArgParser;
import adris.altoclef.commandsystem.Command;
import adris.altoclef.commandsystem.exception.CommandException;
import gg.kai.body.HorseLog;
import gg.kai.body.HorseTask;

/** B2.7: auf das naechste Pferd steigen. */
public class HorseCommand extends Command {
    public HorseCommand() throws CommandException {
        super("horse", "Rides the nearest horse");
    }

    @Override
    protected void call(AltoClef mod, ArgParser parser) throws CommandException {
        HorseTask task = new HorseTask();
        mod.runUserTask(task, () -> {
            if (task.isFinished() && task.horsePos() != null) HorseLog.record(task.horsePos());
            finish();
        });
    }
}
