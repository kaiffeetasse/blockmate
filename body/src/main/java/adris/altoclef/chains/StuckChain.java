package adris.altoclef.chains;

import adris.altoclef.AltoClef;
import adris.altoclef.Debug;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.tasksystem.TaskChain;
import adris.altoclef.tasksystem.TaskRunner;
import adris.altoclef.tasks.ResourceTask;
import adris.altoclef.tasks.movement.TimeoutWanderTask;
import gg.kai.body.BreakOutTask;
import gg.kai.body.DigUpTask;
import gg.kai.body.decide.Stuck;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * U7: Steckenbleiben erkennen und etwas anderes versuchen.
 *
 * Beobachtet den laufenden Auftrag: 60 s ohne einen Block Fortschritt und ohne
 * Aenderung an Block/Item (Stuck.java) gelten als steckengeblieben. Dann erst
 * denselben Auftrag auf einem anderen Weg versuchen (kurz schuetteln/punching),
 * beim zweiten Mal mit einem anderen Ziel (Wanderziel). Jeder Fortschritt setzt
 * Zaehler und Uhr zurueck.
 */
public class StuckChain extends SingleTaskChain {

    private static final float PRIORITY = 54;
    private static final long OVERRIDE_MS = 12_000L;
    /** U7.15: so weit weg, dass der naechste Block ein anderer ist. */
    private static final float AWAY = 40;
    private static final long AWAY_MS = 60_000L;
    private static final long DIG_UP_MS = 15 * 60_000L;
    private static final Item[] PICKAXES = {Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.GOLDEN_PICKAXE,
            Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE};

    private Task observedTask;
    private Vec3d anchorPos;
    private String anchorPrint = "";
    private String pendingPrint = "";
    private long pendingSinceMs;
    private long lastProgressMs;
    private int attempts;
    private long overrideUntil;
    /** U7.14: hoechster Stand ohne Spitzhacke unter der Erde und seit wann. */
    private double highest;
    private long highestSince;

    public StuckChain(TaskRunner runner) {
        super(runner);
    }

    /**
     * U7.2 (Mengen je Sorte): Mengen je Sorte, nicht Plaetze. In run-11 schob er zwoelf Minuten Gegenstaende zwischen Plaetzen und
     * Mauszeiger hin und her, und jede Verschiebung galt als Fortschritt.
     */
    private static String inventoryPrint(ClientPlayerEntity player) {
        PlayerInventory inv = player.getInventory();
        java.util.TreeMap<String, Integer> counts = new java.util.TreeMap<>();
        for (int i = 0; i < inv.size(); i++) add(counts, inv.getStack(i));
        if (player.currentScreenHandler != null) add(counts, player.currentScreenHandler.getCursorStack());
        return counts.toString();
    }

    private static void add(java.util.Map<String, Integer> counts, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return;
        counts.merge(Registries.ITEM.getId(stack.getItem()).toString(), stack.getCount(), Integer::sum);
    }

    private void anchor(Vec3d pos, String print, long now) {
        anchorPos = pos;
        anchorPrint = print;
        pendingPrint = "";
        lastProgressMs = now;
    }

    private boolean progressed(Vec3d pos, String print, long now) {
        if (anchorPos == null) return true;
        // U7.8: nur waagerechter Fortschritt zaehlt, Huepfen auf der Stelle nicht.
        double dist = Stuck.walked(pos.x - anchorPos.x, pos.y - anchorPos.y, pos.z - anchorPos.z);
        if (Stuck.progress(dist, 0)) return true;
        // U7.9: eine Inventaraenderung zaehlt erst, wenn sie kurz stehen bleibt. Run 21: ein Raw-Gold-Stueck
        // flackerte alle ~20 s rein und wieder raus, jede Flackerei galt als Fortschritt, die Kette schwieg.
        if (print.equals(anchorPrint)) {
            pendingPrint = "";
            return false;
        }
        if (!print.equals(pendingPrint)) {
            pendingPrint = print;
            pendingSinceMs = now;
            return false;
        }
        return Stuck.settled(print, anchorPrint, pendingPrint, now - pendingSinceMs);
    }

    /** U7.14: unabhaengig vom Steckenbleiben, denn in run-39 lief er im Kreis und galt nie als steckengeblieben. */
    private boolean digsUp(AltoClef mod, Task task, long now) {
        boolean has = mod.getItemStorage().hasItem(PICKAXES);
        boolean underground = DigUpTask.underground(mod);
        double y = mod.getPlayer().getY();
        if (has || !underground || highestSince == 0 || y >= highest + 2) {
            highest = y;
            highestSince = now;
        }
        boolean wants = task.thisOrChildSatisfies(t -> t instanceof ResourceTask r && r.collects(PICKAXES));
        return Stuck.digUp(wants, has, underground, now - highestSince);
    }

    @Override
    public float getPriority() {
        if (!AltoClef.inGame()) return Float.NEGATIVE_INFINITY;
        AltoClef mod = AltoClef.getInstance();
        ClientPlayerEntity player = mod.getPlayer();
        if (player == null) return Float.NEGATIVE_INFINITY;
        long now = System.currentTimeMillis();

        if (mainTask != null && !(mainTask.isFinished() || now >= overrideUntil)) {
            return PRIORITY;
        }
        if (mainTask != null) {
            // Ueberbrueckung beenden: Fortschritt waehrenddessen zaehlt.
            setTask(null);
            Vec3d pos = player.getPos();
            String print = inventoryPrint(player);
            boolean moved = progressed(pos, print, now);
            if (moved) attempts = 0;
            anchor(pos, print, now);
            // U7.6: nichts geschafft -> nach kurzer Frist mit anderem Ziel weiter, nicht wieder die volle Frist.
            lastProgressMs = now - (Stuck.LIMIT_MS - Stuck.waitAfterAttempt(moved));
        }

        UserTaskChain user = mod.getUserTaskChain();
        if (player.isSleeping() || !user.isActive() || user.isRunningIdleTask() || user.getCurrentTask() == null) {
            observedTask = null;
            anchorPos = null;
            attempts = 0;
            return Float.NEGATIVE_INFINITY;
        }
        // U9.2: Fuehrt eine andere Kette den Spieler (Nachtmauer, Rueckzug ...), heisst Stillstehen nicht
        // steckengeblieben - sonst reisst StuckChain die Mauer nach 60 s wieder auf, mitten in der Nacht.
        TaskChain current = mod.getTaskRunner().getCurrentTaskChain();
        if (current != null && current != user && current != this) {
            observedTask = null;
            anchorPos = null;
            attempts = 0;
            return Float.NEGATIVE_INFINITY;
        }
        Task task = user.getCurrentTask();
        if (digsUp(mod, task, now)) {
            Debug.logMessage("[stuck] keine Spitzhacke, kein Weg nach oben - graebt sich von Hand hoch");
            setTask(new DigUpTask());
            overrideUntil = now + DIG_UP_MS;
            highestSince = 0;
            return PRIORITY;
        }
        Vec3d pos = player.getPos();
        String print = inventoryPrint(player);
        if (task != observedTask || anchorPos == null) {
            observedTask = task;
            attempts = 0;
            anchor(pos, print, now);
            return Float.NEGATIVE_INFINITY;
        }
        if (progressed(pos, print, now)) {
            attempts = 0;
            anchor(pos, print, now);
            return Float.NEGATIVE_INFINITY;
        }

        long still = now - lastProgressMs;
        int decision = Stuck.next(still, attempts);
        if (decision == Stuck.KEEP) return Float.NEGATIVE_INFINITY;

        attempts++;
        if (decision == Stuck.OTHER_PATH) {
            Debug.logMessage("[stuck] " + (still / 1000) + " s ohne Fortschritt - anderer Weg");
            setTask(new BreakOutTask(attempts - 1));
        } else {
            Debug.logMessage("[stuck] " + (still / 1000) + " s ohne Fortschritt - anderes Ziel");
            // U7.15 (run-40): im Freien gibt es nichts auszubrechen, dann hilft nur ein anderer Ort. Nicht im End: dort
            // ist ringsum Leere, und auf den Drachen zu warten ist kein Steckenbleiben.
            if (!BreakOutTask.possible(mod) && player.getWorld().getRegistryKey() != World.END) {
                Debug.logMessage("[stuck] nichts zum Ausbrechen - geht woanders hin");
                setTask(new TimeoutWanderTask(AWAY));
                overrideUntil = now + AWAY_MS;
                anchor(pos, print, now);
                return PRIORITY;
            }
            setTask(new BreakOutTask(attempts - 1));
        }
        overrideUntil = now + OVERRIDE_MS;
        anchor(pos, print, now);
        return PRIORITY;
    }

    @Override
    public boolean isActive() {
        return true;
    }

    @Override
    protected void onTaskFinish(AltoClef mod) {
        // Beendete Ueberbrueckung wird in getPriority abgeraeumt.
    }

    @Override
    public String getName() {
        return "Stuck";
    }
}
