package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.tasks.InteractWithBlockTask;
import adris.altoclef.tasks.construction.DestroyBlockTask;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.util.ItemTarget;
import gg.kai.body.decide.Homestead;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** B25.3: ein Feld neben einer Truhe bewirtschaften. Reifes ernten, jedes Beet wieder mit demselben bepflanzen. */
public class TendFieldTask extends ChoreTask {
    private static final List<Item> SEEDS = List.of(Items.WHEAT_SEEDS, Items.CARROT, Items.POTATO, Items.BEETROOT_SEEDS);
    private final Map<BlockPos, Item> stood = new HashMap<>();
    private boolean harvested;

    public TendFieldTask(BlockPos chest) {
        super(chest);
    }

    @Override
    protected List<Item> harvest() {
        return List.of(Items.WHEAT, Items.WHEAT_SEEDS, Items.CARROT, Items.POTATO, Items.BEETROOT, Items.BEETROOT_SEEDS);
    }

    @Override
    protected Task work(AltoClef mod) {
        if (!harvested) {
            for (BlockPos pos : Surroundings.ripe(mod, chest)) {
                if (!stillTrying(pos)) continue;
                stood.put(pos, Surroundings.SEEDS.get(mod.getWorld().getBlockState(pos).getBlock()));
                setDebugState("Erntet bei " + pos.toShortString());
                return new DestroyBlockTask(pos);
            }
            Task pickup = pickup(mod);
            if (pickup != null) return pickup;
            harvested = true;
            count = (int) stood.keySet().stream().filter(pos -> mod.getWorld().getBlockState(pos).isAir()).count();
            freshStart();
        }
        List<String> carried = SEEDS.stream().filter(seed -> mod.getItemStorage().hasItem(seed)).map(TendFieldTask::id).toList();
        for (BlockPos pos : Surroundings.bare(mod, chest)) {
            String seed = Homestead.sow(id(stood.get(pos)), id(Surroundings.beside(mod.getWorld(), pos)), carried);
            if (seed == null || !stillTrying(pos)) continue;
            setDebugState("Saet " + seed + " bei " + pos.toShortString());
            Item item = Registries.ITEM.get(Identifier.ofVanilla(seed));
            return new InteractWithBlockTask(new ItemTarget(item, 1), Direction.UP, pos.down(), true);
        }
        return null;
    }

    private static String id(Item item) {
        return item == null ? null : Registries.ITEM.getId(item).getPath();
    }

    @Override
    protected String toDebugString() {
        return "Tends the field";
    }
}
