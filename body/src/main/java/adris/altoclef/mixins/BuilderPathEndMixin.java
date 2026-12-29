package adris.altoclef.mixins;

import baritone.Baritone;
import baritone.pathing.path.PathExecutor;
import baritone.process.BuilderProcess;
import baritone.utils.BaritoneProcessHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Am letzten Punkt eines Wegs gibt es keinen Schritt mehr, finished() ist aber noch false: Baritone griff daneben und
 * das Spiel stuerzte ab (voller Lauf, 30.12.2026, nach 28 min). Bauen und Abbauen prueft B19.4.
 */
@Mixin(value = BuilderProcess.class, remap = false)
public abstract class BuilderPathEndMixin extends BaritoneProcessHelper {
    private BuilderPathEndMixin(Baritone baritone) {
        super(baritone);
    }

    @Inject(method = "updateMovement", at = @At("HEAD"), cancellable = true)
    private void noStepLeft(CallbackInfo ci) {
        PathExecutor current = baritone.getPathingBehavior().getCurrent();
        if (current != null && current.getPosition() >= current.getPath().movements().size()) ci.cancel();
    }
}
