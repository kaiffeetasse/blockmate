package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.tasks.InteractWithBlockTask;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.util.helpers.StorageHelper;
import net.minecraft.block.AnvilBlock;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** B13.3: repariert einen kaputten Gegenstand am naechsten Amboss. */
public class RepairTask extends Task {
    private enum State { SEEK, INTERACT, RUN, DONE }

    private final Item item;
    private final String itemName;
    private State state = State.SEEK;
    private BlockPos anvil;
    private Task interact;
    private int ticks;
    private int stateTicks;
    private int phase;
    private int beforeDamage;
    private int resultCount;
    private int resultDamage;
    private boolean done;

    public RepairTask(Item item, String itemName) {
        this.item = item;
        this.itemName = itemName;
    }

    public String repairedItem() {
        return itemName;
    }

    public int repairedCount() {
        return resultCount;
    }

    public int beforeDamage() {
        return beforeDamage;
    }

    public int resultDamage() {
        return resultDamage;
    }

    public BlockPos resultPos() {
        return anvil;
    }

    private static Item materialFor(Item item) {
        String path = Registries.ITEM.getId(item).getPath();
        if (path.startsWith("iron_")) return Items.IRON_INGOT;
        if (path.startsWith("diamond_")) return Items.DIAMOND;
        if (path.startsWith("golden_")) return Items.GOLD_INGOT;
        if (path.startsWith("stone_")) return Items.COBBLESTONE;
        if (path.startsWith("wooden_")) return Items.OAK_PLANKS;
        if (path.startsWith("netherite_")) return Items.NETHERITE_INGOT;
        if (path.startsWith("leather_")) return Items.LEATHER;
        return null;
    }

    private BlockPos findAnvil(AltoClef mod) {
        BlockPos center = mod.getPlayer().getBlockPos();
        Vec3d from = mod.getPlayer().getPos();
        BlockPos best = null;
        double bestDist = Double.POSITIVE_INFINITY;
        for (int dx = -12; dx <= 12; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -12; dz <= 12; dz++) {
                    BlockPos pos = center.add(dx, dy, dz);
                    BlockState st = mod.getWorld().getBlockState(pos);
                    if (!(st.getBlock() instanceof AnvilBlock)) continue;
                    double d = new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5).squaredDistanceTo(from);
                    if (d < bestDist) {
                        bestDist = d;
                        best = pos.toImmutable();
                    }
                }
            }
        }
        return best;
    }

    private int findSlot(AnvilScreenHandler handler, Item what, int from) {
        for (int i = from; i < handler.slots.size(); i++) {
            if (handler.getSlot(i).getStack().isOf(what)) return i;
        }
        return -1;
    }

    private void click(AltoClef mod, AnvilScreenHandler handler, int slot, SlotActionType type) {
        mod.getController().clickSlot(handler.syncId, slot, 0, type, mod.getPlayer());
    }

    private int damagedInInventory(AnvilScreenHandler handler, int[] origin) {
        for (int i = 3; i < handler.slots.size(); i++) {
            ItemStack stack = handler.getSlot(i).getStack();
            if (stack.isOf(item) && stack.getDamage() < beforeDamage && stack.getDamage() >= 0) {
                if (stack.getDamage() > 0 || beforeDamage > 0) {
                    origin[0] = stack.getDamage();
                    return stack.getCount();
                }
            }
        }
        return 0;
    }

    private void close() {
        if (MinecraftClient.getInstance().player != null
                && MinecraftClient.getInstance().player.currentScreenHandler instanceof AnvilScreenHandler) {
            StorageHelper.closeScreen();
        }
    }

    @Override
    protected void onStart() {
        state = State.SEEK;
        anvil = null;
        interact = null;
        ticks = 0;
        stateTicks = 0;
        phase = 0;
        beforeDamage = 0;
        resultCount = 0;
        resultDamage = 0;
        done = false;
    }

    @Override
    protected Task onTick() {
        AltoClef mod = AltoClef.getInstance();
        if (state == State.DONE) return null;
        if (state == State.SEEK) {
            anvil = findAnvil(mod);
            if (anvil == null) {
                setDebugState("Suche Amboss");
                if (++ticks > 200) {
                    done = true;
                    state = State.DONE;
                }
                return null;
            }
            interact = new InteractWithBlockTask(anvil);
            state = State.INTERACT;
            stateTicks = 0;
            return null;
        }
        if (state == State.INTERACT) {
            if (mod.getPlayer().currentScreenHandler instanceof AnvilScreenHandler) {
                setDebugState("Repariere");
                state = State.RUN;
                phase = 0;
                stateTicks = 0;
                return null;
            }
            if (++stateTicks > 200) {
                done = true;
                state = State.DONE;
                return null;
            }
            return interact;
        }
        if (!(mod.getPlayer().currentScreenHandler instanceof AnvilScreenHandler handler)) {
            close();
            done = true;
            state = State.DONE;
            return null;
        }
        stateTicks++;
        switch (phase) {
            case 0 -> {
                if (stateTicks >= 5) {
                    Item material = materialFor(item);
                    int slot = -1;
                    for (int i = 3; i < handler.slots.size(); i++) {
                        ItemStack stack = handler.getSlot(i).getStack();
                        if (stack.isOf(item) && stack.getDamage() > 0) {
                            slot = i;
                            beforeDamage = stack.getDamage();
                            break;
                        }
                    }
                    if (slot < 0 || material == null) {
                        close();
                        done = true;
                        state = State.DONE;
                        return null;
                    }
                    click(mod, handler, slot, SlotActionType.PICKUP);
                    phase = 1;
                    stateTicks = 0;
                }
            }
            case 1 -> {
                if (stateTicks >= 3) {
                    click(mod, handler, 0, SlotActionType.PICKUP);
                    phase = 2;
                    stateTicks = 0;
                }
            }
            case 2 -> {
                if (stateTicks >= 3) {
                    int mat = findSlot(handler, materialFor(item), 3);
                    if (mat < 0) {
                        close();
                        done = true;
                        state = State.DONE;
                        return null;
                    }
                    click(mod, handler, mat, SlotActionType.PICKUP);
                    phase = 3;
                    stateTicks = 0;
                }
            }
            case 3 -> {
                if (stateTicks >= 3) {
                    click(mod, handler, 1, SlotActionType.PICKUP);
                    phase = 4;
                    stateTicks = 0;
                }
            }
            case 4 -> {
                if (stateTicks >= 10) {
                    ItemStack out = handler.getSlot(2).getStack();
                    if (!out.isEmpty() && out.isOf(item) && out.getDamage() < beforeDamage) {
                        click(mod, handler, 2, SlotActionType.QUICK_MOVE);
                        phase = 5;
                        stateTicks = 0;
                    } else if (stateTicks > 100) {
                        close();
                        done = true;
                        state = State.DONE;
                    }
                }
            }
            case 5 -> {
                if (stateTicks >= 5) {
                    if (!handler.getSlot(0).getStack().isEmpty()) click(mod, handler, 0, SlotActionType.QUICK_MOVE);
                    if (!handler.getSlot(1).getStack().isEmpty()) click(mod, handler, 1, SlotActionType.QUICK_MOVE);
                    phase = 6;
                    stateTicks = 0;
                }
            }
            case 6 -> {
                if (stateTicks >= 5) {
                    int[] foundDamage = {0};
                    int count = damagedInInventory(handler, foundDamage);
                    if (count > 0) {
                        resultCount = count;
                        resultDamage = foundDamage[0];
                    } else {
                        resultCount = 0;
                    }
                    close();
                    done = true;
                    state = State.DONE;
                }
            }
            default -> {
            }
        }
        return null;
    }

    @Override
    protected void onStop(Task interruptTask) {
        close();
    }

    @Override
    public boolean isFinished() {
        return done;
    }

    @Override
    protected boolean isEqual(Task other) {
        return other instanceof RepairTask task && task.item == item;
    }

    @Override
    protected String toDebugString() {
        return "Repair " + itemName;
    }
}
