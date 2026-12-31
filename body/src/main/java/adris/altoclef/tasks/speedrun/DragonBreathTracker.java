package adris.altoclef.tasks.speedrun;

import adris.altoclef.AltoClef;
import adris.altoclef.BotBehaviour;
import adris.altoclef.tasks.movement.CustomBaritoneGoalTask;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.util.helpers.WorldHelper;
import adris.altoclef.util.progresscheck.MovementProgressChecker;
import baritone.api.pathing.goals.Goal;
import baritone.api.pathing.goals.GoalRunAway;
import net.minecraft.entity.AreaEffectCloudEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.HashSet;

public class DragonBreathTracker {
    private final HashSet<BlockPos> breathBlocks = new HashSet<>();

    public void updateBreath(AltoClef mod) {
        breathBlocks.clear();
        for (AreaEffectCloudEntity cloud : mod.getEntityTracker().getTrackedEntities(AreaEffectCloudEntity.class)) {
            for (BlockPos bad : WorldHelper.getBlocksTouchingBox(cloud.getBoundingBox())) {
                breathBlocks.add(bad);
            }
        }
    }

    public boolean isTouchingDragonBreath(BlockPos pos) {
        return breathBlocks.contains(pos);
    }

    public Task getRunAwayTask() {
        return new RunAwayFromDragonsBreathTask();
    }

    private DragonBreathTracker dragonBreathTracker() {
        return this;
    }

    private class RunAwayFromDragonsBreathTask extends CustomBaritoneGoalTask {

        private long lastGoalMs;
        private Vec3d lastGoalAt = Vec3d.ZERO;

        @Override
        protected Task onTick() {
            AltoClef mod = AltoClef.getInstance();
            long now = System.currentTimeMillis();
            boolean touching = false;
            for (BlockPos pos : WorldHelper.getBlocksTouchingPlayer()) {
                if (dragonBreathTracker().isTouchingDragonBreath(pos)) {
                    touching = true;
                    break;
                }
            }
            // E10.5: Ziel neu rechnen, wenn es erreicht ist oder der Atem wieder auf ihm steht.
            boolean reached = cachedGoal != null && cachedGoal.isInGoal(mod.getPlayer().getBlockPos());
            if (cachedGoal == null || gg.kai.body.decide.Breath.refreshGoal(reached, touching, now - lastGoalMs)) {
                // E10.7: ein alter Weg, der woanders beginnt, hielt ihn 3 s im Atem fest.
                if (gg.kai.body.decide.Breath.stalled(touching, mod.getPlayer().getPos().distanceTo(lastGoalAt))) {
                    mod.getClientBaritone().getPathingBehavior().forceCancel();
                }
                cachedGoal = newGoal(mod);
                lastGoalMs = now;
                lastGoalAt = mod.getPlayer().getPos();
            }
            // E10.5: ein fremdes, liegengebliebenes Ziel (Rail-Task auf den Brunnen) haelt Baritones Prozess
            // "aktiv"; CustomBaritoneGoalTask setzt sein Ziel dann nie (Run 23: 10 s im Atem, kein A* im Log).
            var process = mod.getClientBaritone().getCustomGoalProcess();
            if (gg.kai.body.decide.Breath.foreignGoal(process.isActive(), cachedGoal.equals(process.getGoal()))) {
                process.onLostControl();
            }
            return super.onTick();
        }

        @Override
        protected void onStart() {
            super.onStart();
            BotBehaviour botBehaviour = AltoClef.getInstance().getBehaviour();

            botBehaviour.push();
            botBehaviour.setBlockPlacePenalty(Double.POSITIVE_INFINITY);
            // E10.7: neben einem Kristallturm grub er sich durch den Obsidian. So lange lebt keiner im Atem.
            botBehaviour.avoidBlockBreaking(pos -> {
                var world = AltoClef.getInstance().getWorld();
                return !gg.kai.body.decide.Breath.diggable(world.getBlockState(pos).getHardness(world, pos));
            });
            // do NOT ever wander
            checker = new MovementProgressChecker((int) Float.POSITIVE_INFINITY);
        }

        @Override
        protected void onStop(Task interruptTask) {
            super.onStop(interruptTask);
            AltoClef.getInstance().getBehaviour().pop();
        }

        /**
         * E10.6: nie fertig, die Abwehrkette beendet die Flucht selbst. Sonst galt bei der naechsten Wolke noch das
         * erreichte Ziel der letzten, die Aufgabe lief nicht an, und er stand bis zum Tod im Atem (run-38).
         */
        @Override
        public boolean isFinished() {
            return false;
        }

        @Override
        protected Goal newGoal(AltoClef mod) {
            return new GoalRunAway(10, breathBlocks.toArray(BlockPos[]::new));
        }

        @Override
        protected boolean isEqual(Task other) {
            return other instanceof RunAwayFromDragonsBreathTask;
        }

        @Override
        protected String toDebugString() {
            return "ESCAPE Dragons Breath";
        }
    }
}
