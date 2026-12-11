package datealive;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The Prototype Workshop's shape. It's modular: a floor of Workshop Plating, any rectangle from the config's smallest to its
 * largest, with the Workshop Controller standing on it and modules standing anywhere else on it, as many as fit (up to the
 * config's limit of each). More modules, more it can do. Plain Java, so it can be tested: the world is asked through Lookup.
 */
public final class WorkshopShape {
    private WorkshopShape() {}

    public enum Module {
        ASSEMBLER("Prototype Assembler", "builds prototypes; each more builds faster"),
        ANALYZER("Research Analyzer", "runs research tests; each more makes them cheaper"),
        CAPACITOR("Capacitor Bank", "holds more power"),
        FORGE("Fusion Forge", "builds with Fissure and Bandersnatch Cores, Lance Emitters, Cryo Loops and Resonant Conduits");

        public final String title, does;

        Module(String title, String does) {
            this.title = title;
            this.does = does;
        }
    }

    /** What stands on a floor tile: nothing (or anything else), a module, or a controller. */
    public static final int NOTHING = -1, CONTROLLER = 99;

    /** The world, asked tile by tile (x, z at the floor's height). */
    public interface Lookup {
        boolean floor(int x, int z);

        /** NOTHING, a Module's ordinal, or CONTROLLER. */
        int on(int x, int z);
    }

    /**
     * @param minSize the floor's smallest side
     * @param maxSize its largest side
     * @param maxEach the most modules of one kind that count
     * @param baseEnergy power the Workshop holds with no Capacitor Bank
     * @param capacitorEnergy power each Capacitor Bank adds
     * @param maxInput the most power it takes in a tick
     * @param buildSeconds a prototype's build time with one Assembler (each part adds a quarter)
     * @param buildFePerTick power a build uses each tick
     * @param assemblerPercent how much faster each Assembler after the first builds
     * @param analyzerPercent how much cheaper each Analyzer after the first makes a test
     */
    public record Rules(int minSize, int maxSize, int maxEach, int baseEnergy, int capacitorEnergy, int maxInput, int buildSeconds, int buildFePerTick,
                        int assemblerPercent, int analyzerPercent) {
        public static final Rules DEFAULT = new Rules(3, 9, 4, 50_000, 100_000, 2_000, 40, 150, 50, 15);

        public int minSize() { return Math.max(2, Math.min(16, minSize)); }
        public int maxSize() { return Math.max(minSize(), Math.min(16, maxSize)); }
    }

    public enum Problem {
        NONE(""), NO_FLOOR("It has to stand on Workshop Plating"), NOT_RECTANGLE("The plating isn't a full rectangle"),
        TOO_SMALL("The floor is too small"), TOO_BIG("The floor is too big"), TWO_CONTROLLERS("Two controllers on one floor");

        public final String text;

        Problem(String text) { this.text = text; }
    }

    /** What was found: the floor's size (x by z), each module's count (capped), and what's wrong (NONE: it's built). */
    public record Result(int width, int depth, int[] modules, Problem problem) {
        public boolean built() { return problem == Problem.NONE; }

        public int count(Module m) { return modules[m.ordinal()]; }

        public boolean has(Module m) { return built() && modules[m.ordinal()] > 0; }

        public static Result none(Problem p) { return new Result(0, 0, new int[Module.values().length], p); }
    }

    /** The Workshop whose controller stands at (cx, cz): its floor flood-filled from under the controller. */
    public static Result scan(int cx, int cz, Lookup world, Rules r) {
        if (!world.floor(cx, cz)) return Result.none(Problem.NO_FLOOR);
        int limit = r.maxSize() * r.maxSize() + r.maxSize() * 4 + 4;   // enough to tell "too big" from a full one
        Set<Long> seen = new HashSet<>();
        Deque<int[]> todo = new ArrayDeque<>();
        todo.add(new int[]{cx, cz});
        seen.add(key(cx, cz));
        int minX = cx, maxX = cx, minZ = cz, maxZ = cz;
        List<int[]> tiles = new ArrayList<>();
        while (!todo.isEmpty()) {
            int[] t = todo.poll();
            tiles.add(t);
            minX = Math.min(minX, t[0]); maxX = Math.max(maxX, t[0]);
            minZ = Math.min(minZ, t[1]); maxZ = Math.max(maxZ, t[1]);
            if (tiles.size() > limit) return Result.none(Problem.TOO_BIG);
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = t[0] + d[0], z = t[1] + d[1];
                if (seen.add(key(x, z)) && world.floor(x, z)) todo.add(new int[]{x, z});
            }
        }
        int w = maxX - minX + 1, dpt = maxZ - minZ + 1;
        if (tiles.size() != w * dpt) return new Result(w, dpt, new int[Module.values().length], Problem.NOT_RECTANGLE);
        if (Math.max(w, dpt) > r.maxSize()) return new Result(w, dpt, new int[Module.values().length], Problem.TOO_BIG);
        if (Math.min(w, dpt) < r.minSize()) return new Result(w, dpt, new int[Module.values().length], Problem.TOO_SMALL);
        int[] mods = new int[Module.values().length];
        int controllers = 0;
        for (int[] t : tiles) {
            int on = world.on(t[0], t[1]);
            if (on == CONTROLLER) controllers++;
            else if (on >= 0 && on < mods.length) mods[on]++;
        }
        if (controllers > 1) return new Result(w, dpt, mods, Problem.TWO_CONTROLLERS);
        for (int i = 0; i < mods.length; i++) mods[i] = Math.min(mods[i], Math.max(0, r.maxEach()));
        return new Result(w, dpt, mods, Problem.NONE);
    }

    static long key(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }

    /** The power it holds. */
    public static int capacity(Result s, Rules r) {
        return (int) Math.min(Integer.MAX_VALUE / 2, (long) Math.max(1, r.baseEnergy()) + (long) s.count(Module.CAPACITOR) * Math.max(0, r.capacitorEnergy()));
    }

    /** A build's time in ticks: the base, a quarter more per part, less with more Assemblers. */
    public static int buildTicks(int parts, int assemblers, Rules r) {
        double t = Math.max(1, r.buildSeconds()) * 20.0 * (1 + 0.25 * Math.max(0, parts - 1));
        double speed = 1 + Math.max(0, assemblers - 1) * Math.max(0, r.assemblerPercent()) / 100.0;
        return (int) Math.max(20, Math.round(t / speed));
    }

    public enum BuildStatus {
        NOT_BUILT, NO_ASSEMBLER, UNKNOWN_PARTS, NEEDS_FORGE, BUSY, OUTPUT_FULL, NO_MATERIALS, NO_POWER, READY;

        public String text() {
            return switch (this) {
                case NOT_BUILT -> "The Workshop isn't complete";
                case NO_ASSEMBLER -> "Building needs a Prototype Assembler";
                case UNKNOWN_PARTS -> "You haven't worked out every part";
                case NEEDS_FORGE -> "Those parts need a Fusion Forge";
                case BUSY -> "Building...";
                case OUTPUT_FULL -> "Take out the last prototype";
                case NO_MATERIALS -> "Not enough materials";
                case NO_POWER -> "Not enough power";
                case READY -> "Ready to build";
            };
        }
    }

    public static BuildStatus buildStatus(Result s, boolean busy, boolean known, boolean forge, boolean outputEmpty, boolean materials, int energy, int fePerTick) {
        if (!s.built()) return BuildStatus.NOT_BUILT;
        if (busy) return BuildStatus.BUSY;
        if (!s.has(Module.ASSEMBLER)) return BuildStatus.NO_ASSEMBLER;
        if (!known) return BuildStatus.UNKNOWN_PARTS;
        if (forge && !s.has(Module.FORGE)) return BuildStatus.NEEDS_FORGE;
        if (!outputEmpty) return BuildStatus.OUTPUT_FULL;
        if (!materials) return BuildStatus.NO_MATERIALS;
        if (energy < fePerTick * 20) return BuildStatus.NO_POWER;
        return BuildStatus.READY;
    }
}
