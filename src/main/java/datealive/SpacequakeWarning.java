package datealive;

/**
 * Countdown text, danger zone and shelter rules for spacequakes. Plain Java (SpacequakeWarnings does the rest).
 */
public final class SpacequakeWarning {
    private SpacequakeWarning() {}

    /** Players this close see the countdown bar. */
    public static final double BAR_RANGE = 160.0;
    /** The blast hurts within this distance (the explosion has power 25). */
    public static final double BLAST_RADIUS = 50.0;
    /** The countdown a quake made without one is measured against (the old Spirit Formula's minute; rituals use the config's). */
    public static final int TOTAL_TICKS = 1200;

    public static String barText(int ticksLeft, double dx, double dz) {
        double dist = Math.sqrt(dx * dx + dz * dz);
        String where = dist < 8 ? "right here" : (int) dist + " m " + direction(dx, dz);
        return "Spacequake in " + clock(ticksLeft) + " · " + where + (dist <= BLAST_RADIUS ? " · GET TO A SHELTER" : "");
    }

    public static float progress(int ticksLeft) {
        return progress(ticksLeft, TOTAL_TICKS);
    }

    /** How full the countdown bar is: the time left out of the whole countdown. */
    public static float progress(int ticksLeft, int total) {
        return Math.max(0F, Math.min(1F, ticksLeft / (float) Math.max(1, total)));
    }

    public static boolean inBlastZone(double distance) {
        return distance <= BLAST_RADIUS;
    }

    /** Compass direction toward (dx, dz) (Minecraft: north is -Z, east is +X). */
    public static String direction(double dx, double dz) {
        double deg = Math.toDegrees(Math.atan2(dx, -dz));               // 0 = north, 90 = east
        if (deg < 0) deg += 360;
        String[] names = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
        return names[(int) Math.round(deg / 45.0) % 8];
    }

    public static String clock(int ticks) {
        int secs = Math.max(0, (ticks + 19) / 20);
        return secs / 60 + ":" + String.format("%02d", secs % 60);
    }
}
