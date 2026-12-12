package datealive;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The custom CR-Unit (docs/33), as plain rules: built in the Zero-G Foundry from parts that set how it performs (a frame for
 * each piece, a reactor and a Realizer Core in the Wiring Suit, thrusters in the boots) and a look its owner designs (visor,
 * crest, shoulders, emblem, back, knees, skirt, heels, toes, and three colours). Each piece keeps the whole design; what a
 * piece gives comes from its own part of it. No game classes here, so the tests can run it as it is.
 */
public final class CustomSuit {
    private CustomSuit() {}

    // ================================================================================================================ the pieces
    public enum Piece {
        HELMET("Headgear"), SUIT("Wiring Suit"), LEGS("Leg Guards"), BOOTS("Thruster Boots");

        public final String title;

        Piece(String title) {
            this.title = title;
        }

        public static Piece of(int i) {
            Piece[] v = values();
            return i >= 0 && i < v.length ? v[i] : null;
        }
    }

    // ================================================================================================================ the parts
    public enum Frame {
        LIGHT("Light"), BALANCED("Balanced"), HEAVY("Heavy");

        public final String title;

        Frame(String title) {
            this.title = title;
        }
    }

    public enum Reactor {
        STANDARD("Standard"), OVERCHARGED("Overcharged"), MONOCRYSTAL("Monocrystal");

        public final String title;

        Reactor(String title) {
            this.title = title;
        }
    }

    public enum Thrusters {
        VECTOR("Vector"), BURST("Burst"), CRUISE("Cruise");

        public final String title;

        Thrusters(String title) {
            this.title = title;
        }
    }

    /** The Realizer Cores, each with its power (its name on the quick wheel). */
    public enum Core {
        LANCE("Lance", "◆ Monocrystal Lance"), AEGIS("Aegis", "◆ Aegis Dome"), PHANTOM("Phantom", "◆ Phantom Blink"), GRAVITON("Graviton", "◆ Graviton Well");

        public final String title, power;

        Core(String title, String power) {
            this.title = title;
            this.power = power;
        }

        /** The core whose power has this name (or the core's own name); null for none. */
        public static Core ofPower(String name) {
            if (name == null) return null;
            for (Core c : values()) if (c.power.equals(name) || c.name().equals(name)) return c;
            return null;
        }
    }

    /** What a Foundry makes on its first page: the parts, as items. */
    public enum Part {
        LIGHT_FRAME("light_frame_plating", "Light Frame Plating", 4), BALANCED_FRAME("balanced_frame_plating", "Balanced Frame Plating", 4),
        HEAVY_FRAME("heavy_frame_plating", "Heavy Frame Plating", 4),
        STANDARD_REACTOR("standard_reactor", "Standard Reactor", 1), OVERCHARGED_REACTOR("overcharged_reactor", "Overcharged Reactor", 1),
        MONOCRYSTAL_REACTOR("monocrystal_reactor", "Monocrystal Reactor", 1),
        VECTOR_THRUSTERS("vector_thrusters", "Vector Thrusters", 1), BURST_THRUSTERS("burst_thrusters", "Burst Thrusters", 1),
        CRUISE_THRUSTERS("cruise_thrusters", "Cruise Thrusters", 1),
        LANCE_CORE("lance_core", "Lance Core", 1), AEGIS_CORE("aegis_core", "Aegis Core", 1), PHANTOM_CORE("phantom_core", "Phantom Core", 1),
        GRAVITON_CORE("graviton_core", "Graviton Core", 1);

        /** Its item id (datealive:...), its name, how many one making gives. */
        public final String id, title;
        public final int makes;

        Part(String id, String title, int makes) {
            this.id = id;
            this.title = title;
            this.makes = makes;
        }

        public static Part of(int i) {
            Part[] v = values();
            return i >= 0 && i < v.length ? v[i] : null;
        }

        public static Part frame(Frame f) { return values()[f.ordinal()]; }
        public static Part reactor(Reactor r) { return values()[3 + r.ordinal()]; }
        public static Part thrusters(Thrusters t) { return values()[6 + t.ordinal()]; }
        public static Part core(Core c) { return values()[9 + c.ordinal()]; }
    }

    /** What making each part takes from the maker's inventory ("count item_id"), by Part. */
    public static final List<List<String>> MATERIALS = List.of(
            List.of("2 datealive:adeptus_grade_alloy", "2 datealive:steel_ingot", "1 datealive:monocrystal_shard"),
            List.of("3 datealive:adeptus_grade_alloy", "2 datealive:steel_ingot", "2 datealive:bandersnatch_plating"),
            List.of("4 datealive:adeptus_grade_alloy", "1 datealive:steel_block", "4 datealive:bandersnatch_plating"),
            List.of("1 datealive:condensed_reiryoku_cell", "4 datealive:realizite_ingot", "2 datealive:realizer_circuit"),
            List.of("2 datealive:condensed_reiryoku_cell", "4 datealive:realizite_ingot", "4 datealive:realizer_circuit", "1 datealive:quantum_battery_cell"),
            List.of("1 datealive:condensed_reiryoku_cell", "4 datealive:realizite_ingot", "2 datealive:realizer_circuit", "8 datealive:monocrystal_shard"),
            List.of("4 datealive:realizite_ingot", "2 datealive:shuttle_hull_plating", "2 datealive:realizer_circuit"),
            List.of("4 datealive:realizite_ingot", "2 datealive:shuttle_hull_plating", "2 datealive:realizer_circuit", "2 minecraft:blaze_rod"),
            List.of("4 datealive:realizite_ingot", "2 datealive:shuttle_hull_plating", "2 datealive:realizer_circuit", "4 datealive:monocrystal_shard"),
            List.of("1 datealive:dem_data_core", "6 datealive:monocrystal_shard", "2 datealive:realizer_circuit"),
            List.of("1 datealive:dem_data_core", "1 datealive:bandersnatch_core", "4 datealive:realizite_ingot", "2 datealive:realizer_circuit"),
            List.of("1 datealive:dem_data_core", "2 minecraft:ender_pearl", "4 datealive:monocrystal_shard", "2 datealive:realizer_circuit"),
            List.of("1 datealive:dem_data_core", "4 minecraft:crying_obsidian", "4 datealive:realizite_ingot", "2 datealive:realizer_circuit"));

    // ================================================================================================================ the look
    /** The 16 dye colours, in the game's order (DyeColor), with the colour each tints the suit. */
    public static final String[] DYES = {"White", "Orange", "Magenta", "Light Blue", "Yellow", "Lime", "Pink", "Gray", "Light Gray", "Cyan",
            "Purple", "Blue", "Brown", "Green", "Red", "Black"};
    public static final int[] DYE_RGB = {0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA, 0x474F52, 0x9D9D97, 0x169C9C,
            0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21};

    /** What can be chosen, the piece it's on, and its choices. */
    public enum Option {
        VISOR(Piece.HELMET, "Visor", "Glass", "Solid", "Twin-eye", "Open"),
        CREST(Piece.HELMET, "Crest", "None", "Blade fin", "Antennas", "Horn"),
        SHOULDERS(Piece.SUIT, "Shoulders", "None", "Rounded", "Angular", "Winged"),
        EMBLEM(Piece.SUIT, "Emblem", "None", "AST", "DEM", "Ratatoskr", "Core window"),
        BACK(Piece.SUIT, "Back", "None", "Thruster pack", "Wing fins"),
        KNEES(Piece.LEGS, "Knees", "None", "Plates", "Spikes"),
        SKIRT(Piece.LEGS, "Skirt", "None", "Armour skirt"),
        HEELS(Piece.BOOTS, "Heels", "Small", "Big"),
        TOES(Piece.BOOTS, "Toes", "Rounded", "Pointed");

        public final Piece piece;
        public final String title;
        public final String[] choices;

        Option(Piece piece, String title, String... choices) {
            this.piece = piece;
            this.title = title;
            this.choices = choices;
        }

        /** The bone (in the model) that shows choice {@code c}: visor_0, crest_2, ... */
        public String bone(int c) {
            return name().toLowerCase(Locale.ROOT) + "_" + c;
        }

        public static List<Option> on(Piece p) {
            List<Option> out = new ArrayList<>();
            for (Option o : values()) if (o.piece == p) out.add(o);
            return out;
        }
    }

    /** The colours: main (the plates), trim (edges, emblem), glow (lights, lenses). */
    public enum Colour {
        MAIN("Main"), TRIM("Trim"), GLOW("Glow");

        public final String title;

        Colour(String title) {
            this.title = title;
        }
    }

    /** A look: a choice for each Option (its index in Option.values()) and a dye for each Colour. */
    public record Look(int[] choices, int[] colours) {
        /** White plates, blue trim, light blue lights: a glass visor, no crest, rounded shoulders, the AST's emblem, a pack. */
        public static final Look DEFAULT = new Look(new int[]{0, 0, 1, 1, 1, 1, 0, 0, 0}, new int[]{0, 11, 3});

        public Look {
            int[] c = new int[Option.values().length];
            for (int i = 0; i < c.length; i++) {
                int v = choices != null && i < choices.length ? choices[i] : 0;
                c[i] = v >= 0 && v < Option.values()[i].choices.length ? v : 0;
            }
            int[] k = new int[Colour.values().length];
            for (int i = 0; i < k.length; i++) {
                int v = colours != null && i < colours.length ? colours[i] : DEFAULT_COLOURS[i];
                k[i] = v >= 0 && v < DYES.length ? v : DEFAULT_COLOURS[i];
            }
            choices = c;
            colours = k;
        }

        public int choice(Option o) {
            return choices[o.ordinal()];
        }

        public int dye(Colour c) {
            return colours[c.ordinal()];
        }

        public int rgb(Colour c) {
            return DYE_RGB[dye(c)];
        }

        /** The same with {@code o} stepped by {@code by} (wrapping round). */
        public Look step(Option o, int by) {
            int[] c = choices.clone();
            int n = o.choices.length;
            c[o.ordinal()] = Math.floorMod(c[o.ordinal()] + by, n);
            return new Look(c, colours);
        }

        public Look step(Colour k, int by) {
            int[] c = colours.clone();
            c[k.ordinal()] = Math.floorMod(c[k.ordinal()] + by, DYES.length);
            return new Look(choices, c);
        }

        /** Whether the model's bone of this name is shown with this look (bones that aren't any choice always are). */
        public boolean shows(String bone, Thrusters thrusters) {
            if (bone == null) return true;
            for (Option o : Option.values()) {
                String prefix = o.name().toLowerCase(Locale.ROOT) + "_";
                if (!bone.startsWith(prefix)) continue;
                String rest = bone.substring(prefix.length());
                int end = 0;
                while (end < rest.length() && Character.isDigit(rest.charAt(end))) end++;
                if (end == 0) return true;
                int c = Integer.parseInt(rest.substring(0, end));
                if (c != choice(o)) return false;
                String after = rest.substring(end);                              // the pack's shape follows the thrusters
                if (o == Option.BACK && after.matches("_(vector|burst|cruise)(_.*)?")) {
                    String t = "_" + thrusters.name().toLowerCase(Locale.ROOT);
                    return after.equals(t) || after.startsWith(t + "_");
                }
                return true;
            }
            return true;
        }

        public String format() {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < choices.length; i++) sb.append(i == 0 ? "" : ".").append(choices[i]);
            sb.append("/");
            for (int i = 0; i < colours.length; i++) sb.append(i == 0 ? "" : ".").append(colours[i]);
            return sb.toString();
        }

        /** A look read back (anything that doesn't read: the default for that bit). */
        public static Look parse(String s) {
            if (s == null || s.isEmpty()) return DEFAULT;
            String[] halves = s.split("/", -1);
            int[] c = numbers(halves[0]), k = halves.length > 1 ? numbers(halves[1]) : DEFAULT.colours;
            if (c == null) c = DEFAULT.choices;
            if (k == null) k = DEFAULT.colours;
            return new Look(c, k);
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Look l && java.util.Arrays.equals(choices, l.choices) && java.util.Arrays.equals(colours, l.colours);
        }

        @Override
        public int hashCode() {
            return java.util.Arrays.hashCode(choices) * 31 + java.util.Arrays.hashCode(colours);
        }

        @Override
        public String toString() {
            return format();
        }
    }

    static final int[] DEFAULT_COLOURS = {0, 11, 3};

    /** A bone that keeps its texture's own colours (joints, the dark under the visor). */
    public static final int KEEP = 3, INHERIT = -1;

    /**
     * Which colour a model bone takes, by the end of its name: _m main, _t trim, _g glow (drawn lit), _k its own; anything else
     * takes its parent's ({@link #INHERIT}).
     */
    public static int tint(String bone) {
        if (bone == null || bone.length() < 3 || bone.charAt(bone.length() - 2) != '_') return INHERIT;
        return switch (bone.charAt(bone.length() - 1)) {
            case 'm' -> Colour.MAIN.ordinal();
            case 't' -> Colour.TRIM.ordinal();
            case 'g' -> Colour.GLOW.ordinal();
            case 'k' -> KEEP;
            default -> INHERIT;
        };
    }

    static int[] numbers(String s) {
        if (s == null || s.isEmpty()) return null;
        String[] p = s.split("\\.");
        int[] out = new int[p.length];
        for (int i = 0; i < p.length; i++) {
            try {
                out[i] = Integer.parseInt(p[i].trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return out;
    }

    // ================================================================================================================ a design
    /** The whole suit: its parts and its look. A piece keeps all of it. */
    public record Design(Frame frame, Reactor reactor, Thrusters thrusters, Core core, Look look) {
        public static final Design DEFAULT = new Design(Frame.BALANCED, Reactor.STANDARD, Thrusters.VECTOR, Core.LANCE, Look.DEFAULT);

        public Design {
            if (frame == null) frame = Frame.BALANCED;
            if (reactor == null) reactor = Reactor.STANDARD;
            if (thrusters == null) thrusters = Thrusters.VECTOR;
            if (core == null) core = Core.LANCE;
            if (look == null) look = Look.DEFAULT;
        }

        public Design with(Look l) {
            return new Design(frame, reactor, thrusters, core, l);
        }

        public Design with(Frame f) {
            return new Design(f, reactor, thrusters, core, look);
        }

        public Design with(Reactor r) {
            return new Design(frame, r, thrusters, core, look);
        }

        public Design with(Thrusters t) {
            return new Design(frame, reactor, t, core, look);
        }

        public Design with(Core c) {
            return new Design(frame, reactor, thrusters, c, look);
        }

        /** "B.S.V.L|1.0.1.1.1.1.0.0.0/0.11.3": the parts' first letters, then the look. */
        public String format() {
            return frame.name().charAt(0) + "." + reactor.name().charAt(0) + "." + thrusters.name().charAt(0) + "." + core.name().charAt(0) + "|" + look.format();
        }

        /** A design read back; null when its parts don't read. */
        public static Design parse(String s) {
            if (s == null) return null;
            String[] halves = s.split("\\|", 2);
            String[] p = halves[0].split("\\.");
            if (p.length != 4) return null;
            Frame f = letter(Frame.values(), p[0]);
            Reactor r = letter(Reactor.values(), p[1]);
            Thrusters t = letter(Thrusters.values(), p[2]);
            Core c = letter(Core.values(), p[3]);
            if (f == null || r == null || t == null || c == null) return null;
            return new Design(f, r, t, c, Look.parse(halves.length > 1 ? halves[1] : ""));
        }

        static <E extends Enum<E>> E letter(E[] values, String s) {
            if (s == null || s.length() != 1) return null;
            for (E e : values) if (e.name().charAt(0) == s.charAt(0)) return e;
            return null;
        }
    }

    /** The parts a piece of this design is built from: its frame's plating, and the suit's reactor and core or the boots' thrusters. */
    public static List<Part> parts(Piece piece, Design d, FoundryRules r) {
        List<Part> out = new ArrayList<>();
        int plating = Math.max(0, r.plating()[piece.ordinal()]);
        for (int i = 0; i < plating; i++) out.add(Part.frame(d.frame()));
        if (piece == Piece.SUIT) {
            out.add(Part.reactor(d.reactor()));
            out.add(Part.core(d.core()));
        }
        if (piece == Piece.BOOTS) out.add(Part.thrusters(d.thrusters()));
        return out;
    }

    /** As "count id" lines for the inventory (Workshop-style), merged. */
    public static List<String> partLines(Piece piece, Design d, FoundryRules r) {
        int[] counts = new int[Part.values().length];
        for (Part p : parts(piece, d, r)) counts[p.ordinal()]++;
        List<String> out = new ArrayList<>();
        for (Part p : Part.values()) if (counts[p.ordinal()] > 0) out.add(counts[p.ordinal()] + " " + DateALiveMod_ID + ":" + p.id);
        return out;
    }

    static final String DateALiveMod_ID = "datealive";

    // ================================================================================================================ the numbers
    /**
     * @param suitBandwidth what a custom Wiring Suit runs by itself
     * @param pieceBandwidth what each other custom piece worn adds
     * @param frameArmor armour by frame (light, balanced, heavy), each as headgear, suit, legs, boots: 12 numbers
     * @param frameToughness toughness of each piece, by frame
     * @param frameKnockback knockback resistance of each piece in hundredths, by frame
     * @param frameSpeed a full set's walking speed in percent more (or less), by frame (each piece gives a quarter)
     * @param frameTerritory the Territory's strength in percent, by the Wiring Suit's frame
     * @param reactorBandwidth bandwidth a reactor adds
     * @param reactorHeat heat a reactor lets the suit hold on top
     * @param reactorCooling how fast the suit sheds heat, in percent, by reactor
     * @param thrusterSpeed flight speed in percent, by the boots' thrusters
     * @param thrusterHeat flight heat in percent, by the boots' thrusters
     */
    public record SuitRules(int suitBandwidth, int pieceBandwidth, int[] frameArmor, int[] frameToughness, int[] frameKnockback,
                            int[] frameSpeed, int[] frameTerritory, int[] reactorBandwidth, int[] reactorHeat, int[] reactorCooling,
                            int[] thrusterSpeed, int[] thrusterHeat) {
        public static final SuitRules DEFAULT = new SuitRules(18, 3,
                new int[]{5, 12, 8, 5, 6, 14, 10, 6, 7, 16, 12, 7}, new int[]{4, 6, 8}, new int[]{0, 10, 20},
                new int[]{15, 0, -10}, new int[]{90, 110, 140},
                new int[]{0, 4, 2}, new int[]{0, 0, 20}, new int[]{100, 75, 150},
                new int[]{110, 130, 100}, new int[]{100, 125, 70});
    }

    public static int armor(Piece p, Frame f, SuitRules r) {
        return Math.max(0, r.frameArmor()[f.ordinal() * 4 + p.ordinal()]);
    }

    public static int toughness(Frame f, SuitRules r) {
        return Math.max(0, r.frameToughness()[f.ordinal()]);
    }

    public static double knockback(Frame f, SuitRules r) {
        return Math.max(0, r.frameKnockback()[f.ordinal()]) / 100.0;
    }

    /** One piece's share of its frame's speed, as a fraction to multiply by (ADD_MULTIPLIED_BASE): +15% a set is +0.0375 a piece. */
    public static double speed(Frame f, SuitRules r) {
        return r.frameSpeed()[f.ordinal()] / 400.0;
    }

    /**
     * What a custom Wiring Suit runs: its own, its reactor's, each other custom piece worn, what any other CR-Unit pieces worn
     * add ({@code otherBandwidth}, worked out by their models), and its coils (as many as a Mk III Wiring Suit takes).
     */
    public static int bandwidth(Reactor reactor, int customPieces, int otherBandwidth, int coils, int coilEach, int maxCoils, SuitRules r) {
        return Math.max(0, r.suitBandwidth() + r.reactorBandwidth()[reactor.ordinal()] + Math.max(0, customPieces) * r.pieceBandwidth()
                + Math.max(0, otherBandwidth) + Math.max(0, Math.min(coils, maxCoils)) * coilEach);
    }

    public static int maxHeatBonus(Reactor reactor, SuitRules r) {
        return r.reactorHeat()[reactor.ordinal()];
    }

    public static int coolingPercent(Reactor reactor, SuitRules r) {
        return Math.max(0, r.reactorCooling()[reactor.ordinal()]);
    }

    public static int flightSpeedPercent(Thrusters t, SuitRules r) {
        return Math.max(0, r.thrusterSpeed()[t.ordinal()]);
    }

    public static int flightHeatPercent(Thrusters t, SuitRules r) {
        return Math.max(0, r.thrusterHeat()[t.ordinal()]);
    }

    public static int territoryPercent(Frame f, SuitRules r) {
        return Math.max(0, r.frameTerritory()[f.ordinal()]);
    }

    /** What the designer says a whole suit of this design does (four short lines). */
    public static List<String> summary(Design d, SuitRules r, PowerRules pr) {
        int armor = 0;
        for (Piece p : Piece.values()) armor += armor(p, d.frame(), r);
        int speed = r.frameSpeed()[d.frame().ordinal()];
        List<String> out = new ArrayList<>();
        out.add("Armour " + armor + ", toughness " + toughness(d.frame(), r) * 4 + (speed == 0 ? "" : ", speed " + (speed > 0 ? "+" : "") + speed + "%"));
        out.add("Bandwidth " + bandwidth(d.reactor(), 3, 0, 0, 0, 0, r) + " (+ coils); Territory " + territoryPercent(d.frame(), r) + "%");
        int heat = maxHeatBonus(d.reactor(), r);
        out.add("Cools " + coolingPercent(d.reactor(), r) + "%" + (heat > 0 ? ", holds +" + heat + " heat" : "") + "; flight "
                + flightSpeedPercent(d.thrusters(), r) + "% speed, " + flightHeatPercent(d.thrusters(), r) + "% heat");
        out.add(d.core().power + ": " + powerWords(d.core(), pr));
        return out;
    }

    // ================================================================================================================ the Foundry
    /**
     * @param plating frame plating a piece takes: headgear, suit, legs, boots
     * @param partSeconds how long making a part takes
     * @param pieceSeconds how long building a piece takes
     */
    public record FoundryRules(int capacity, int maxInput, int fePerTick, int partSeconds, int pieceSeconds, int[] plating) {
        public static final FoundryRules DEFAULT = new FoundryRules(500_000, 4_000, 400, 30, 60, new int[]{2, 4, 3, 2});
    }

    /** What the Foundry's status line says, in the order you'd fix things. */
    public enum Status {
        IDLE("Ready: make a part or design a suit"), NOT_IN_ORBIT("Only works in orbit (zero gravity)"),
        NO_POWER("Waiting for power"), WORKING("Working"), OUTPUT_FULL("Take out what it made first"), DONE("Done: take it out");

        public final String text;

        Status(String text) {
            this.text = text;
        }
    }

    /** Why it can't start a job, or null if it can (it may wait for power once started). */
    public static String refusal(boolean inOrbit, boolean anywhere, boolean busy, boolean outputFree, boolean hasMaterials, boolean wizard, boolean piece) {
        if (!inOrbit && !anywhere) return Status.NOT_IN_ORBIT.text;
        if (busy) return "It's already working on something";
        if (!outputFree) return Status.OUTPUT_FULL.text;
        if (piece && !wizard) return "Only a licensed Wizard can build a CR-Unit";
        if (!hasMaterials) return piece ? "You're missing parts for it (make them on the Fabricate page)" : "You're missing materials for it";
        return null;
    }

    // ================================================================================================================ the powers
    /**
     * Each Realizer Core's power: heat (units of 1%), recharge (seconds), and its own numbers.
     *
     * @param lance heat, recharge, damage, range (blocks), how many it goes through
     * @param aegis heat, recharge, seconds, radius
     * @param phantom heat, recharge, distance (blocks), ticks untouchable after
     * @param graviton heat, recharge, range (blocks), radius, seconds it pulls, damage of the slam
     */
    public record PowerRules(int[] lance, int[] aegis, int[] phantom, int[] graviton) {
        public static final PowerRules DEFAULT = new PowerRules(new int[]{35, 12, 24, 32, 5}, new int[]{40, 30, 8, 5}, new int[]{20, 6, 12, 20},
                new int[]{45, 25, 24, 7, 3, 10});

        public int[] of(Core c) {
            return switch (c) {
                case LANCE -> lance;
                case AEGIS -> aegis;
                case PHANTOM -> phantom;
                case GRAVITON -> graviton;
            };
        }

        public int heat(Core c) {
            return Math.max(0, of(c)[0]);
        }

        public int recharge(Core c) {
            return Math.max(0, of(c)[1]);
        }
    }

    public static String powerWords(Core c, PowerRules r) {
        int[] n = r.of(c);
        return switch (c) {
            case LANCE -> n[2] + " damage in a line " + n[3] + " blocks long, through " + n[4];
            case AEGIS -> "a dome " + n[3] + " blocks round for " + n[2] + " s: stops shots, pushes enemies out";
            case PHANTOM -> "a " + n[2] + "-block blink, untouchable for " + (n[3] / 20.0 == Math.floor(n[3] / 20.0) ? String.valueOf(n[3] / 20) : String.valueOf(n[3] / 20.0)) + " s";
            case GRAVITON -> "pulls in everything within " + n[3] + " blocks for " + n[4] + " s, then " + n[5] + " damage";
        } + " (" + n[0] + " heat, " + n[1] + " s)";
    }

    /**
     * The Graviton Well's pull on something {@code dx, dy, dz} from its middle, as a velocity toward it: stronger nearer the edge,
     * so everything arrives together, never more than 0.6 a tick, and none at the very middle.
     */
    public static double[] pull(double dx, double dy, double dz, double radius) {
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d < 0.5 || d > radius) return new double[]{0, 0, 0};
        double k = Math.min(0.6, 0.12 + 0.4 * d / Math.max(1, radius)) / d;
        return new double[]{-dx * k, -dy * k, -dz * k};
    }

    /** The Aegis Dome's push on something {@code dx, dz} from its middle: out along the ground, 0.5 a tick (none at the middle). */
    public static double[] push(double dx, double dz) {
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d < 1.0E-3) return new double[]{0.5, 0};
        return new double[]{dx / d * 0.5, dz / d * 0.5};
    }
}
