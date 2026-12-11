package datealive;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Players' own technology: prototype weapons and CR-Unit modules built from parts in a Prototype Workshop. A few parts are known
 * from the start; the others are researched from scratch. Each part hides a code (a few elements in order) that's different in
 * every world. A test in the Workshop says how close a guess is (right element in the right place; right element in the wrong
 * place), and the logbooks found in crashed DEM ships give true clues about it. The code is worked out on the server only.
 * Plain Java, so it can be tested.
 */
public final class Prototypes {
    private Prototypes() {}

    // =================================================================================================================
    // PARTS
    // =================================================================================================================

    public enum Slot {
        CORE("Core"), EMITTER("Emitter"), FRAME("Frame"), COOLING("Cooling"), REGULATOR("Regulator"), CONDUIT("Conduit");

        public final String title;

        Slot(String title) { this.title = title; }
    }

    /** What can be built: a weapon, or a module for one of the CR-Unit's four sockets. */
    public enum Gear {
        WEAPON("Prototype Weapon", null, Slot.CORE, Slot.EMITTER, Slot.FRAME, Slot.COOLING),
        FLIGHT("Prototype Flight Module", Wizards.Kind.FLIGHT, Slot.CORE, Slot.REGULATOR, Slot.CONDUIT),
        TERRITORY("Prototype Territory Module", Wizards.Kind.TERRITORY, Slot.CORE, Slot.REGULATOR, Slot.CONDUIT),
        OVERCLOCK("Prototype Overclock Module", Wizards.Kind.OVERCLOCK, Slot.CORE, Slot.REGULATOR, Slot.CONDUIT),
        SCANNER("Prototype Scanner Module", Wizards.Kind.SCANNER, Slot.CORE, Slot.REGULATOR, Slot.CONDUIT);

        public final String title;
        /** The socket it goes in (null: a weapon). */
        public final Wizards.Kind kind;
        public final Slot[] slots;

        Gear(String title, Wizards.Kind kind, Slot... slots) {
            this.title = title;
            this.kind = kind;
            this.slots = slots;
        }

        public static Gear of(Wizards.Kind k) {
            for (Gear g : values()) if (g.kind == k) return g;
            return null;
        }
    }

    /** What a weapon fires. */
    public enum Fire { BOLT, BEAM, SCATTER, LANCE }

    /**
     * A part. Weapon numbers: damage (tenths, a core's), multipliers in percent (an emitter's or frame's), cooldown ticks and heat
     * (an emitter's), cooling a second (cooling). Module numbers: the tier a core gives, effect percent, bandwidth and heat percent.
     */
    public enum Part {
        // ---- cores (both)
        SCRAP_CORE("Scrap Core", Slot.CORE, true, false, null, 40, 100, 0, 0, 0, 1, 90, 0, 100),
        REIRYOKU_CORE("Reiryoku Core", Slot.CORE, false, false, null, 60, 100, 0, 0, 0, 2, 100, 0, 100),
        FISSURE_CORE("Fissure Core", Slot.CORE, false, true, "reiryoku_core", 85, 100, 0, 0, 0, 3, 110, 0, 100),
        BANDERSNATCH_CORE("Bandersnatch Core", Slot.CORE, false, true, "reiryoku_core", 75, 100, 0, 0, 0, 3, 125, 0, 115),
        // ---- emitters (weapons)
        PULSE_EMITTER("Pulse Emitter", Slot.EMITTER, true, false, null, 0, 100, 12, 14, 0, 0, 0, 0, 100),
        BEAM_EMITTER("Beam Emitter", Slot.EMITTER, false, false, null, 0, 55, 5, 7, 0, 0, 0, 0, 100),
        SCATTER_EMITTER("Scatter Emitter", Slot.EMITTER, false, false, null, 0, 32, 22, 28, 0, 0, 0, 0, 100),
        LANCE_EMITTER("Lance Emitter", Slot.EMITTER, false, true, "beam_emitter", 0, 190, 36, 36, 0, 0, 0, 0, 100),
        // ---- frames (weapons)
        LIGHT_FRAME("Light Frame", Slot.FRAME, true, false, null, 0, 95, 85, 110, 0, 0, 0, 0, 100),
        BALANCED_FRAME("Balanced Frame", Slot.FRAME, false, false, null, 0, 105, 100, 100, 0, 0, 0, 0, 100),
        HEAVY_FRAME("Heavy Frame", Slot.FRAME, false, false, "balanced_frame", 0, 130, 120, 90, 0, 0, 0, 0, 100),
        // ---- cooling (weapons)
        VENTS("Vents", Slot.COOLING, true, false, null, 0, 0, 0, 100, 12, 0, 0, 0, 100),
        HEAT_SINKS("Heat Sinks", Slot.COOLING, false, false, null, 0, 0, 0, 100, 18, 0, 0, 0, 100),
        CRYO_LOOP("Cryo Loop", Slot.COOLING, false, true, "heat_sinks", 0, 0, 0, 85, 26, 0, 0, 0, 100),
        // ---- regulators (modules)
        BASIC_REGULATOR("Basic Regulator", Slot.REGULATOR, true, false, null, 0, 0, 0, 0, 0, 0, 0, 0, 100),
        EFFICIENT_REGULATOR("Efficient Regulator", Slot.REGULATOR, false, false, null, 0, 0, 0, 0, 0, 0, -5, -2, 75),
        OVERDRIVE_REGULATOR("Overdrive Regulator", Slot.REGULATOR, false, false, "efficient_regulator", 0, 0, 0, 0, 0, 0, 25, 2, 140),
        // ---- conduits (modules)
        COPPER_CONDUIT("Copper Conduit", Slot.CONDUIT, true, false, null, 0, 0, 0, 0, 0, 0, 0, 1, 100),
        SUPERCONDUCTOR("Superconductor", Slot.CONDUIT, false, false, null, 0, 0, 0, 0, 0, 0, 10, -1, 100),
        RESONANT_CONDUIT("Resonant Conduit", Slot.CONDUIT, false, true, "superconductor", 0, 0, 0, 0, 0, 0, 20, 0, 110);

        public final String id, title;
        public final Slot slot;
        /** Known from the start (no research). */
        public final boolean basic;
        /** Needs a Fusion Forge in the Workshop to build with. */
        public final boolean forge;
        /** Researched only after this one (null: none). */
        public final String requires;
        public final int damage, damagePercent, cooldown, heat, cooling, tier, effect, cost, heatPercent;

        Part(String title, Slot slot, boolean basic, boolean forge, String requires, int damage, int damagePercent, int cooldown, int heat, int cooling,
             int tier, int effect, int cost, int heatPercent) {
            this.id = name().toLowerCase(Locale.ROOT);
            this.title = title;
            this.slot = slot;
            this.basic = basic;
            this.forge = forge;
            this.requires = requires;
            this.damage = damage;
            this.damagePercent = damagePercent;
            this.cooldown = cooldown;
            this.heat = heat;
            this.cooling = cooling;
            this.tier = tier;
            this.effect = effect;
            this.cost = cost;
            this.heatPercent = heatPercent;
        }

        public static Part of(String id) {
            if (id != null) for (Part p : values()) if (p.id.equals(id.trim())) return p;
            return null;
        }

        public Fire fire() {
            return switch (this) {
                case BEAM_EMITTER -> Fire.BEAM;
                case SCATTER_EMITTER -> Fire.SCATTER;
                case LANCE_EMITTER -> Fire.LANCE;
                default -> Fire.BOLT;
            };
        }
    }

    /** The parts of one slot, in order. */
    public static List<Part> parts(Slot s) {
        List<Part> out = new ArrayList<>();
        for (Part p : Part.values()) if (p.slot == s) out.add(p);
        return out;
    }

    /** The parts that are researched (everything but the basic ones), in order. */
    public static List<Part> techs() {
        List<Part> out = new ArrayList<>();
        for (Part p : Part.values()) if (!p.basic) out.add(p);
        return out;
    }

    public static List<String> techIds() {
        List<String> out = new ArrayList<>();
        for (Part p : techs()) out.add(p.id);
        return out;
    }

    /** The default materials each part costs to build with (config [prototypes.parts] can change them). */
    public static Map<String, List<String>> defaultMaterials() {
        Map<String, List<String>> m = new LinkedHashMap<>();
        m.put("scrap_core", List.of("3 minecraft:iron_ingot", "2 minecraft:redstone"));
        m.put("reiryoku_core", List.of("2 datealive:steel_ingot", "2 minecraft:amethyst_shard", "4 minecraft:redstone"));
        m.put("fissure_core", List.of("4 datealive:steel_ingot", "2 minecraft:amethyst_block", "1 minecraft:diamond", "1 datealive:spirit_ore"));
        m.put("bandersnatch_core", List.of("1 datealive:bandersnatch_core", "2 datealive:steel_ingot", "2 minecraft:redstone"));
        m.put("pulse_emitter", List.of("2 minecraft:glass", "1 minecraft:redstone"));
        m.put("beam_emitter", List.of("2 minecraft:glass", "1 minecraft:quartz", "1 minecraft:gold_ingot"));
        m.put("scatter_emitter", List.of("3 minecraft:glass", "2 minecraft:gunpowder", "1 minecraft:gold_ingot"));
        m.put("lance_emitter", List.of("1 minecraft:diamond", "2 minecraft:quartz", "1 minecraft:blaze_rod"));
        m.put("light_frame", List.of("2 minecraft:iron_ingot"));
        m.put("balanced_frame", List.of("2 datealive:steel_ingot"));
        m.put("heavy_frame", List.of("4 datealive:steel_ingot", "2 datealive:bandersnatch_plating"));
        m.put("vents", List.of("1 minecraft:iron_bars"));
        m.put("heat_sinks", List.of("2 minecraft:copper_ingot", "1 datealive:steel_ingot"));
        m.put("cryo_loop", List.of("2 minecraft:blue_ice", "2 minecraft:copper_ingot", "1 minecraft:prismarine_crystals"));
        m.put("basic_regulator", List.of("1 minecraft:comparator"));
        m.put("efficient_regulator", List.of("1 minecraft:comparator", "2 minecraft:quartz"));
        m.put("overdrive_regulator", List.of("1 minecraft:comparator", "1 minecraft:blaze_powder", "2 minecraft:redstone"));
        m.put("copper_conduit", List.of("3 minecraft:copper_ingot"));
        m.put("superconductor", List.of("2 minecraft:gold_ingot", "1 minecraft:lapis_lazuli"));
        m.put("resonant_conduit", List.of("2 minecraft:amethyst_shard", "2 minecraft:gold_ingot", "1 datealive:bandersnatch_plating"));
        return m;
    }

    // =================================================================================================================
    // DESIGNS
    // =================================================================================================================

    /** A gear type and one part for each of its slots. As text: "weapon:reiryoku_core,beam_emitter,light_frame,vents". */
    public record Design(Gear gear, Part[] parts) {
        public Design {
            parts = parts.clone();
        }

        public Part part(Slot s) {
            for (int i = 0; i < gear.slots.length; i++) if (gear.slots[i] == s) return parts[i];
            return null;
        }

        public String format() {
            StringBuilder sb = new StringBuilder(gear.name().toLowerCase(Locale.ROOT)).append(':');
            for (int i = 0; i < parts.length; i++) sb.append(i == 0 ? "" : ",").append(parts[i].id);
            return sb.toString();
        }

        /** Reads one back (null for anything that isn't a whole, valid design). */
        public static Design parse(String s) {
            if (s == null) return null;
            int c = s.indexOf(':');
            if (c <= 0) return null;
            Gear g;
            try {
                g = Gear.valueOf(s.substring(0, c).trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return null;
            }
            String[] ids = s.substring(c + 1).split(",");
            if (ids.length != g.slots.length) return null;
            Part[] parts = new Part[ids.length];
            for (int i = 0; i < ids.length; i++) {
                Part p = Part.of(ids[i]);
                if (p == null || p.slot != g.slots[i]) return null;
                parts[i] = p;
            }
            return new Design(g, parts);
        }

        /** The simplest design of a gear type: the first (basic) part in each slot. */
        public static Design basic(Gear g) {
            Part[] parts = new Part[g.slots.length];
            for (int i = 0; i < parts.length; i++) parts[i] = Prototypes.parts(g.slots[i]).get(0);
            return new Design(g, parts);
        }

        public boolean needsForge() {
            for (Part p : parts) if (p.forge) return true;
            return false;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Design d && d.gear == gear && Arrays.equals(d.parts, parts);
        }

        @Override
        public int hashCode() {
            return gear.hashCode() * 31 + Arrays.hashCode(parts);
        }
    }

    /**
     * The tuning numbers the config can change: weapons' damage, cooldown and heat, and modules' effect, all in percent of the
     * parts' own.
     */
    public record StatRules(int damagePercent, int cooldownPercent, int heatPercent, int effectPercent) {
        public static final StatRules DEFAULT = new StatRules(100, 100, 100, 100);
    }

    /**
     * A prototype weapon's numbers.
     * @param damage per shot, in tenths (each pellet's, for a scatter emitter)
     * @param cooldown ticks between shots
     * @param heat heat a shot adds (of the 100 a weapon holds)
     * @param cooling heat it sheds a second
     * @param pellets shots fired at once
     * @param pierce mobs a shot passes through
     * @param speed how fast its shots fly
     */
    public record WeaponStats(int damage, int cooldown, int heat, int cooling, Fire fire, int pellets, int pierce, float speed) {
        /** Shots before it locks out from cold (ignoring cooling between them). */
        public int shotsToLock() {
            return heat <= 0 ? Integer.MAX_VALUE : (100 + heat - 1) / heat;
        }
    }

    public static WeaponStats weapon(Design d, StatRules r) {
        Part core = d.part(Slot.CORE), em = d.part(Slot.EMITTER), fr = d.part(Slot.FRAME), co = d.part(Slot.COOLING);
        double dmg = core.damage * em.damagePercent / 100.0 * fr.damagePercent / 100.0 * r.damagePercent() / 100.0;
        int cooldown = (int) Math.max(2, Math.round(em.cooldown * fr.cooldown / 100.0 * r.cooldownPercent() / 100.0));
        int heat = (int) Math.max(1, Math.round(em.heat * fr.heat / 100.0 * co.heat / 100.0 * core.heatPercent / 100.0 * r.heatPercent() / 100.0));
        Fire f = em.fire();
        int pellets = f == Fire.SCATTER ? 5 : 1, pierce = f == Fire.LANCE ? 3 : 0;
        float speed = switch (f) {
            case BEAM -> 6.0F;
            case SCATTER -> 3.0F;
            case LANCE -> 7.0F;
            default -> 4.0F;
        };
        return new WeaponStats((int) Math.max(1, Math.round(dmg)), cooldown, heat, co.cooling, f, pellets, pierce, speed);
    }

    /**
     * A prototype module's numbers.
     * @param tier the tier it counts as in its socket (its core's)
     * @param effect percent of that tier's effect (flight speed, shield, overclock damage, scanner range)
     * @param costDelta bandwidth more (or less) than a module of that tier
     * @param heat percent of the heat a module of that tier makes
     */
    public record ModuleStats(int tier, int effect, int costDelta, int heat) {
        public int cost(Wizards.Kind k, Wizards.Bandwidth b) {
            return Math.max(1, Wizards.moduleCost(k, tier, b) + costDelta);
        }
    }

    public static ModuleStats module(Design d, StatRules r) {
        Part core = d.part(Slot.CORE), reg = d.part(Slot.REGULATOR), con = d.part(Slot.CONDUIT);
        int effect = (core.effect + reg.effect + con.effect) * r.effectPercent() / 100;
        int heat = (int) Math.round(core.heatPercent * reg.heatPercent / 100.0 * con.heatPercent / 100.0);
        return new ModuleStats(Math.max(1, Math.min(3, core.tier)), Math.max(25, Math.min(300, effect)), reg.cost + con.cost, Math.max(10, Math.min(400, heat)));
    }

    /** What a design costs to build: each part's materials, added up ("count id" lines, in order). */
    public static List<String> materials(Design d, Map<String, List<String>> perPart) {
        Map<String, Integer> sum = new LinkedHashMap<>();
        for (Part p : d.parts()) {
            for (String line : perPart.getOrDefault(p.id, List.of())) {
                String[] s = line.trim().split("\\s+", 2);
                if (s.length != 2) continue;
                try {
                    sum.merge(s[1], Integer.parseInt(s[0]), Integer::sum);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, Integer> e : sum.entrySet()) out.add(e.getValue() + " " + e.getKey());
        return out;
    }

    // =================================================================================================================
    // RESEARCH: THE HIDDEN CODES
    // =================================================================================================================

    /** The elements a code is made of. */
    public static final String[] ELEMENTS = {"Capacitor", "Coil", "Lens", "Crystal", "Circuit", "Conduit", "Prism", "Resistor"};
    public static final char[] LETTERS = {'C', 'O', 'L', 'Y', 'R', 'D', 'P', 'S'};

    /**
     * @param length elements in a code (3 to 6)
     * @param elements how many kinds of element there are (4 to 8)
     * @param repeats whether an element can appear twice
     * @param testEnergy power one test uses
     * @param testMaterials what one test uses ("count item id" lines)
     * @param clues true clues in each logbook
     * @param history tests kept to look back on, for each part
     */
    public record CodeRules(int length, int elements, boolean repeats, int testEnergy, List<String> testMaterials, int clues, int history) {
        public static final CodeRules DEFAULT = new CodeRules(4, 6, true, 20_000, List.of("2 minecraft:redstone"), 3, 10);

        public int length() { return Math.max(3, Math.min(6, length)); }

        public int elements() {
            int e = Math.max(4, Math.min(ELEMENTS.length, elements));
            return repeats ? e : Math.max(e, length());
        }
    }

    static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
        z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
        return z ^ (z >>> 31);
    }

    /** The code hidden behind a part in a world (from the world's seed and the part's name; the server's secret). */
    public static int[] secret(long worldSeed, Part part, CodeRules r) {
        long h = 0xcbf29ce484222325L;
        for (char c : part.id.toCharArray()) h = (h ^ c) * 0x100000001b3L;
        long state = mix(worldSeed ^ h ^ 0x5DEECE66DL);
        int n = r.length(), k = r.elements();
        int[] out = new int[n];
        boolean[] used = new boolean[k];
        for (int i = 0; i < n; i++) {
            int e;
            do {
                state = mix(state + 0x9e3779b97f4a7c15L);
                e = (int) Math.floorMod(state, (long) k);
            } while (!r.repeats() && used[e]);
            used[e] = true;
            out[i] = e;
        }
        return out;
    }

    /** How close a guess is: {right element in the right place, right element in the wrong place}. */
    public static int[] feedback(int[] guess, int[] secret) {
        int exact = 0, n = Math.min(guess.length, secret.length);
        int[] g = new int[ELEMENTS.length], s = new int[ELEMENTS.length];
        for (int i = 0; i < n; i++) {
            if (guess[i] == secret[i]) exact++;
            else {
                if (guess[i] >= 0 && guess[i] < g.length) g[guess[i]]++;
                if (secret[i] >= 0 && secret[i] < s.length) s[secret[i]]++;
            }
        }
        int partial = 0;
        for (int e = 0; e < g.length; e++) partial += Math.min(g[e], s[e]);
        return new int[]{exact, partial};
    }

    /** Whether a guess is a whole code (the right length, real elements, no repeats when they aren't allowed). */
    public static boolean valid(int[] guess, CodeRules r) {
        if (guess == null || guess.length != r.length()) return false;
        boolean[] used = new boolean[ELEMENTS.length];
        for (int e : guess) {
            if (e < 0 || e >= r.elements()) return false;
            if (!r.repeats() && used[e]) return false;
            used[e] = true;
        }
        return true;
    }

    static String ordinal(int i) {
        return switch (i) {
            case 0 -> "first";
            case 1 -> "second";
            case 2 -> "third";
            case 3 -> "fourth";
            case 4 -> "fifth";
            default -> "sixth";
        };
    }

    static String times(int n) {
        return n == 1 ? "once" : n == 2 ? "twice" : n + " times";
    }

    /** Every true clue about a code, as sentences (a logbook picks a few). */
    public static List<String> allClues(int[] secret, CodeRules r) {
        List<String> out = new ArrayList<>();
        int n = secret.length;
        int[] count = new int[r.elements()];
        for (int e : secret) count[e]++;
        for (int i = 0; i < n; i++) out.add("The " + ordinal(i) + " element is a " + ELEMENTS[secret[i]] + ".");
        for (int e = 0; e < r.elements(); e++) {
            if (count[e] == 0) out.add("There's no " + ELEMENTS[e] + " in it.");
            else out.add("It has a " + ELEMENTS[e] + " in it" + (count[e] > 1 ? ", " + times(count[e]) + "." : ", once."));
        }
        for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) {
            out.add("The " + ordinal(i) + " and " + ordinal(j) + " elements are " + (secret[i] == secret[j] ? "the same." : "different."));
        }
        for (int i = 0; i < n; i++) {
            int wrong = (secret[i] + 1 + (i % Math.max(1, r.elements() - 1))) % r.elements();
            if (wrong != secret[i]) out.add("The " + ordinal(i) + " element isn't a " + ELEMENTS[wrong] + ".");
        }
        return out;
    }

    /** A logbook's clues: {@code count} different true ones, chosen by the logbook's seed. */
    public static List<String> clues(int[] secret, CodeRules r, long seed, int count) {
        List<String> all = allClues(secret, r);
        Random random = new Random(seed);
        List<String> out = new ArrayList<>();
        while (out.size() < Math.min(count, all.size())) {
            String c = all.get(random.nextInt(all.size()));
            if (!out.contains(c)) out.add(c);
        }
        return out;
    }

    /** "C L Y Y" */
    public static String letters(int[] code) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < code.length; i++) sb.append(i == 0 ? "" : " ").append(code[i] >= 0 && code[i] < LETTERS.length ? LETTERS[code[i]] : '?');
        return sb.toString();
    }

    // =================================================================================================================
    // A PLAYER'S RESEARCH
    // =================================================================================================================

    /** One test: the guess, and what it scored. */
    public record Test(int[] guess, int exact, int partial) {
        public String format() {
            StringBuilder sb = new StringBuilder();
            for (int e : guess) sb.append(e);
            return sb.append('/').append(exact).append('/').append(partial).toString();
        }

        static Test parse(String s) {
            String[] p = s.split("/");
            if (p.length != 3 || p[0].isEmpty() || p[0].length() > 6) return null;
            int[] g = new int[p[0].length()];
            for (int i = 0; i < g.length; i++) {
                int e = p[0].charAt(i) - '0';
                if (e < 0 || e >= ELEMENTS.length) return null;
                g[i] = e;
            }
            try {
                return new Test(g, Math.max(0, Integer.parseInt(p[1])), Math.max(0, Integer.parseInt(p[2])));
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }

    /**
     * What a player has researched: the parts she has worked out, and her tests on each (the last few kept). As text:
     * "beam_emitter=+;12;0123/1/2,0011/0/1|heat_sinks=-;3;..." (+ solved, - not yet; then the tests made, then the kept ones).
     */
    public static final class Research {
        private final Map<String, Boolean> solved = new LinkedHashMap<>();
        private final Map<String, Integer> tries = new LinkedHashMap<>();
        private final Map<String, List<Test>> tests = new LinkedHashMap<>();

        public boolean solved(Part p) {
            return p.basic || Boolean.TRUE.equals(solved.get(p.id));
        }

        /** Whether she can research this part now (its prerequisite worked out). */
        public boolean open(Part p) {
            if (p.basic) return false;
            Part req = Part.of(p.requires);
            return req == null || solved(req);
        }

        public int tries(Part p) {
            return tries.getOrDefault(p.id, 0);
        }

        public List<Test> tests(Part p) {
            return tests.getOrDefault(p.id, List.of());
        }

        public int solvedCount() {
            int n = 0;
            for (Part p : techs()) if (solved(p)) n++;
            return n;
        }

        public void learn(Part p) {
            solved.put(p.id, true);
        }

        /** A test made: kept (the last {@code keep}), and the part worked out if it was right. Returns whether it was. */
        public boolean record(Part p, int[] guess, int[] fb, int keep, int length) {
            tries.merge(p.id, 1, Integer::sum);
            List<Test> list = new ArrayList<>(tests(p));
            list.add(new Test(guess.clone(), fb[0], fb[1]));
            while (list.size() > Math.max(1, keep)) list.remove(0);
            tests.put(p.id, list);
            boolean right = fb[0] == length;
            if (right) learn(p);
            return right;
        }

        public String format() {
            StringBuilder sb = new StringBuilder();
            for (Part p : techs()) {
                boolean s = Boolean.TRUE.equals(solved.get(p.id));
                int t = tries(p);
                if (!s && t == 0) continue;
                if (sb.length() > 0) sb.append('|');
                sb.append(p.id).append('=').append(s ? '+' : '-').append(';').append(t).append(';');
                List<Test> list = tests(p);
                for (int i = 0; i < list.size(); i++) sb.append(i == 0 ? "" : ",").append(list.get(i).format());
            }
            return sb.toString();
        }

        /** Reads it back; what doesn't read is skipped. */
        public static Research parse(String s) {
            Research r = new Research();
            if (s == null || s.isEmpty()) return r;
            for (String entry : s.split("\\|")) {
                int eq = entry.indexOf('=');
                if (eq <= 0) continue;
                Part p = Part.of(entry.substring(0, eq));
                if (p == null || p.basic) continue;
                String[] f = entry.substring(eq + 1).split(";", -1);
                if (f.length < 2) continue;
                if (f[0].equals("+")) r.solved.put(p.id, true);
                try {
                    r.tries.put(p.id, Math.max(0, Integer.parseInt(f[1])));
                } catch (NumberFormatException ignored) {
                }
                if (f.length > 2 && !f[2].isEmpty()) {
                    List<Test> list = new ArrayList<>();
                    for (String t : f[2].split(",")) {
                        Test test = Test.parse(t);
                        if (test != null) list.add(test);
                    }
                    if (!list.isEmpty()) r.tests.put(p.id, list);
                }
            }
            return r;
        }
    }

    public enum ResearchStatus {
        NOT_BUILT, NO_ANALYZER, KNOWN, LOCKED, INCOMPLETE, NO_MATERIALS, NO_POWER, READY;

        public String text() {
            return switch (this) {
                case NOT_BUILT -> "The Workshop isn't complete";
                case NO_ANALYZER -> "Research needs a Research Analyzer";
                case KNOWN -> "Already worked out";
                case LOCKED -> "Work out its prerequisite first";
                case INCOMPLETE -> "Pick an element for every place";
                case NO_MATERIALS -> "Not enough materials for a test";
                case NO_POWER -> "Not enough power for a test";
                case READY -> "Ready to test";
            };
        }
    }

    public static ResearchStatus researchStatus(boolean built, boolean analyzer, boolean known, boolean open, boolean complete, boolean materials,
                                                int energy, int cost) {
        if (!built) return ResearchStatus.NOT_BUILT;
        if (!analyzer) return ResearchStatus.NO_ANALYZER;
        if (known) return ResearchStatus.KNOWN;
        if (!open) return ResearchStatus.LOCKED;
        if (!complete) return ResearchStatus.INCOMPLETE;
        if (!materials) return ResearchStatus.NO_MATERIALS;
        if (energy < cost) return ResearchStatus.NO_POWER;
        return ResearchStatus.READY;
    }

    /** Power one test uses with this many Research Analyzers (each after the first takes off {@code discountPercent}). */
    public static int testCost(int base, int analyzers, int discountPercent) {
        int off = Math.max(0, analyzers - 1) * Math.max(0, discountPercent);
        return Math.max(0, base * Math.max(25, 100 - off) / 100);
    }
}
