package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.tasks.movement.GetToEntityTask;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.util.helpers.LookHelper;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.HorseEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** B2.7: geht zum naechsten Pferd und steigt auf. */
public class HorseTask extends Task {
    private enum State { SEEK, WALK, MOUNT, DONE }

    private State state = State.SEEK;
    private HorseEntity horse;
    private int ticks;
    private int stateTicks;
    private BlockPos resultPos;
    private boolean done;

    public BlockPos horsePos() {
        return resultPos;
    }

    private HorseEntity nearest(AltoClef mod) {
        Vec3d from = mod.getPlayer().getPos();
        Box box = new Box(from.add(-16, -8, -16), from.add(16, 8, 16));
        List<HorseEntity> found = mod.getWorld().getEntitiesByClass(HorseEntity.class, box, Entity::isAlive);
        HorseEntity best = null;
        double bestDist = Double.POSITIVE_INFINITY;
        for (HorseEntity h : found) {
            double d = h.squaredDistanceTo(from);
            if (d < bestDist) {
                bestDist = d;
                best = h;
            }
        }
        return best;
    }

    @Override
    protected void onStart() {
        state = State.SEEK;
        horse = null;
        ticks = 0;
        stateTicks = 0;
        resultPos = null;
        done = false;
    }

    @Override
    protected Task onTick() {
        AltoClef mod = AltoClef.getInstance();
        if (state == State.DONE) return null;
        if (mod.getPlayer().getVehicle() instanceof HorseEntity riding) {
            resultPos = riding.getBlockPos();
            done = true;
            state = State.DONE;
            return null;
        }
        switch (state) {
            case SEEK -> {
                horse = nearest(mod);
                if (horse == null) {
                    setDebugState("Suche Pferd");
                    if (++ticks > 200) {
                        done = true;
                        state = State.DONE;
                    }
                    return null;
                }
                state = State.WALK;
                stateTicks = 0;
                return null;
            }
            case WALK -> {
                if (horse == null || !horse.isAlive()) {
                    state = State.SEEK;
                    return null;
                }
                double d = horse.squaredDistanceTo(mod.getPlayer());
                if (d <= 2.8 * 2.8) {
                    LookHelper.lookAt(mod, horse.getPos().add(0, 0.8, 0));
                    state = State.MOUNT;
                    stateTicks = 0;
                    return null;
                }
                setDebugState("Gehe zum Pferd");
                if (++stateTicks > 300) {
                    state = State.SEEK;
                    stateTicks = 0;
                    return null;
                }
                return new GetToEntityTask(horse, 2.0, false);
            }
            case MOUNT -> {
                if (horse == null || !horse.isAlive()) {
                    state = State.SEEK;
                    return null;
                }
                if (stateTicks % 10 == 0) {
                    LookHelper.lookAt(mod, horse.getPos().add(0, 0.8, 0));
                    mod.getController().interactEntity(mod.getPlayer(), horse, Hand.MAIN_HAND);
                    mod.getPlayer().swingHand(Hand.MAIN_HAND);
                }
                if (++stateTicks > 100) {
                    state = State.WALK;
                    stateTicks = 0;
                }
                return null;
            }
            default -> {
                return null;
            }
        }
    }

    @Override
    protected void onStop(Task interruptTask) {
    }

    @Override
    public boolean isFinished() {
        return done;
    }

    @Override
    protected boolean isEqual(Task other) {
        return other instanceof HorseTask;
    }

    @Override
    protected String toDebugString() {
        return "Ride the horse";
    }
}
