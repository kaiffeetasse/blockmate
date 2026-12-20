package gg.kai.body;

import net.minecraft.util.math.BlockPos;

/** B2.6: wo das Boot stand, in das der letzte Befehl eingestiegen ist. */
public final class BoatLog {
    private static volatile BlockPos pos;

    private BoatLog() {
    }

    public static void record(BlockPos where) {
        if (where != null) pos = where.toImmutable();
    }

    public static BlockPos pos() {
        return pos;
    }
}
