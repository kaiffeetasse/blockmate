package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** U7.10 */
class ArrivalTest {
    private final Arrival arrival = new Arrival();

    @Test
    void arrivedWithoutReplyIsNotConfirmed() {
        assertTrue(arrival.update(true));
        assertFalse(arrival.update(true)); // nur einmal fragen
        assertFalse(arrival.confirmed());
    }

    @Test
    void replyConfirms() {
        arrival.update(true);
        arrival.answer();
        assertTrue(arrival.confirmed());
    }

    @Test
    void leavingTheGoalForgetsTheArrival() {
        arrival.update(true);
        arrival.answer();
        arrival.update(false);
        assertFalse(arrival.confirmed());
        assertTrue(arrival.update(true));
        assertFalse(arrival.confirmed());
    }

    @Test
    void staleReplyDoesNotConfirmALaterArrival() {
        arrival.update(true);
        arrival.update(false);
        arrival.update(true);
        arrival.answer(); // gehoert zur ersten Ankunft
        assertFalse(arrival.confirmed());
        arrival.answer();
        assertTrue(arrival.confirmed());
    }

    @Test
    void unaskedReplyCountsForNothing() {
        arrival.answer();
        arrival.update(true);
        assertFalse(arrival.confirmed());
    }
}
