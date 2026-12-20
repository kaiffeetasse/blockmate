package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.tasks.movement.GetToEntityTask;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.util.helpers.LookHelper;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** B2.6: geht zum naechsten Boot und steigt ein. */
public class BoatTask extends Task {
    private enum State { SEEK, WALK, MOUNT, DONE }

    private State state = State.SEEK;
    private BoatEntity boat;
    private int ticks;
    private int stateTicks;
    private BlockPos resultPos;
    private boolean done;

    public BlockPos boatPos() {
        return resultPos;
    }

    private BoatEntity nearest(AltoClef mod) {
        Vec3d from = mod.getPlayer().getPos();
        Box box = new Box(from.add(-16, -8, -16), from.add(16, 8, 16));
        List<BoatEntity> found = mod.getWorld().getEntitiesByClass(BoatEntity.class, box, Entity::isAlive);
        BoatEntity best = null;
        double bestDist = Double.POSITIVE_INFINITY;
        for (BoatEntity b : found) {
            double d = b.squaredDistanceTo(from);
            if (d < bestDist) {
                bestDist = d;
                best = b;
            }
        }
        return best;
    }

    @Override
    protected void onStart() {
        state = State.SEEK;
        boat = null;
        ticks = 0;
        stateTicks = 0;
        resultPos = null;
        done = false;
    }

    @Override
    protected Task onTick() {
        AltoClef mod = AltoClef.getInstance();
        if (state == State.DONE) return null;
        if (mod.getPlayer().getVehicle() instanceof BoatEntity riding) {
            resultPos = riding.getBlockPos();
            done = true;
            state = State.DONE;
            return null;
        }
        switch (state) {
            case SEEK -> {
                boat = nearest(mod);
                if (boat == null) {
                    setDebugState("Suche Boot");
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
                if (boat == null || !boat.isAlive()) {
                    state = State.SEEK;
                    return null;
                }
                double d = boat.squaredDistanceTo(mod.getPlayer());
                if (d <= 2.5 * 2.5) {
                    LookHelper.lookAt(mod, boat.getPos().add(0, 0.4, 0));
                    state = State.MOUNT;
                    stateTicks = 0;
                    return null;
                }
                setDebugState("Gehe zum Boot");
                if (++stateTicks > 300) {
                    state = State.SEEK;
                    stateTicks = 0;
                    return null;
                }
                return new GetToEntityTask(boat, 1.8, false);
            }
            case MOUNT -> {
                if (boat == null || !boat.isAlive()) {
                    state = State.SEEK;
                    return null;
                }
                if (stateTicks % 10 == 0) {
                    LookHelper.lookAt(mod, boat.getPos().add(0, 0.4, 0));
                    mod.getController().interactEntity(mod.getPlayer(), boat, Hand.MAIN_HAND);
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
        return other instanceof BoatTask;
    }

    @Override
    protected String toDebugString() {
        return "Get in the boat";
    }
}
