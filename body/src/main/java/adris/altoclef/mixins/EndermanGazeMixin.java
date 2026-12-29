package adris.altoclef.mixins;

import com.mojang.authlib.GameProfile;
import gg.kai.body.decide.Gaze;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * U13.2: die eine Stelle fuer den Blick, der an den Server geht, egal wer gedreht hat (LookHelper, Baritone, Tasks).
 * Vor dem Senden den Pitch an ruhigen Endermen vorbei, danach zurueck: Klicks und Raycasts hier sehen nichts davon.
 * Der Einhaengepunkt liegt hinter Baritones Drehung (nach super.tick) und deckt auch das Reiten ab.
 * PlayerInteractItemC2SPacket (Eimer, Bogen, Perle) behaelt absichtlich den genauen Blick: der naechste Tick
 * ueberschreibt ihn, bevor der Enderman nach seiner Anlaufzeit wuetend wird.
 * shortcut: ein gespannter Bogen und eine senkrechte Blickrichtung beim Setzen (Kolben) folgen dem verschobenen Pitch;
 * erst aendern, wenn ein Schuss oder Block deswegen daneben geht.
 */
@Mixin(ClientPlayerEntity.class)
public abstract class EndermanGazeMixin extends AbstractClientPlayerEntity {
    @Shadow
    private float lastPitch;
    @Unique
    private float gazeWanted = Float.NaN;
    @Unique
    private float gazeYawBefore;

    private EndermanGazeMixin(ClientWorld world, GameProfile profile) {
        super(world, profile);
    }

    @Inject(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;hasVehicle()Z"))
    private void lookPastEndermen(CallbackInfo ci) {
        float yawBefore = gazeYawBefore;
        gazeYawBefore = getYaw();
        if (getEquippedStack(EquipmentSlot.HEAD).isOf(Items.CARVED_PUMPKIN)) return;
        Vec3d eyes = getEyePos();
        List<Gaze.Head> heads = new ArrayList<>();
        for (Entity entity : ((ClientWorld) getWorld()).getEntities()) {
            // Wer schon wuetend ist, wird wie bisher bekaempft. Zuschlagen braucht ohnehin keinen Blick.
            if (entity instanceof EndermanEntity enderman && enderman.isAlive() && !enderman.isAngry()
                    && enderman.squaredDistanceTo(this) < 70 * 70) {
                Vec3d head = enderman.getEyePos().subtract(eyes);
                heads.add(new Gaze.Head(head.x, head.y, head.z));
            }
        }
        if (heads.isEmpty()) return;
        gazeWanted = getPitch();
        setPitch(Gaze.pitch(heads.toArray(Gaze.Head[]::new), new float[]{getYaw(), yawBefore}, gazeWanted));
        lastPitch = Float.NaN; // immer mitschicken: auch ein Eimer- oder Handpaket hat die Serverblickrichtung gedreht
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void lookBack(CallbackInfo ci) {
        if (Float.isNaN(gazeWanted)) return;
        setPitch(gazeWanted);
        gazeWanted = Float.NaN;
    }
}
