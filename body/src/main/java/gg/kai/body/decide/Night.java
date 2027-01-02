package gg.kai.body.decide;

/**
 * U9.1: Was tun, wenn die Nacht kommt - schlafen, einmauern oder unter der Erde weiterarbeiten?
 *
 * Fast alle Monster kommen nachts. Draussen ist er dann ohne Schutz verloren; unter der Erde stoert ihn
 * die Nacht nicht. Ein Bett beendet die Nacht ganz, sonst hilft eine Mauer aus Bloecken.
 */
public final class Night {
    /** Ab dieser Tageszeit (0..23999) wird es dunkel, dann spawnen Monster. */
    public static final int DUSK = 13000;
    /** Ab hier wird es wieder hell. */
    public static final int DAWN = 23000;

    public enum Choice { SLEEP, WALL_IN, KEEP_WORKING }

    private Night() {
    }

    /** Nacht oder Gewitter: dunkel genug fuer Monster (und zum Schlafen). */
    public static boolean isNight(long timeOfDay, boolean storm) {
        int time = (int) Math.floorMod(timeOfDay, 24000L);
        return storm || (time >= DUSK && time < DAWN);
    }

    /** U9: Ein Bett hilft nur in der Oberwelt; im Nether und im End explodiert es beim Schlafen. */
    public static boolean bedWorks(boolean overworld, boolean bed) {
        return overworld && bed;
    }

    /**
     * @param timeOfDay   Tageszeit, world.getTimeOfDay() % 24000
     * @param storm       Gewitter: auch mittags dunkel
     * @param underground er arbeitet unter der Erde, der Himmel ist nicht ueber ihm
     * @param bed         ein Bett steht in der Naehe oder er hat eines dabei
     * @param blocks      er hat Bloecke zum Einmauern
     */
    public static Choice choose(long timeOfDay, boolean storm, boolean underground, boolean bed, boolean blocks) {
        if (!isNight(timeOfDay, storm)) return Choice.KEEP_WORKING;
        if (bed) return Choice.SLEEP;
        if (underground) return Choice.KEEP_WORKING;
        // U9.5: Ein Gewitter am Tag kann laenger dauern als eine Nacht, dafuer mauert er sich nicht ein.
        if (blocks && isNight(timeOfDay, false)) return Choice.WALL_IN;
        return Choice.KEEP_WORKING;
    }

    /**
     * E7.1: Endermen gibt es in der Oberwelt nur nachts; wer sie gerade jagt, mauert sich nicht ein.
     *
     * @param nightHunt er jagt Endermen und einer ist da
     */
    public static Choice choose(long timeOfDay, boolean storm, boolean underground, boolean bed, boolean blocks,
                                boolean nightHunt) {
        if (nightHunt) return Choice.KEEP_WORKING;
        return choose(timeOfDay, storm, underground, bed, blocks);
    }
}
