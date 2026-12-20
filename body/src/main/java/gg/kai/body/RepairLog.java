package gg.kai.body;

import net.minecraft.util.math.BlockPos;

/** B13.3: was der letzte Reparatur-Befehl wirklich repariert hat. */
public final class RepairLog {
    private static volatile String item;
    private static volatile int count;
    private static volatile int before;
    private static volatile int damage;
    private static volatile BlockPos pos;

    private RepairLog() {
    }

    public static void record(String what, int amount, int oldDamage, int newDamage, BlockPos where) {
        item = what;
        count = amount;
        before = oldDamage;
        damage = newDamage;
        pos = where == null ? null : where.toImmutable();
    }

    public static String item() {
        return item;
    }

    public static int count() {
        return count;
    }

    public static int before() {
        return before;
    }

    public static int damage() {
        return damage;
    }

    public static BlockPos pos() {
        return pos;
    }
}
