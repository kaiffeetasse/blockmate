package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.tasks.misc.EquipArmorTask;
import adris.altoclef.tasks.speedrun.beatgame.BeatMinecraftTask;
import adris.altoclef.tasksystem.Task;
import gg.kai.body.decide.DeathRun;
import gg.kai.body.decide.Respawn;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * U5: spielt das Spiel durch und faengt nach einem Tod von vorn an.
 *
 * Nach einem Tod bleibt der Fortschritt des BeatMinecraftTask stehen (gefunden: Festung, Biome, Stand der
 * Staebe) und mit leerer Hand tut keiner seiner Schritte etwas: in Run 13 stand er 10 Minuten am Spawn.
 * Deshalb wird der Task nach dem Respawn durch einen neuen ersetzt. Vorher laeuft er zur Todesstelle
 * zurueck und zieht an, was er wieder findet, wenn sich der Weg lohnt (U5.1, U5.2).
 */
public final class PlayThroughTask extends Task {
    private static final Item[] VALUABLE = {
            Items.DIAMOND_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_SWORD, Items.IRON_SWORD,
            Items.DIAMOND_AXE, Items.IRON_AXE, Items.DIAMOND_SHOVEL, Items.IRON_SHOVEL,
            Items.DIAMOND, Items.IRON_INGOT, Items.BLAZE_ROD, Items.BLAZE_POWDER, Items.ENDER_EYE,
            Items.ENDER_PEARL, Items.OBSIDIAN};
    private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int BACK_TICKS = 1800;   // 90 s zur Todesstelle
    private static final int WEAR_TICKS = 120;    // 6 s anziehen

    private enum Stage { PLAY, BACK, WEAR }

    private final AltoClef mod;
    private final Respawn respawn = new Respawn();
    private Task inner;
    private Stage stage = Stage.PLAY;
    private int stageTicks;

    private ClientPlayerEntity lastBody;
    private BlockPos lastAlivePos;
    private RegistryKey<World> lastAliveDim;
    private boolean valuable;
    private List<Item> armorLost = List.of();

    public PlayThroughTask(AltoClef mod) {
        this.mod = mod;
    }

    @Override
    protected void onStart() {
        // Laeuft nach jeder Unterbrechung neu (Abwehr, Essen): was er gerade tut, bleibt (U5.5).
        if (inner == null) inner = new BeatMinecraftTask(mod);
    }

    @Override
    protected Task onTick() {
        if (!AltoClef.inGame() || mod.getPlayer() == null) {
            return null;
        }
        ClientPlayerEntity player = mod.getPlayer();
        boolean dead = player.isDead() || player.getHealth() <= 0f;
        // U5.4: Starb er, waehrend eine andere Kette steuerte (Lava), lief hier kein Tick. Der Respawn gibt ihm einen
        // neuen Koerper, der alte bleibt tot.
        if (lastBody != null && lastBody != player && lastBody.isDead()) {
            respawn.revived(true);
        }
        lastBody = player;
        // Zuerst die Meldung, danach erst den Schnappschuss erneuern: im Tick des Respawns steht er schon
        // am Spawn mit leerer Tasche, und der Tod waere vergessen.
        if (respawn.revived(dead)) {
            boolean sameDimension = lastAliveDim != null && lastAliveDim.equals(player.getWorld().getRegistryKey());
            double distance = lastAlivePos == null ? Double.MAX_VALUE
                    : Math.sqrt(lastAlivePos.getSquaredDistance(player.getBlockPos()));
            if (lastAlivePos != null && DeathRun.worthIt(sameDimension, distance, valuable)) {
                stage = Stage.BACK;
                stageTicks = 0;
                inner = new BackForItemsTask(lastAlivePos);
                setDebugState("Back to the death spot for the items");
            } else {
                stage = Stage.PLAY;
                inner = new BeatMinecraftTask(mod);
                setDebugState("Starting over after dying");
            }
            return null;   // der alte Task wird in diesem Tick beendet
        }
        if (!dead) {
            lastAlivePos = player.getBlockPos();
            lastAliveDim = player.getWorld().getRegistryKey();
            armorLost = armorOf(player);
            valuable = !armorLost.isEmpty() || mod.getItemStorage().hasItem(VALUABLE);
        }
        if (inner == null) {
            stage = Stage.PLAY;
            inner = new BeatMinecraftTask(mod);
        }
        stageTicks++;
        if (stage == Stage.BACK) {
            if (inner.isFinished()) {
                stageTicks = 0;
                if (armorLost.isEmpty()) {
                    stage = Stage.PLAY;
                    inner = new BeatMinecraftTask(mod);
                } else {
                    stage = Stage.WEAR;
                    inner = new EquipArmorTask(armorLost.toArray(new Item[0]));
                }
            } else if (stageTicks > BACK_TICKS) {
                stage = Stage.PLAY;
                stageTicks = 0;
                inner = new BeatMinecraftTask(mod);
            }
        } else if (stage == Stage.WEAR && (inner.isFinished() || stageTicks > WEAR_TICKS)) {
            stage = Stage.PLAY;
            stageTicks = 0;
            inner = new BeatMinecraftTask(mod);
        }
        return inner;
    }

    private static List<Item> armorOf(ClientPlayerEntity player) {
        Set<Item> found = new LinkedHashSet<>();
        for (int i = 0; i < player.getInventory().size(); i++) {
            addArmor(found, player.getInventory().getStack(i));
        }
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            addArmor(found, player.getEquippedStack(slot));
        }
        return new ArrayList<>(found);
    }

    private static void addArmor(Set<Item> found, ItemStack stack) {
        if (!stack.isEmpty() && stack.getItem() instanceof ArmorItem) {
            found.add(stack.getItem());
        }
    }

    @Override
    protected void onStop(Task interruptTask) {
    }

    @Override
    public boolean isFinished() {
        return stage == Stage.PLAY && inner instanceof BeatMinecraftTask beat && beat.isFinished();
    }

    @Override
    protected boolean isEqual(Task other) {
        return other instanceof PlayThroughTask;
    }

    @Override
    protected String toDebugString() {
        return "Playing through (starts over after death)";
    }
}
