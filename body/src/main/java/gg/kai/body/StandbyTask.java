package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.util.helpers.LookHelper;
import net.minecraft.entity.player.PlayerEntity;

/**
 * B25.2: ohne Auftrag wach bleiben. Er steht da und schaut den Spieler neben sich an. Solange diese Aufgabe laeuft,
 * fragt der TaskRunner alle Ketten: wehren, fliehen, essen, aus dem Wasser kommen.
 */
public class StandbyTask extends Task {
    private static final double NEAR = 6;

    @Override
    protected void onStart() {
    }

    @Override
    protected Task onTick() {
        AltoClef mod = AltoClef.getInstance();
        if (mod.getFoodChain().isTryingToEat() || mod.getPlayer().isSleeping()) return null;
        PlayerEntity near = mod.getWorld().getClosestPlayer(mod.getPlayer().getX(), mod.getPlayer().getY(),
                mod.getPlayer().getZ(), NEAR, other -> other != mod.getPlayer() && !other.isSpectator());
        if (near != null) LookHelper.lookAt(mod, near.getEyePos());
        return null;
    }

    @Override
    protected void onStop(Task interruptTask) {
    }

    @Override
    public boolean isFinished() {
        return false;
    }

    @Override
    protected boolean isEqual(Task other) {
        return other instanceof StandbyTask;
    }

    @Override
    protected String toDebugString() {
        return "Keeps watch";
    }
}
