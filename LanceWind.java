package datealive;

/**
 * The spiral of wind each thrust of Raphael's lance sends ahead ({@link RaphaelLance}): how far, how wide, how hard it hits and
 * pushes, and the coil it's drawn as. Plain Java (no Minecraft), so it can be tested.
 */
public final class LanceWind {
    private LanceWind() {}

    /** It reaches from just ahead of you to this far (blocks), and catches what's this close to its line (blocks). */
    public static final double START = 0.8, REACH = 7.0, RADIUS = 1.1;
    /** Its coil: how wide (blocks) and how tightly wound (turns per block). */
    public static final double COIL = 0.45, TURNS_PER_BLOCK = 0.35;

    /** What it does to each thing it catches (times the power), less for Shido; and how hard it pushes them away. */
    public static float damage(int power, boolean shido) {
        float d = 2.0F * Math.max(1, power);
        return shido ? d * 0.5F : d;
    }

    public static final double PUSH = 1.1;

    /**
     * Whether something at offset (dx, dy, dz) from your eyes is caught by the wind blown along the unit direction (lx, ly, lz):
     * ahead of you between START and REACH, and within RADIUS of its line.
     */
    public static boolean catches(double dx, double dy, double dz, double lx, double ly, double lz) {
        double along = dx * lx + dy * ly + dz * lz;
        if (along < START || along > REACH + RADIUS * 0.5) return false;
        double px = dx - lx * along, py = dy - ly * along, pz = dz - lz * along;
        return px * px + py * py + pz * pz <= RADIUS * RADIUS;
    }

    /**
     * Points along its coil, every {@code step} blocks: {x, y, z} offsets from your eyes, wound round the direction (lx, ly, lz),
     * starting at START and ending at REACH.
     */
    public static double[][] coil(double lx, double ly, double lz, double step) {
        // two directions across the line to wind round it
        double ax = Math.abs(ly) < 0.9 ? 0 : 1, ay = Math.abs(ly) < 0.9 ? 1 : 0;
        double ux = ly * 0 - lz * ay, uy = lz * ax - lx * 0, uz = lx * ay - ly * ax;   // l x a
        double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= ul; uy /= ul; uz /= ul;
        double vx = ly * uz - lz * uy, vy = lz * ux - lx * uz, vz = lx * uy - ly * ux;  // l x u
        int n = (int) Math.floor((REACH - START) / step) + 1;
        double[][] out = new double[n][];
        for (int i = 0; i < n; i++) {
            double d = START + i * step, a = 2 * Math.PI * TURNS_PER_BLOCK * d, r = COIL * (0.6 + 0.4 * d / REACH);
            double c = Math.cos(a) * r, sn = Math.sin(a) * r;
            out[i] = new double[]{lx * d + ux * c + vx * sn, ly * d + uy * c + vy * sn, lz * d + uz * c + vz * sn};
        }
        return out;
    }

    /** When a thrust's wind goes, after the swing starts (ticks): as the blow lands. */
    public static int delay(int combo) {
        return (int) Math.round(SpiritWeaponStyle.LANCE.hitTime(combo) * SpiritWeaponStyle.LANCE.ticks);
    }
}
