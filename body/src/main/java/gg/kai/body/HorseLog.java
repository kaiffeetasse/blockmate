package gg.kai.body;

import net.minecraft.util.math.BlockPos;

/** B2.7: wo das Pferd stand, auf das der letzte Befehl aufgestiegen ist. */
public final class HorseLog {
    private static volatile BlockPos pos;

    private HorseLog() {
    }

    public static void record(BlockPos where) {
        if (where != null) pos = where.toImmutable();
    }

    public static BlockPos pos() {
        return pos;
    }
}
