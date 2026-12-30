package gg.kai.body.decide;

/**
 * U4.1: Ein Fluchtweg laeuft nie ueber Lava und nie an ihr entlang.
 * Tod 2 in Lauf 1, alle Eyes of Ender verloren. Wer auf einen Platz tritt, der nur aus Luft
 * ueber Lava besteht, oder am Rand einer Lavaquelle entlanglaeuft, rutscht hinein.
 * Labor: U4.2 (Insel in einem Lavasee), U4.3 (Block neben Lava abbauen).
 */
public final class Lava {
    /** Fester, begehbarer Boden. */
    public static final int SOLID = 0;
    /** Lava: kein Boden, und wer daneben steht, rutscht hinein. */
    public static final int LAVA = 1;
    /** Luft, Wasser oder Abgrund: hier kann man nicht stehen. */
    public static final int HOLE = 2;
    /** Keine der Richtungen ist sicher. */
    public static final int NONE = -1;
    /** So viele Schritte muss eine Fluchtrichtung mindestens weit sein. */
    public static final int LOOK = 3;

    private Lava() {
    }

    /** Begehbar ist nur fester Boden. "Air" ueber Lava ist kein Platz. */
    public static boolean standable(int block) {
        return block == SOLID;
    }

    /**
     * @param ground     Boden unter den Schritten der Flucht
     * @param besideLava links oder rechts neben dem jeweiligen Schritt liegt Lava
     */
    public static boolean safe(int[] ground, boolean[] besideLava) {
        if (ground == null || besideLava == null || ground.length == 0 || ground.length != besideLava.length) {
            return false;
        }
        for (int i = 0; i < ground.length; i++) {
            if (!standable(ground[i]) || besideLava[i]) return false;
        }
        return true;
    }

    /**
     * U4.3: Abbauen neben Lava oeffnet die Wand zur Lava. Wer zuschuetten kann, darf ran, sonst nicht.
     * Run 28: er brach beim Graben eine Wand zu einer Lavaquelle, die Lava lief in den Gang, 20 -> 0 in 20 s.
     *
     * @param lavaNextTo an einer Flaeche des Blocks liegt Lava
     * @param sealBlock  ein Block zum Zuschuetten im Gepaeck
     */
    public static boolean mayDig(boolean lavaNextTo, boolean sealBlock) {
        return !lavaNextTo || sealBlock;
    }

    /**
     * U4.2: Weglaufen ist nur ein Weg, wenn {@link #pick} eine sichere Richtung findet. Auf einer Insel in
     * einem Lavasee gibt es keine; weglaufen fuehrte in die Lava (Labor "Insel im Lavasee", 1 von 8), und
     * Kaempfen oder Mauern ist dann besser.
     */
    public static boolean mayFlee(int direction) {
        return direction != NONE;
    }

    /**
     * U4.4: In Lava hilft der Wasser-Eimer: in der Oberwelt (Wasser verdampft im Nether), mit Eimer im Gepaeck
     * und festem Boden unter den Fuessen. Dann Wasser auf die Fuesse setzen statt weiterzubrennen. Run 28:
     * er hatte einen Eimer im Gepaeck und ist in der Lava verbrannt.
     */
    public static boolean quench(boolean inLava, boolean waterBucket, boolean ultrawarm, boolean solidGround) {
        return inLava && waterBucket && !ultrawarm && solidGround;
    }

    /** U4.3: Nach dem Abbau wird das Loch sofort zugemacht, sobald Lava am Block lag und ein Block da ist. */
    public static boolean sealAfterBreak(boolean lavaNextTo, boolean hasBlock) {
        return lavaNextTo && hasBlock;
    }

    /**
     * @param ground     Boden der Schritte je Himmelsrichtung
     * @param besideLava Lava neben diesen Schritten je Himmelsrichtung
     * @return erste sichere Richtung 0 bis 3, sonst {@link #NONE}
     */
    public static int pick(int[][] ground, boolean[][] besideLava) {
        if (ground == null || besideLava == null) return NONE;
        for (int d = 0; d < ground.length && d < besideLava.length; d++) {
            if (ground[d] == null || besideLava[d] == null) continue;
            if (ground[d].length < LOOK) continue;
            if (safe(ground[d], besideLava[d])) return d;
        }
        return NONE;
    }

    /** So tief steigt er gewollt hinab (Baritone: hoechstens 3 Bloecke ohne Schaden). */
    public static final int STEP_DOWN = 3;

    /**
     * U4.5: Darf er nicht ueber diese Kante? Je Saeule unter ihm die Tiefe bis zum Boden und bis zur Lava (1 ist
     * direkt unter den Fuessen, {@link Integer#MAX_VALUE}: nichts davon). Haelt ihn eine Saeule, ist alles gut.
     */
    public static boolean keepOff(int[] ground, int[] lava) {
        boolean lethal = false;
        for (int i = 0; i < ground.length; i++) {
            if (ground[i] <= STEP_DOWN && ground[i] < lava[i]) return false;
            lethal |= lava[i] < ground[i];
        }
        return lethal;
    }
}
