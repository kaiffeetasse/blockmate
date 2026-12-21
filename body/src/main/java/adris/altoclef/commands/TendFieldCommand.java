package adris.altoclef.commands;

import adris.altoclef.AltoClef;
import adris.altoclef.commandsystem.ArgParser;
import adris.altoclef.commandsystem.Command;
import adris.altoclef.commandsystem.args.IntArg;
import adris.altoclef.commandsystem.exception.CommandException;
import gg.kai.body.TendFieldTask;
import gg.kai.body.WorkLog;
import net.minecraft.util.math.BlockPos;

/** B25.3: eine Arbeit ohne Auftrag, die Truhe nennt das Gehirn aus GET /umfeld. */
public class TendFieldCommand extends Command {
    public TendFieldCommand() throws CommandException {
        super("tendfield", "Harvests and replants the field next to this chest", new IntArg("x"), new IntArg("y"), new IntArg("z"));
    }

    @Override
    protected void call(AltoClef mod, ArgParser parser) throws CommandException {
        BlockPos chest = new BlockPos(parser.get(Integer.class), parser.get(Integer.class), parser.get(Integer.class));
        TendFieldTask task = new TendFieldTask(chest);
        mod.runUserTask(task, () -> {
            if (task.isFinished() && task.count() > 0) WorkLog.record("field", "", task.count());
            finish();
        });
    }
}
