package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.util.helpers.LookHelper;
import adris.altoclef.util.helpers.StorageHelper;
import adris.altoclef.util.slots.Slot;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Einen Block direkt am Spieler setzen, ohne dass er dafuer laeuft (U2.2 Mauer, U4.3 Loch zumachen). */
public final class Placement {
    private Placement() {
    }

    /** Einen Block aus der Hotbar an die Stelle setzen. false: kein Block, keine Flaeche zum Anklicken. */
    public static boolean placeAt(AltoClef mod, BlockPos pos) {
        Optional<Slot> slot = StorageHelper.getSlotWithThrowawayBlock(mod, true);
        if (slot.isEmpty()) return false;
        ItemStack stack = StorageHelper.getItemStackInSlot(slot.get());
        if (!(stack.getItem() instanceof BlockItem)) return false;
        Item item = stack.getItem();
        mod.getSlotHandler().forceEquipItem(new Item[]{item}, true);
        Direction side = null;
        for (Direction d : new Direction[]{Direction.DOWN, Direction.NORTH, Direction.SOUTH,
                Direction.WEST, Direction.EAST, Direction.UP}) {
            BlockPos neighbour = pos.offset(d);
            BlockState state = mod.getWorld().getBlockState(neighbour);
            if (state.isSolidBlock(mod.getWorld(), neighbour)) {
                side = d;
                break;
            }
        }
        if (side == null) return false;
        BlockPos neighbour = pos.offset(side);
        Vec3d hitPos = Vec3d.ofCenter(pos).add(side.getOffsetX() * 0.5, side.getOffsetY() * 0.5, side.getOffsetZ() * 0.5);
        LookHelper.lookAt(mod, hitPos);
        BlockHitResult hit = new BlockHitResult(hitPos, side.getOpposite(), neighbour, false);
        ActionResult result = mod.getController().interactBlock(mod.getPlayer(), Hand.MAIN_HAND, hit);
        if (result.shouldSwingHand()) mod.getPlayer().swingHand(Hand.MAIN_HAND);
        return true;
    }
}
