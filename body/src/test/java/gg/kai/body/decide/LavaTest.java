package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** U4.1: ein Fluchtweg laeuft nie ueber oder an Lava entlang. */
class LavaTest {
    private static final int S = Lava.SOLID;
    private static final int L = Lava.LAVA;
    private static final int H = Lava.HOLE;

    @Test
    @DisplayName("fester Boden ohne Lava daneben ist begehbar")
    void solidGroundIsSafe() {
        assertTrue(Lava.standable(S));
        assertFalse(Lava.standable(L), "Lava ist kein Boden");
        assertFalse(Lava.standable(H), "Luft ueber Lava ist kein Platz");
        assertTrue(Lava.safe(new int[]{S, S, S}, new boolean[]{false, false, false}));
    }

    @Test
    @DisplayName("Loch oder Lava im Weg: nicht begehbar")
    void holeOrLavaBlocksRoute() {
        assertFalse(Lava.safe(new int[]{S, L, S}, new boolean[]{false, false, false}), "Lava im Weg");
        assertFalse(Lava.safe(new int[]{S, H, S}, new boolean[]{false, false, false}), "Loch im Weg");
        assertFalse(Lava.safe(new int[]{}, new boolean[]{}), "leerer Weg ist kein Weg");
    }

    @Test
    @DisplayName("direkt an Lava entlang laufen ist kein sicherer Weg")
    void besideLavaIsUnsafe() {
        assertFalse(Lava.safe(new int[]{S, S, S}, new boolean[]{false, true, false}));
    }

    @Test
    @DisplayName("nimmt die erste sichere Richtung, sonst NONE")
    void picksFirstSafeDirection() {
        int[][] ground = {{S, L, S}, {S, S, S}, {S, S, S}, {S, S, S}};
        boolean[][] beside = {{false, false, false}, {false, true, false}, {false, false, false}, {false, false, false}};
        assertEquals(2, Lava.pick(ground, beside), "0 hat Lava im Weg, 1 laeuft an Lava entlang");
    }

    @Test
    @DisplayName("U4.3: neben Lava nur graben, wenn das Loch sofort zugemacht werden kann")
    void digsNextToLavaOnlyWithASealBlock() {
        assertTrue(Lava.mayDig(false, false), "keine Lava am Block: immer graben");
        assertTrue(Lava.mayDig(true, true), "Lava am Block, Block im Gepaeck: graben und sofort zumachen");
        assertFalse(Lava.mayDig(true, false), "Lava am Block, nichts zum Zuschuetten: stehen lassen");
        assertTrue(Lava.sealAfterBreak(true, true));
        assertFalse(Lava.sealAfterBreak(true, false), "ohne Block kann er nicht zumachen");
        assertFalse(Lava.sealAfterBreak(false, true), "ohne Lava am Block nichts zuschuetten");
    }

    @Test
    @DisplayName("U4.2: auf einer Insel in Lava ist Weglaufen kein Weg")
    void noFleeingWithoutLand() {
        assertFalse(Lava.mayFlee(Lava.NONE), "keine sichere Richtung: nicht weglaufen");
        assertTrue(Lava.mayFlee(0), "Land in einer Richtung: weglaufen ist ein Weg");
    }

    @Test
    @DisplayName("U4.4: in Lava mit Wasser-Eimer in der Oberwelt das Wasser setzen")
    void quenchOnlyInOverworldWithBucketAndGround() {
        assertTrue(Lava.quench(true, true, false, true));
        assertFalse(Lava.quench(true, false, false, true), "ohne Eimer kein Wasser");
        assertFalse(Lava.quench(true, true, true, true), "Nether: Wasser verdampft");
        assertFalse(Lava.quench(true, true, false, false), "ohne Boden unter den Fuessen kein Setzen");
        assertFalse(Lava.quench(false, true, false, true), "nicht in Lava");
    }

    @Test
    @DisplayName("keine sichere Richtung oder zu kurz: NONE")
    void noWayIsNone() {
        int[][] ground = {{H, S, S}, {S, S, L}, {S, S}, {S, S, S}};
        boolean[][] beside = {{false, false, false}, {false, false, false}, {false, false, false}, {false, true, false}};
        assertEquals(Lava.NONE, Lava.pick(ground, beside));
    }

    @Test
    void keepOffTheEdgeAboveLava() {   // U4.5, run-34: zweimal von der Bruecke ins Lavameer
        int none = Integer.MAX_VALUE;
        assertTrue(Lava.keepOff(new int[]{none}, new int[]{33}));
        assertTrue(Lava.keepOff(new int[]{40}, new int[]{33}), "Boden erst unter der Lava");
        assertTrue(Lava.keepOff(new int[]{2}, new int[]{1}), "Lavasee gleich an der Kante");
        assertTrue(Lava.keepOff(new int[]{none, 10}, new int[]{33, none}), "eine Saeule fuehrt hinein");
        assertFalse(Lava.keepOff(new int[]{1, none}, new int[]{none, 33}), "er steht noch");
        assertFalse(Lava.keepOff(new int[]{2}, new int[]{none}), "Stufe hinunter");
        assertFalse(Lava.keepOff(new int[]{20}, new int[]{none}), "tief, aber keine Lava: wie bisher");
        assertFalse(Lava.keepOff(new int[]{none}, new int[]{none}), "Leere: wie bisher");
    }
}
