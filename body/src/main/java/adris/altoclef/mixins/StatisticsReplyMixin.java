package adris.altoclef.mixins;

import adris.altoclef.AltoClef;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.StatisticsS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


/** U7.10: die Antwort auf die Anfrage beim Ankommen. */
@Mixin(ClientPlayNetworkHandler.class)
public final class StatisticsReplyMixin {
    // TAIL: am HEAD liefe es auch im Netz-Thread, vor den frueher empfangenen Paketen.
    @Inject(
            method = "onStatistics",
            at = @At("TAIL")
    )
    private void onStatistics(StatisticsS2CPacket packet, CallbackInfo ci) {
        AltoClef.getInstance().getUserTaskChain().onStatistics();
    }
}
