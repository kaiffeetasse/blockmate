package adris.altoclef.mixins;

import gg.kai.body.decide.Lava;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * U4.5: Ueber Lava haelt ihn die Kante, als wuerde er schleichen. Beim Brueckenbau haengt er schleichend ueber dem
 * Rand; verwirft jemand den Weg, laesst Baritone alle Tasten los und er fiel hinein (run-34, Labortest U4.5).
 */
@Mixin(PlayerEntity.class)
public abstract class LavaLedgeMixin {
    @Inject(method = "clipAtLedge", at = @At("RETURN"), cancellable = true)
    private void holdAboveLava(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() || !((Object) this instanceof ClientPlayerEntity player) || !player.isOnGround()
                || player.hasStatusEffect(StatusEffects.FIRE_RESISTANCE)) return;
        Box next = player.getBoundingBox().offset(player.getVelocity().x, 0, player.getVelocity().z);
        int feet = BlockPos.ofFloored(player.getPos()).getY();
        int[] ground = new int[4];
        int[] lava = new int[4];
        for (int i = 0; i < 4; i++) {
            BlockPos corner = BlockPos.ofFloored((i & 1) == 0 ? next.minX : next.maxX - 1e-7, feet,
                    (i & 2) == 0 ? next.minZ : next.maxZ - 1e-7);
            ground[i] = lava[i] = Integer.MAX_VALUE;
            for (int depth = 1; corner.getY() - depth >= player.getWorld().getBottomY(); depth++) {
                BlockPos pos = corner.down(depth);
                if (player.getWorld().getFluidState(pos).isIn(FluidTags.LAVA)) lava[i] = depth;
                else if (!player.getWorld().getBlockState(pos).getCollisionShape(player.getWorld(), pos).isEmpty()) ground[i] = depth;
                else continue;
                break;
            }
        }
        if (Lava.keepOff(ground, lava)) cir.setReturnValue(true);
    }
}
