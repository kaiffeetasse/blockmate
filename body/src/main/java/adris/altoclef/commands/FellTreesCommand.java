package adris.altoclef.commands;

import adris.altoclef.AltoClef;
import adris.altoclef.commandsystem.ArgParser;
import adris.altoclef.commandsystem.Command;
import adris.altoclef.commandsystem.args.IntArg;
import adris.altoclef.commandsystem.exception.CommandException;
import gg.kai.body.FellTreesTask;
import gg.kai.body.WorkLog;
import net.minecraft.util.math.BlockPos;

/** B25.4: eine Arbeit ohne Auftrag, die Truhe nennt das Gehirn aus GET /umfeld. */
public class FellTreesCommand extends Command {
    public FellTreesCommand() throws CommandException {
        super("felltrees", "Fells and replants trees next to this chest", new IntArg("x"), new IntArg("y"), new IntArg("z"));
    }

    @Override
    protected void call(AltoClef mod, ArgParser parser) throws CommandException {
        BlockPos chest = new BlockPos(parser.get(Integer.class), parser.get(Integer.class), parser.get(Integer.class));
        FellTreesTask task = new FellTreesTask(chest);
        mod.runUserTask(task, () -> {
            if (task.isFinished() && task.count() > 0) WorkLog.record("trees", "", task.count());
            finish();
        });
    }
}
