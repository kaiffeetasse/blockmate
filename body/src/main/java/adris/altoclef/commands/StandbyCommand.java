package adris.altoclef.commands;

import adris.altoclef.AltoClef;
import adris.altoclef.commandsystem.ArgParser;
import adris.altoclef.commandsystem.Command;
import gg.kai.body.StandbyTask;

/** B25.2: ohne Auftrag wach bleiben, sich wehren und essen. */
public class StandbyCommand extends Command {
    public StandbyCommand() {
        super("standby", "Keeps watch without an order: fights back, flees and eats");
    }

    @Override
    protected void call(AltoClef mod, ArgParser parser) {
        mod.getUserTaskChain().signalNextTaskToBeIdleTask(); // sonst haelt StuckChain das Herumstehen fuer Steckenbleiben
        mod.runUserTask(new StandbyTask(), this::finish);
    }
}
