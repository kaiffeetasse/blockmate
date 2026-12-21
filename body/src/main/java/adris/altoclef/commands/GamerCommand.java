package adris.altoclef.commands;

import adris.altoclef.AltoClef;
import adris.altoclef.commandsystem.ArgParser;
import adris.altoclef.commandsystem.Command;
import gg.kai.body.PlayThroughTask;

public class GamerCommand extends Command {
    public GamerCommand() {
        super("gamer", "Beats the game (Miran version)");
    }

    @Override
    protected void call(AltoClef mod, ArgParser parser) {
        mod.runUserTask(new PlayThroughTask(mod), this::finish);
    }
}