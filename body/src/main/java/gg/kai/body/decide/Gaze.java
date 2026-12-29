package gg.kai.body.decide;

/**
 * U13.1 (im Spiel: U13.2): nie auf den Kopf eines ruhigen Endermans schauen. Regel des Servers in GAME_KNOWLEDGE:
 * er starrt, wenn dot(Blick, Richtung zum Kopf) > 1 - 0.025 / Abstand. Gedreht wird nur der Pitch, so bleibt die
 * Himmelsrichtung (Lauf, Tueren, Treppen).
 */
public final class Gaze {
    /** Augen des Endermans, gerechnet ab den Augen des Bots. */
    public record Head(double x, double y, double z) {
    }

    private Gaze() {
    }

    /** Ein Bogen Pitch um {@code middle}, unter dem der Blick den Kopf traefe: R * cos(pitch - middle) > limit. */
    private record Cone(double middle, double length, double limit) {
        boolean hits(double pitch) {
            return length * Math.cos(Math.toRadians(pitch - middle)) > limit;
        }
    }

    /**
     * @param yaws  alle Himmelsrichtungen, mit denen der Server den neuen Pitch kombinieren kann
     * @param pitch der gewollte Pitch
     * @return {@code pitch} selbst, wenn er harmlos ist, sonst der naechste harmlose
     */
    public static float pitch(Head[] heads, float[] yaws, float pitch) {
        Cone[] cones = new Cone[heads.length * yaws.length];
        int count = 0;
        for (Head head : heads) {
            double distance = Math.sqrt(head.x * head.x + head.y * head.y + head.z * head.z);
            if (distance < 1e-3) continue; // keine Richtung
            // Abstand: er bewegt sich und der Server ist ein paar Ticks zurueck, ein halber Block und 1 Grad.
            double angle = Math.acos(Math.max(-1, 1 - 0.025 / distance)) + Math.atan(0.5 / distance) + Math.toRadians(1);
            double limit = Math.cos(Math.min(Math.PI, angle));
            for (float yaw : yaws) {
                double turn = Math.toRadians(yaw);
                double ahead = (-Math.sin(turn) * head.x + Math.cos(turn) * head.z) / distance;
                double up = head.y / distance;
                cones[count++] = new Cone(Math.toDegrees(Math.atan2(-up, ahead)), Math.hypot(ahead, up), limit);
            }
        }
        if (harmless(cones, count, pitch)) return pitch;
        float best = 90; // alles verdeckt: auf die Fuesse, Koepfe sind fast immer weiter oben
        for (int i = 0; i < count; i++) {
            Cone cone = cones[i];
            if (Math.abs(cone.limit) > cone.length) continue;
            double half = Math.toDegrees(Math.acos(cone.limit / cone.length)) + 0.01;
            for (double edge : new double[]{cone.middle - half, cone.middle + half, -90, 90}) {
                float candidate = (float) Math.max(-90, Math.min(90, Math.IEEEremainder(edge, 360)));
                if (Math.abs(candidate - pitch) < Math.abs(best - pitch) && harmless(cones, count, candidate)) {
                    best = candidate;
                }
            }
        }
        return best;
    }

    private static boolean harmless(Cone[] cones, int count, float pitch) {
        for (int i = 0; i < count; i++) {
            if (cones[i].hits(pitch)) return false;
        }
        return true;
    }
}
