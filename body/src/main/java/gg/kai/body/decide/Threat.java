package gg.kai.body.decide;

/** U3: erst wehren, essen oder fliehen? */
public final class Threat {
    public static final double CLOSE = 6;

    public enum Action { FIGHT, FLEE, EAT, NONE }

    private Threat() {
    }

    /** @param enemyClose ein Gegner ist nah genug fuer einen Nahkampf */
    public static Action choose(boolean enemyClose, boolean wantsToEat, float health, boolean hasWeapon) {
        return choose(enemyClose, wantsToEat, health, hasWeapon, 0);
    }

    /** Ein Bissen dauert 1,6 s. Wer 3 s nicht getroffen wurde, isst zuerst (U8.4). */
    public static final double QUIET = 3.0;

    /** @param quietSeconds Sekunden seit dem letzten Schaden */
    public static Action choose(boolean enemyClose, boolean wantsToEat, float health, boolean hasWeapon, double quietSeconds) {
        if (enemyClose && wantsToEat && quietSeconds >= QUIET) return Action.EAT;
        if (!enemyClose) return wantsToEat ? Action.EAT : Action.NONE;
        if (health <= 6 || !hasWeapon) return Action.FLEE;
        return Action.FIGHT;
    }
}
