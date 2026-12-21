package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.eventbus.EventBus;
import adris.altoclef.eventbus.events.BlockBrokenEvent;
import gg.kai.body.decide.Forest;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import net.minecraft.block.LeavesBlock;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** B4: merkt sich jeden Baumstumpf, den der Bot faellt. Dort pflanzt er spaeter nach. */
public final class Forester {
    /** Weiter weg laeuft er fuer einen Setzling nicht zurueck. */
    private static final double RANGE = 128;
    /** Groesser ist kein Baum mehr. Ein Riesenbaum hat bis zu 30 Staemme ueber dem Stumpf. */
    private static final int REST = 40;
    /** So hoch kann die Luecke ueber dem Stumpf sein: er reicht vom Boden 6 Bloecke hoch. */
    private static final int GAP = 7;
    private static final Map<BlockPos, Stump> STUMPS = new ConcurrentHashMap<>();

    private record Stump(Item sapling, RegistryKey<World> dimension) {
    }

    private Forester() {
    }

    public static void watch() {
        EventBus.subscribe(BlockBrokenEvent.class, evt -> {
            if (!AltoClef.inGame() || evt.player != AltoClef.getInstance().getPlayer()) return;
            World world = evt.player.getWorld();
            String log = Registries.BLOCK.getId(evt.blockState.getBlock()).getPath();
            String below = Registries.BLOCK.getId(world.getBlockState(evt.blockPos.down()).getBlock()).getPath();
            if (Forest.stump(log, below)) {
                Item sapling = Registries.ITEM.get(Identifier.ofVanilla(Forest.sapling(log)));
                STUMPS.put(evt.blockPos.toImmutable(), new Stump(sapling, world.getRegistryKey()));
            }
        });
    }

    /**
     * Regel 20.12.2026: ein angefangener Baum wird ganz gefaellt. Was ueber diesem Stumpf noch haengt, von unten nach oben.
     * Leer: nichts, oder mehr als ein Baum (dann ist es gebaut und bleibt).
     */
    public static List<BlockPos> rest(World world, BlockPos stump) {
        Set<BlockPos> logs = new HashSet<>();
        Deque<BlockPos> open = new ArrayDeque<>();
        // Die unteren Staemme fehlen oft schon: was er vom Boden erreichte, hat er zuerst geschlagen.
        for (BlockPos near : BlockPos.iterate(stump.add(-1, 1, -1), stump.add(1, GAP, 1))) {
            if (world.getBlockState(near).isIn(BlockTags.LOGS) && logs.add(near.toImmutable())) open.add(near.toImmutable());
        }
        while (!open.isEmpty()) {
            if (logs.size() > REST) return List.of();
            BlockPos at = open.poll();
            for (BlockPos near : BlockPos.iterate(at.add(-1, -1, -1), at.add(1, 1, 1))) {
                if (near.getY() > stump.getY() && world.getBlockState(near).isIn(BlockTags.LOGS)
                        && logs.add(near.toImmutable())) open.add(near.toImmutable());
            }
        }
        return logs.stream().sorted(Comparator.comparingInt(BlockPos::getY)).toList();
    }

    /**
     * B4.5: der naechste Stamm desselben Baums, von unten nach oben. null: der Baum ist fertig.
     * Verbunden heisst: einer der 26 Nachbarn ist auch ein Stamm. Mehr als REST Staemme: kein Baum, sondern ein Bau.
     */
    public static BlockPos next(World world, BlockPos cut, java.util.function.Predicate<BlockPos> usable) {
        Set<BlockPos> logs = new HashSet<>();
        Deque<BlockPos> open = new ArrayDeque<>();
        open.add(cut.toImmutable());
        // Der Stamm selbst zaehlt mit: steht er noch, ist er der naechste. Sonst sprang er nach oben und liess ihn stehen.
        Set<BlockPos> seen = new HashSet<>();
        while (!open.isEmpty()) {
            BlockPos at = open.poll();
            for (BlockPos near : BlockPos.iterate(at.add(-1, -1, -1), at.add(1, 1, 1))) {
                BlockPos pos = near.toImmutable();
                if (!seen.add(pos) || !world.getBlockState(pos).isIn(BlockTags.LOGS)) continue;
                logs.add(pos);
                if (logs.size() > REST) return null;
                open.add(pos);
            }
        }
        return logs.stream().filter(usable)
                .min(Comparator.<BlockPos>comparingInt(BlockPos::getY).thenComparingDouble(p -> p.getSquaredDistance(cut)))
                .orElse(null);
    }

    /** Laub, auf dem etwas Heruntergefallenes oben in einer Krone liegt. null: es liegt erreichbar. Von unten gebrochen faellt es. */
    public static BlockPos crown(ItemEntity drop) {
        if (drop.getY() < AltoClef.getInstance().getPlayer().getY() + 1.5) return null;
        Box box = drop.getBoundingBox();
        for (double x : new double[]{box.minX, box.maxX}) {
            for (double z : new double[]{box.minZ, box.maxZ}) {
                BlockPos below = BlockPos.ofFloored(x, box.minY - 0.1, z);
                if (drop.getWorld().getBlockState(below).getBlock() instanceof LeavesBlock) return below;
            }
        }
        return null;
    }

    /**
     * Was hier in der Naehe noch fehlt. Wo schon ein Setzling oder ein Baum steht, oder sonst etwas, ist erledigt.
     */
    public static Map<BlockPos, Item> open(World world, Vec3d near) {
        STUMPS.entrySet().removeIf(e -> e.getValue().dimension() == world.getRegistryKey()
                && (!world.getBlockState(e.getKey()).isReplaceable() || world.getBlockState(e.getKey()).isIn(BlockTags.SAPLINGS)));
        return STUMPS.entrySet().stream()
                .filter(e -> e.getValue().dimension() == world.getRegistryKey()
                        && e.getKey().toCenterPos().squaredDistanceTo(near) < RANGE * RANGE)
                .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().sapling()));
    }
}
