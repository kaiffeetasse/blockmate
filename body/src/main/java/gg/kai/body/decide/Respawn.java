package gg.kai.body.decide;

/** Meldet genau einmal, wenn er nach einem Tod wieder am Leben ist. */
public final class Respawn {
    private boolean down;

    /** @param dead der Spieler ist gerade tot (Health 0 oder isDead) */
    public boolean revived(boolean dead) {
        if (dead) {
            down = true;
            return false;
        }
        if (!down) {
            return false;
        }
        down = false;
        return true;
    }
}
