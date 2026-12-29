package gg.kai.body.decide;

/** E8.1: Aus zwei Wuerfen von Enderaugen die Festung berechnen: da, wo sich die beiden Flugrichtungen schneiden. */
public final class Stronghold {
    private Stronghold() {
    }

    /**
     * @param x1 erster Wurf, @param dx1 seine Flugrichtung (Laenge egal); ebenso der zweite
     * @return {x, z} der Festung, oder null, wenn die Wuerfe nicht zusammenpassen: noch einmal werfen
     */
    public static double[] locate(double x1, double z1, double dx1, double dz1,
                                  double x2, double z2, double dx2, double dz2) {
        double cross = dx1 * dz2 - dz1 * dx2;
        double t1 = (dz2 * (x2 - x1) - dx2 * (z2 - z1)) / cross;
        double t2 = (dz1 * (x2 - x1) - dx1 * (z2 - z1)) / cross;
        // Der Schnitt muss vor beiden Wuerfen liegen. Parallel (cross 0) ist unendlich oder NaN.
        if (!(t1 > 0 && t2 > 0 && Double.isFinite(t2))) return null;
        return new double[]{x2 + dx2 * t2, z2 + dz2 * t2};
    }
}
