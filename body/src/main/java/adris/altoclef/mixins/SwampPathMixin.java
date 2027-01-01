package adris.altoclef.mixins;

import baritone.pathing.movement.MovementHelper;
import baritone.pathing.precompute.Ternary;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * U7.15 (run-40): Schlamm ist etwas niedriger als ein voller Block, und Baritone kennt nur fuer Seelensand, Acker und
 * Wege eine Ausnahme. Schlamm galt als kein Boden, im Mangrovensumpf fand er deshalb nirgendwohin einen Weg.
 * Und Blaetter oder Wurzeln, die im Wasser stehen, hielt es fuer reines Wasser: er schwamm endlos dagegen.
 */
@Mixin(value = MovementHelper.class, remap = false)
public interface SwampPathMixin {
    @Inject(method = "canWalkOnBlockState", at = @At("HEAD"), cancellable = true)
    private static void mudIsGround(BlockState state, CallbackInfoReturnable<Ternary> cir) {
        if (state.isOf(Blocks.MUD)) cir.setReturnValue(Ternary.YES);
    }

    @Inject(method = "canWalkThroughBlockState", at = @At("HEAD"), cancellable = true)
    private static void waterloggedIsSolid(BlockState state, CallbackInfoReturnable<Ternary> cir) {
        if (!state.getFluidState().isEmpty() && MovementHelper.isBlockNormalCube(state)) cir.setReturnValue(Ternary.NO);
    }
}
