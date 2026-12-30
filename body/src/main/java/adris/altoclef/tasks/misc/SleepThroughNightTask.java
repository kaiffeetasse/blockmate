package adris.altoclef.tasks.misc;

import adris.altoclef.AltoClef;
import adris.altoclef.tasksystem.Task;

public class SleepThroughNightTask extends Task {

    @Override
    protected void onStart() {

    }

    @Override
    protected Task onTick() {
        return new PlaceBedAndSetSpawnTask().stayInBed();
    }

    @Override
    protected void onStop(Task interruptTask) {

    }

    @Override
    protected boolean isEqual(Task other) {
        return other instanceof SleepThroughNightTask;
    }

    @Override
    protected String toDebugString() {
        return "Sleeping through the night";
    }

    @Override
    public boolean isFinished() {
        // U9.4: dieselbe Regel wie beim Schlafengehen. Bei Gewitter am Tag war die Aufgabe sonst sofort fertig und
        // begann im naechsten Tick neu: der Auftrag kam nie zum Zug.
        var world = AltoClef.getInstance().getWorld();
        return !gg.kai.body.decide.Night.isNight(world.getTimeOfDay(), world.isThundering());
    }
}
