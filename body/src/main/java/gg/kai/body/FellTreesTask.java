package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.tasks.construction.DestroyBlockTask;
import adris.altoclef.tasks.resources.ReplantTask;
import adris.altoclef.tasksystem.Task;
import gg.kai.body.decide.Forest;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** B25.4: ein paar Baeume einer Baumfarm faellen und nachpflanzen (B4), das Holz kommt in die Truhe daneben. */
public class FellTreesTask extends ChoreTask {
    private static final int TREES = 3;
    private static final List<String> LOGS = List.of("oak_log", "birch_log", "spruce_log", "jungle_log", "acacia_log",
            "dark_oak_log", "cherry_log", "mangrove_log");
    private final List<BlockPos> logs = new ArrayList<>();
    private final ReplantTask replant = new ReplantTask();
    private boolean chosen;

    public FellTreesTask(BlockPos chest) {
        super(chest);
    }

    @Override
    protected List<Item> harvest() {
        return LOGS.stream().flatMap(log -> List.of(log, Forest.sapling(log)).stream())
                .map(id -> Registries.ITEM.get(Identifier.ofVanilla(id))).toList();
    }

    @Override
    protected Task work(AltoClef mod) {
        if (!chosen) { // einmal am Anfang, sonst faellt er die ganze Farm
            Surroundings.trees(mod, chest).stream().limit(TREES).forEach(stump -> logs.addAll(Surroundings.tree(mod, stump)));
            chosen = true;
        }
        for (BlockPos pos : logs) {
            if (!isLog(mod, pos) || !stillTrying(pos)) continue; // am Stumpf steht spaeter der Setzling
            setDebugState("Faellt bei " + pos.toShortString());
            return new DestroyBlockTask(pos);
        }
        Task pickup = pickup(mod);
        if (pickup != null) return pickup;
        count = (int) logs.stream().filter(pos -> !isLog(mod, pos)).count();
        if (replant.isFinished()) return null;
        setDebugState("Pflanzt nach");
        return replant;
    }

    private static boolean isLog(AltoClef mod, BlockPos pos) {
        return LOGS.contains(Registries.BLOCK.getId(mod.getWorld().getBlockState(pos).getBlock()).getPath());
    }

    @Override
    protected String toDebugString() {
        return "Works on the tree farm";
    }
}
