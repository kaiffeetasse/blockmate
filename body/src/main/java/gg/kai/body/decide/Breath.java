package gg.kai.body.decide;

/**
 * E10.5: Im Drachenatem muss die Flucht Baritones eigenes Ziel setzen duerfen.
 *
 * Run 23 (End, DragonPhase 5): der Bot stand 10 s im Atem, verlor 4 Leben je Treffer (20 → 0) und bewegte sich
 * dabei nur 5 Bloecke; im Client-Log kein einziger Baritone-A*-Eintrag in dieser Zeit. Der Rail-Task
 * (KillEnderDragonTask) hatte vorher ein Ziel gesetzt, das er nicht erreichen kann (Brunnenplatz drei Bloecke
 * unter der Oberflaeche). Baritones CustomGoalProcess bleibt dann "aktiv" (State GOAL_SET), und
 * CustomBaritoneGoalTask setzt sein eigenes Ziel nur, wenn der Prozess NICHT aktiv ist - der Fluchttask lief
 * also, hat aber nie ein Ziel gesetzt.
 */
public final class Breath {
    /** So oft darf das Fluchtziel neu gerechnet werden, waehrend der Atem wieder auf ihm steht (ms). */
    public static final long UPDATE_MS = 1_000L;

    private Breath() {
    }

    /** Ziel neu rechnen: erreicht, oder wieder im Atem und die letzte Rechnung ist UPDATE_MS her. */
    public static boolean refreshGoal(boolean goalDone, boolean touchingBreath, long sinceLastMs) {
        return goalDone || (touchingBreath && sinceLastMs >= UPDATE_MS);
    }

    /** Ein Ziel im Baritone-Prozess, das nicht unser eigenes ist, blockiert den Fluchttask: wegwerfen. */
    public static boolean foreignGoal(boolean processActive, boolean ours) {
        return processActive && !ours;
    }

    /** E10.7: Lohnt sich das Graben auf der Flucht? Haerte 50 (Obsidian) dauert mit der Diamantspitzhacke 9 s. */
    public static boolean diggable(float hardness) {
        return hardness <= 5;
    }

    /** E10.7: Im Atem und seit der letzten Rechnung keinen Block weit gekommen: der Weg passt nicht mehr zum Ort. */
    public static boolean stalled(boolean touchingBreath, double movedBlocks) {
        return touchingBreath && movedBlocks < 1;
    }
}
