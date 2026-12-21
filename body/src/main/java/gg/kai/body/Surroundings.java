package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.util.helpers.WorldHelper;
import gg.kai.body.decide.Forest;
import gg.kai.body.decide.Homestead;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;

/** B25.3, B25.4: was es um ihn herum ohne Auftrag zu tun gibt. Liest nur geladene Bloecke. */
public final class Surroundings {
    private static final int RANGE = 20;
    private static final int HEIGHT = 4;
    static final Map<Block, Item> SEEDS = Map.of(Blocks.WHEAT, Items.WHEAT_SEEDS, Blocks.CARROTS, Items.CARROT,
            Blocks.POTATOES, Items.POTATO, Blocks.BEETROOTS, Items.BEETROOT_SEEDS);

    private Surroundings() {
    }

    static List<BlockPos> find(BlockPos around, int range, int height, Predicate<BlockPos> wanted) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.iterate(around.add(-range, -height, -range), around.add(range, height, range))) {
            if (wanted.test(pos)) found.add(pos.toImmutable());
        }
        found.sort((a, b) -> Double.compare(a.getSquaredDistance(around), b.getSquaredDistance(around)));
        return found;
    }

    private static boolean within(BlockPos pos, Vec3i chest) {
        return pos.getSquaredDistance(chest) <= Homestead.FIELD * Homestead.FIELD;
    }

    /** Reife Pflanzen bei dieser Truhe, die er ernten darf. */
    static List<BlockPos> ripe(AltoClef mod, BlockPos chest) {
        return find(chest, Homestead.FIELD, HEIGHT, pos -> {
            BlockState state = mod.getWorld().getBlockState(pos);
            return SEEDS.containsKey(state.getBlock()) && state.getBlock() instanceof CropBlock crop && crop.isMature(state)
                    && within(pos, chest) && BuildGuard.mayBreak(mod, pos);
        });
    }

    /** Leere Beete bei dieser Truhe, die Stelle ueber dem Ackerboden. */
    static List<BlockPos> bare(AltoClef mod, BlockPos chest) {
        return find(chest, Homestead.FIELD, HEIGHT, pos -> mod.getWorld().getBlockState(pos.down()).isOf(Blocks.FARMLAND)
                && WorldHelper.isAir(pos) && within(pos, chest) && BuildGuard.mayBreak(mod, pos));
    }

    /** Was auf den Beeten direkt daneben waechst. */
    static Item beside(ClientWorld world, BlockPos pos) {
        for (BlockPos near : BlockPos.iterate(pos.add(-1, 0, -1), pos.add(1, 0, 1))) {
            Item seed = SEEDS.get(world.getBlockState(near).getBlock());
            if (seed != null) return seed;
        }
        return null;
    }

    /** Alle Staemme eines Baums, von unten nach oben. Leer: kein Baum, den er faellen darf. */
    static List<BlockPos> tree(AltoClef mod, BlockPos stump) {
        ClientWorld world = mod.getWorld();
        Block log = world.getBlockState(stump).getBlock();
        String name = Registries.BLOCK.getId(log).getPath();
        if (!Forest.stump(name, Registries.BLOCK.getId(world.getBlockState(stump.down()).getBlock()).getPath())) return List.of();
        Set<BlockPos> logs = new HashSet<>(Set.of(stump)), leaves = new HashSet<>();
        Deque<BlockPos> open = new ArrayDeque<>(logs);
        boolean built = false;
        int top = stump.getY();
        while (!open.isEmpty() && logs.size() <= 24) {
            BlockPos at = open.poll();
            top = Math.max(top, at.getY());
            built |= !BuildGuard.mayBreak(mod, at);
            for (BlockPos near : BlockPos.iterate(at.add(-1, -1, -1), at.add(1, 1, 1))) {
                BlockState state = world.getBlockState(near);
                if (state.isOf(log) && logs.add(near.toImmutable())) open.add(near.toImmutable());
                if (state.getBlock() instanceof LeavesBlock && !state.get(LeavesBlock.PERSISTENT)) leaves.add(near.toImmutable());
            }
        }
        if (!open.isEmpty() || !Homestead.tree(true, top - stump.getY() + 1, leaves.size(), built)) return List.of();
        return logs.stream().sorted((a, b) -> Integer.compare(a.getY(), b.getY())).toList();
    }

    /** Die Stuempfe aller faellbaren Baeume bei dieser Truhe. */
    static List<BlockPos> trees(AltoClef mod, BlockPos chest) {
        return find(chest, Homestead.FIELD, HEIGHT, pos -> within(pos, chest) && !tree(mod, pos).isEmpty());
    }

    /** Darf die Ernte von hier in diese Truhe? Voll zaehlt als nein. */
    static boolean mayStore(AltoClef mod, BlockPos chest, List<BlockPos> work) {
        if (work.isEmpty() || !ChestGuard.isChest(mod.getWorld(), chest)) return false;
        if (mod.getItemStorage().getContainerAtPosition(chest).map(c -> c.isFull()).orElse(false)) return false;
        double distance = Math.sqrt(work.stream().mapToDouble(pos -> pos.getSquaredDistance(chest)).min().orElse(1e9));
        boolean ours = BuildGuard.isOwn(chest) || ChestGuard.isReleased(chest);
        return Homestead.mayStore(ours, !ChestGuard.mayOpen(mod, chest, true), distance);
    }

    public static Map<String, Object> look(AltoClef mod) {
        ClientWorld world = mod.getWorld();
        BlockPos here = mod.getPlayer().getBlockPos();
        Map<String, Object> seen = new LinkedHashMap<>();
        boolean chestOfOurs = false;
        for (BlockPos chest : find(here, RANGE, HEIGHT, pos -> ChestGuard.isChest(world, pos))) {
            chestOfOurs |= BuildGuard.isOwn(chest) || ChestGuard.isReleased(chest);
            if (!seen.containsKey("feld")) {
                List<BlockPos> ripe = ripe(mod, chest), bare = bare(mod, chest);
                List<BlockPos> field = new ArrayList<>(ripe);
                field.addAll(bare);
                if (mayStore(mod, chest, field)) {
                    seen.put("feld", Map.of("truhe", at(chest), "reif", ripe.size(), "leer", bare.size()));
                }
            }
            if (!seen.containsKey("baeume")) {
                List<BlockPos> trees = trees(mod, chest);
                if (Homestead.treeFarm(trees.size()) && mayStore(mod, chest, trees)) {
                    seen.put("baeume", Map.of("truhe", at(chest), "anzahl", trees.size()));
                }
            }
        }
        seen.put("eigene_truhe", chestOfOurs);
        seen.put("betten", find(here, RANGE, HEIGHT, pos -> {
            BlockState state = world.getBlockState(pos);
            return state.getBlock() instanceof BedBlock && state.get(BedBlock.PART) == BedPart.HEAD && !state.get(BedBlock.OCCUPIED);
        }).size());
        seen.put("stuempfe", Forester.open(world, mod.getPlayer().getPos()).keySet().stream()
                .filter(pos -> pos.isWithinDistance(here, RANGE)).count());
        return seen;
    }

    private static List<Integer> at(BlockPos pos) {
        return List.of(pos.getX(), pos.getY(), pos.getZ());
    }
}
