package datealive;

import java.util.ArrayList;
import java.util.List;

/**
 * Wizards: players who took a Realizer License and fight in a CR-Unit, as the AST do, instead of with spirit powers.
 *
 * Only the rules and the arithmetic live here (plain Java, no Minecraft), so they can be tested:
 *  - levels and the Wizard Tree (upgrades bought rank by rank, techniques learned in order);
 *  - Realizer Bandwidth: what a CR-Unit can run (its pieces and Bandwidth Coils) and what the Wizard can handle (her level and
 *    her Realizer Capacity ranks). She runs the smaller of the two, so a higher level needs better gear to show;
 *  - the four kinds of modules (Flight Thrusters, Territory Shielding, Weapon Overclock, Reiryoku Scanner) in three tiers,
 *    each costing bandwidth, so no suit can run everything at its best;
 *  - heat: the suit's (flight, Territory, techniques) and each weapon's (its shots). At the top it locks out until it cools;
 *  - the weapons and the techniques.
 *
 * WizardProgress, WizardSuit and WizardTechniques apply them in the game. The numbers come from the config
 * (config/datealive-common.toml, [wizard]); the switches from gamerules, per world.
 */
public final class Wizards {
    private Wizards() {}

    /** Heat is kept in hundredths of a heat point, so that a few points a second still add up tick by tick. */
    public static final int UNIT = 100;

    // =================================================================================================================
    // WHAT THERE IS
    // =================================================================================================================

    /** The upgrades bought with points, rank by rank. Realizer Capacity adds bandwidth; the others a percent. */
    public enum Branch {
        CAPACITY("Realizer Capacity", "bandwidth"),
        COOLING("Heat Sinks", "cooling"),
        TOLERANCE("Heat Tolerance", "heat capacity"),
        TERRITORY("Territory", "shield strength"),
        FIREPOWER("Firepower", "weapon damage"),
        MOBILITY("Thrusters", "flight speed");

        public final String title;
        /** What a rank changes, for "+8% cooling" / "+1 bandwidth". */
        public final String what;

        Branch(String title, String what) {
            this.title = title;
            this.what = what;
        }

        /** Its ranks add a flat amount (bandwidth), not a percent. */
        public boolean flat() {
            return this == CAPACITY;
        }

        /** "+1 bandwidth" or "+8% cooling", for this many ranks' worth. */
        public String effect(int amount) {
            return "+" + amount + (flat() ? " " : "% ") + what;
        }

        public static Branch of(String name) {
            for (Branch b : values()) if (b.name().equals(name)) return b;
            return null;
        }
    }

    /** The four kinds of modules a Wiring Suit runs, one of each at most. */
    public enum Kind {
        FLIGHT("Flight Thrusters", "flight"),
        TERRITORY("Territory Shielding", "territory"),
        OVERCLOCK("Weapon Overclock", "overclock"),
        SCANNER("Reiryoku Scanner", "scanner");

        public final String title;
        /** For item names: module_flight_2. */
        public final String id;

        Kind(String title, String id) {
            this.title = title;
            this.id = id;
        }

        public static Kind of(String id) {
            for (Kind k : values()) if (k.id.equals(id) || k.name().equals(id)) return k;
            return null;
        }
    }

    /** Techniques, in the order they're learned: each needs a module of its kind running (Emergency Vent needs none). */
    public enum Technique {
        VENT("Emergency Vent", null),
        BURST("Thruster Burst", Kind.FLIGHT),
        PULSE("Scanner Pulse", Kind.SCANNER),
        BIND("Territory Bind", Kind.TERRITORY),
        OVERDRIVE("Overdrive", Kind.OVERCLOCK),
        CRUSH("Territory Crush", Kind.TERRITORY);

        public final String title;
        public final Kind needs;

        Technique(String title, Kind needs) {
            this.title = title;
            this.needs = needs;
        }

        /** By its title ("Thruster Burst"), as the quick wheel and the cast keys know it. */
        public static Technique of(String title) {
            for (Technique t : values()) if (t.title.equals(title) || t.name().equals(title)) return t;
            return null;
        }
    }

    /** The Realizer weapons. */
    public enum Weapon {
        RIFLE("CR-Unit Laser Rifle"), MISSILE("Anti-Spirit Missile Launcher"), BLADE("Laser Blade"), SNIPER("CR-Unit Sniper Rifle"),
        BLASTER("Heavy Blaster");

        public final String title;

        Weapon(String title) { this.title = title; }
    }

    /** What a Reiryoku Scanner can pick up: tier I spirits, tier II also players and the AST, tier III also hostile mobs. */
    public enum Signal {
        SPIRIT(1), PLAYER(2), AST(2), HOSTILE(3), FISSURE(1);

        /** The scanner tier that first picks it up. */
        public final int tier;

        Signal(int tier) { this.tier = tier; }
    }

    public static String roman(int tier) {
        return switch (tier) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            default -> "-";
        };
    }

    // =================================================================================================================
    // THE RULES
    // =================================================================================================================

    /**
     * Levels and experience. Wizards learn by fighting: damage dealt with Realizer weapons, kills with them, techniques, and
     * damage their Territory takes for them.
     * @param xpPerDamage experience per point of damage dealt with a Realizer weapon
     * @param xpPerKill experience for a kill with one (a hostile mob)
     * @param xpPerSpiritKill experience for defeating a spirit with one
     * @param xpPerTechnique experience for each technique used
     * @param xpPerAbsorbed experience per point of damage the Territory absorbs
     * @param xpMultiplier percent, from the gamerule wizardXpMultiplier
     */
    public record Leveling(int maxLevel, int xpBase, int xpPerLevel, int xpPerDamage, int xpPerKill, int xpPerSpiritKill, int xpPerTechnique,
                           int xpPerAbsorbed, int xpMultiplier, boolean xpInCreative, int pointsPerLevel, int bonusPointEvery) {
        public static final Leveling DEFAULT = new Leveling(50, 80, 30, 2, 10, 60, 6, 1, 100, false, 1, 5);

        public Leveling withMultiplier(int percent) {
            return new Leveling(maxLevel, xpBase, xpPerLevel, xpPerDamage, xpPerKill, xpPerSpiritKill, xpPerTechnique, xpPerAbsorbed, percent,
                    xpInCreative, pointsPerLevel, bonusPointEvery);
        }

        int[] ints() {
            return new int[]{maxLevel, xpBase, xpPerLevel, xpPerDamage, xpPerKill, xpPerSpiritKill, xpPerTechnique, xpPerAbsorbed, xpMultiplier,
                    xpInCreative ? 1 : 0, pointsPerLevel, bonusPointEvery};
        }

        static Leveling read(Ints in) {
            return new Leveling(in.next(), in.next(), in.next(), in.next(), in.next(), in.next(), in.next(), in.next(), in.next(), in.bool(),
                    in.next(), in.next());
        }
    }

    /**
     * The Wizard Tree.
     * @param startingTechniques techniques every Wizard knows from the start (Emergency Vent)
     * @param firstLevel the level the first technique to learn needs at the earliest
     * @param lastLevel the level the last needs
     * @param costMin points the first costs; costMax the last
     * @param maxRank ranks in each upgrade; rankCost points per rank
     * @param perRank what each rank adds, in the order of {@link Branch} (bandwidth for CAPACITY, percent for the rest)
     */
    public record TreeRules(int startingTechniques, int firstLevel, int lastLevel, int costMin, int costMax, int maxRank, int rankCost, int[] perRank) {
        public static final TreeRules DEFAULT = new TreeRules(1, 8, 30, 1, 3, 5, 1, new int[]{1, 8, 8, 10, 6, 6});

        public int perRank(Branch b) { return perRank[b.ordinal()]; }

        int[] ints() {
            return concat(new int[]{startingTechniques, firstLevel, lastLevel, costMin, costMax, maxRank, rankCost}, perRank);
        }

        static TreeRules read(Ints in) {
            return new TreeRules(in.next(), in.next(), in.next(), in.next(), in.next(), in.next(), in.next(), in.array(Branch.values().length));
        }
    }

    /**
     * Realizer Bandwidth.
     * @param baseCapacity what a level-1 Wizard can handle
     * @param perLevelTenths what each level adds, in tenths (5: one more every two levels)
     * @param suit what a Wiring Suit (the chest piece) gives, by model (Mk I, II, III, DEM Mk II, DEM Mk III: see {@link #MODELS})
     * @param piece what each other CR-Unit piece worn (headgear, leg guards, thruster boots) adds, by its model
     * @param coil what one Bandwidth Coil adds
     * @param maxCoils how many coils a Wiring Suit takes, by model
     * @param cost what each module costs, kind by kind (in the order of {@link Kind}), tier I, II, III
     * @param recalibrateTicks how long the modules are offline after the loadout changes
     */
    public record Bandwidth(int baseCapacity, int perLevelTenths, int[] suit, int[] piece, int coil, int[] maxCoils, int[] cost, int recalibrateTicks) {
        public static final Bandwidth DEFAULT = new Bandwidth(6, 5, new int[]{8, 12, 16, 14, 18}, new int[]{1, 2, 3, 2, 3}, 2, new int[]{2, 2, 2, 2, 2},
                new int[]{4, 7, 10, 5, 8, 11, 3, 6, 9, 2, 3, 5}, 100);

        int[] ints() {
            return concat(concat(concat(concat(new int[]{baseCapacity, perLevelTenths}, suit), piece), concat(new int[]{coil}, maxCoils)),
                    concat(cost, new int[]{recalibrateTicks}));
        }

        static Bandwidth read(Ints in) {
            return new Bandwidth(in.next(), in.next(), in.array(MODELS), in.array(MODELS), in.next(), in.array(MODELS), in.array(12), in.next());
        }
    }

    /**
     * Heat. A suit (and a weapon) that reaches its top locks out until it has cooled to resumePercent: the suit's modules shut
     * down (the flight cuts out), the weapon stops firing.
     * @param enabled gamerule realizerHeat (off: no heat at all)
     * @param maxHeat heat points a suit holds before it locks out (Heat Tolerance adds to it); weapons hold 100
     * @param coolPerSecond heat points a suit sheds each second
     * @param activeCoolPercent how much of that it sheds while it's working hard (heat added in the last recentTicks)
     * @param flightHeat heat points a second of flying adds, by Flight Thrusters tier
     * @param territoryHeat heat points per point of damage the Territory absorbs
     * @param slowFall a suit that locks out (or vents) in the air gives slow falling until its wearer lands
     * @param weaponResumePercent an overheated weapon fires again once it has cooled to this
     */
    public record HeatRules(boolean enabled, int maxHeat, int coolPerSecond, int activeCoolPercent, int recentTicks, int resumePercent,
                            int[] flightHeat, int territoryHeat, boolean slowFall, int weaponResumePercent) {
        public static final HeatRules DEFAULT = new HeatRules(true, 100, 16, 50, 20, 30, new int[]{15, 12, 10}, 4, true, 40);

        public HeatRules withEnabled(boolean on) {
            return new HeatRules(on, maxHeat, coolPerSecond, activeCoolPercent, recentTicks, resumePercent, flightHeat, territoryHeat, slowFall, weaponResumePercent);
        }

        int[] ints() {
            return concat(concat(new int[]{enabled ? 1 : 0, maxHeat, coolPerSecond, activeCoolPercent, recentTicks, resumePercent}, flightHeat),
                    new int[]{territoryHeat, slowFall ? 1 : 0, weaponResumePercent});
        }

        static HeatRules read(Ints in) {
            return new HeatRules(in.bool(), in.next(), in.next(), in.next(), in.next(), in.next(), in.array(3), in.next(), in.bool(), in.next());
        }
    }

    /**
     * What the modules do, tier I, II, III.
     * @param flightSpeed flying speed in hundredths (5 = a creative player's)
     * @param shield the Territory's strength: damage it absorbs before it's down
     * @param regen what it gets back each second, in tenths of a point, once shieldDelay seconds have passed without a hit
     * @param overclockDamage percent more weapon damage; overclockSpeed percent shorter weapon cooldowns; overclockHeat percent
     *                        more heat per shot
     * @param scannerRange how far the scanner reaches, in blocks
     */
    public record Modules(int[] flightSpeed, int[] shield, int[] regen, int shieldDelay, int[] overclockDamage, int[] overclockSpeed,
                          int[] overclockHeat, int[] scannerRange) {
        public static final Modules DEFAULT = new Modules(new int[]{5, 7, 9}, new int[]{6, 10, 16}, new int[]{5, 10, 15}, 5,
                new int[]{15, 30, 45}, new int[]{10, 20, 30}, new int[]{20, 35, 50}, new int[]{24, 40, 64});

        int[] ints() {
            return concat(concat(concat(flightSpeed, shield), concat(regen, new int[]{shieldDelay})),
                    concat(concat(overclockDamage, overclockSpeed), concat(overclockHeat, scannerRange)));
        }

        static Modules read(Ints in) {
            return new Modules(in.array(3), in.array(3), in.array(3), in.next(), in.array(3), in.array(3), in.array(3), in.array(3));
        }
    }

    /**
     * The weapons, in the order of {@link Weapon}.
     * @param damage in tenths: a shot's damage (the missile launcher: its explosion's power; the blade: its hit's damage)
     * @param cooldown ticks between shots (the blade: none, it swings like a sword)
     * @param heat heat points a shot (or a blade's hit) adds, out of 100
     * @param cool heat points it sheds each second
     */
    public record Weapons(int[] damage, int[] cooldown, int[] heat, int[] cool) {
        public static final Weapons DEFAULT = new Weapons(new int[]{60, 25, 90, 140, 200}, new int[]{10, 60, 0, 30, 50},
                new int[]{14, 40, 12, 30, 45}, new int[]{18, 8, 12, 12, 10});

        int[] ints() {
            return concat(concat(damage, cooldown), concat(heat, cool));
        }

        static Weapons read(Ints in) {
            int n = Weapon.values().length;
            return new Weapons(in.array(n), in.array(n), in.array(n), in.array(n));
        }
    }

    /**
     * The techniques, in the order of {@link Technique}.
     * @param heat heat points each adds to the suit
     * @param cooldown seconds before it can be used again
     * @param ventPercent Emergency Vent: the share of the suit's top heat it dumps; ventSeconds: how long the modules are off
     * @param burstPower Thruster Burst: its speed, in tenths of a block a tick
     * @param pulseRadius Scanner Pulse: how far; pulseSeconds: how long what it finds glows
     * @param bindRadius Territory Bind: how far; bindSeconds: how long they're held
     * @param overdriveSeconds Overdrive: how long the weapons make no heat and deal overdriveDamage percent more; at its end the
     *                         suit takes overdriveAfterHeat
     * @param crushRadius Territory Crush: how far; crushDamage: the damage it does
     */
    public record Techniques(int[] heat, int[] cooldown, int ventPercent, int ventSeconds, int burstPower, int pulseRadius, int pulseSeconds,
                             int bindRadius, int bindSeconds, int overdriveSeconds, int overdriveDamage, int overdriveAfterHeat, int crushRadius,
                             int crushDamage) {
        public static final Techniques DEFAULT = new Techniques(new int[]{0, 12, 10, 25, 0, 45}, new int[]{30, 4, 20, 25, 60, 45},
                50, 2, 22, 48, 8, 6, 3, 8, 25, 40, 5, 10);

        public int heat(Technique t) { return heat[t.ordinal()]; }
        public int cooldown(Technique t) { return cooldown[t.ordinal()]; }

        int[] ints() {
            return concat(concat(heat, cooldown), new int[]{ventPercent, ventSeconds, burstPower, pulseRadius, pulseSeconds, bindRadius,
                    bindSeconds, overdriveSeconds, overdriveDamage, overdriveAfterHeat, crushRadius, crushDamage});
        }

        static Techniques read(Ints in) {
            int n = Technique.values().length;
            return new Techniques(in.array(n), in.array(n), in.next(), in.next(), in.next(), in.next(), in.next(), in.next(), in.next(),
                    in.next(), in.next(), in.next(), in.next(), in.next());
        }
    }

    /**
     * What a DEM Wiring Suit does besides its bandwidth: its Realizer hits harder, and it runs hot.
     * @param damagePercent percent more Realizer weapon damage while a Wizard wears a DEM Wiring Suit
     * @param coolingPercent percent of the usual cooling a DEM Wiring Suit sheds heat at
     */
    public record Dem(int damagePercent, int coolingPercent) {
        public static final Dem DEFAULT = new Dem(10, 75);

        int[] ints() {
            return new int[]{damagePercent, coolingPercent};
        }

        static Dem read(Ints in) {
            return new Dem(in.next(), in.next());
        }
    }

    /**
     * Everything together.
     * @param enabled gamerule wizardProgression; when it's off, every Wizard has every level's bandwidth and every technique at
     *                once (and every upgrade, if offMaxesUpgrades). Never the equipment: the CR-Unit, its modules and the weapons
     *                are still made at a Fabricator.
     * @param licenses gamerule realizerLicenses: whether players can become Wizards in this world
     * @param flight gamerule wizardFlight: whether Flight Thrusters let Wizards fly
     */
    public record Rules(boolean enabled, boolean offMaxesUpgrades, boolean licenses, boolean flight, Leveling leveling, TreeRules tree,
                        Bandwidth bandwidth, HeatRules heat, Modules modules, Weapons weapons, Techniques techniques, Dem dem) {
        public static final Rules DEFAULT = new Rules(true, true, true, true, Leveling.DEFAULT, TreeRules.DEFAULT, Bandwidth.DEFAULT,
                HeatRules.DEFAULT, Modules.DEFAULT, Weapons.DEFAULT, Techniques.DEFAULT, Dem.DEFAULT);

        /** The rules with the DEM perks at their defaults. */
        public Rules(boolean enabled, boolean offMaxesUpgrades, boolean licenses, boolean flight, Leveling leveling, TreeRules tree,
                     Bandwidth bandwidth, HeatRules heat, Modules modules, Weapons weapons, Techniques techniques) {
            this(enabled, offMaxesUpgrades, licenses, flight, leveling, tree, bandwidth, heat, modules, weapons, techniques, Dem.DEFAULT);
        }

        /** All of it as one line of numbers, to send to the players (their game doesn't have the server's config or gamerules). */
        public String encode() {
            int[] all = concat(new int[]{enabled ? 1 : 0, offMaxesUpgrades ? 1 : 0, licenses ? 1 : 0, flight ? 1 : 0}, leveling.ints());
            all = concat(all, tree.ints());
            all = concat(all, bandwidth.ints());
            all = concat(all, heat.ints());
            all = concat(all, modules.ints());
            all = concat(all, weapons.ints());
            all = concat(all, techniques.ints());
            all = concat(all, dem.ints());
            StringBuilder sb = new StringBuilder();
            for (int x : all) {
                if (sb.length() > 0) sb.append(',');
                sb.append(x);
            }
            return sb.toString();
        }

        /** The other way; DEFAULT for anything that doesn't read. */
        public static Rules decode(String s) {
            if (s == null || s.isEmpty()) return DEFAULT;
            try {
                String[] p = s.split(",");
                if (p.length != COUNT) return DEFAULT;
                int[] v = new int[p.length];
                for (int i = 0; i < p.length; i++) v[i] = Integer.parseInt(p[i].trim());
                Ints in = new Ints(v);
                Rules r = new Rules(in.bool(), in.bool(), in.bool(), in.bool(), Leveling.read(in), TreeRules.read(in), Bandwidth.read(in),
                        HeatRules.read(in), Modules.read(in), Weapons.read(in), Techniques.read(in), Dem.read(in));
                return in.done() ? r : DEFAULT;
            } catch (RuntimeException e) {
                return DEFAULT;
            }
        }

        static final int COUNT = 4 + 12 + (7 + 6) + (2 + 3 * MODELS + 1 + 12 + 1) + (6 + 3 + 3) + (3 * 3 + 1 + 3 * 4) + 5 * 4 + (6 + 6 + 12) + 2;
    }

    /** Reads the numbers back in order. */
    static final class Ints {
        private final int[] v;
        private int i;

        Ints(int[] v) { this.v = v; }

        int next() { return v[i++]; }
        boolean bool() { return next() == 1; }

        int[] array(int n) {
            int[] a = new int[n];
            for (int k = 0; k < n; k++) a[k] = next();
            return a;
        }

        boolean done() { return i == v.length; }
    }

    static int[] concat(int[] a, int[] b) {
        int[] out = new int[a.length + b.length];
        System.arraycopy(a, 0, out, 0, a.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }

    // =================================================================================================================
    // LEVELS
    // =================================================================================================================

    /** Experience from this level to the next (0 at the top). */
    public static int xpToNext(int level, Leveling l) {
        if (level >= l.maxLevel()) return 0;
        return Math.max(1, l.xpBase() + l.xpPerLevel() * (level - 1));
    }

    /** The points reaching this level gives. */
    public static int pointsAt(int level, Leveling l) {
        return l.pointsPerLevel() + (l.bonusPointEvery() > 0 && level % l.bonusPointEvery() == 0 ? 1 : 0);
    }

    /** Every point the levels up to this one give. */
    public static int earned(int level, Leveling l) {
        int p = 0;
        for (int lv = 2; lv <= level; lv++) p += pointsAt(lv, l);
        return p;
    }

    /** Experience after the world's multiplier. */
    public static int xp(double base, Leveling l) {
        return Math.max(0, (int) Math.round(base * l.xpMultiplier() / 100.0));
    }

    // =================================================================================================================
    // THE TREE
    // =================================================================================================================

    public static int starting(TreeRules t) {
        return Math.max(1, Math.min(Technique.values().length, t.startingTechniques()));
    }

    /** The level a technique needs (1 for the ones every Wizard knows): the first to learn firstLevel, the last lastLevel, the rest between. */
    public static int requiredLevel(Technique tech, TreeRules t) {
        int s = starting(t), n = Technique.values().length - s, i = tech.ordinal();
        if (i < s) return 1;
        if (n <= 1) return t.lastLevel();
        return t.firstLevel() + (int) Math.round((t.lastLevel() - t.firstLevel()) * (i - s) / (double) (n - 1));
    }

    /** The points a technique costs (0 for the ones every Wizard knows): the first to learn costMin, the last costMax, the rest between. */
    public static int cost(Technique tech, TreeRules t) {
        int s = starting(t), n = Technique.values().length - s, i = tech.ordinal();
        if (i < s) return 0;
        if (n <= 1) return t.costMax();
        return t.costMin() + (int) Math.round((t.costMax() - t.costMin()) * (i - s) / (double) (n - 1));
    }

    /** The multiplier a percent branch at this rank gives: 1.16 for two ranks of +8% cooling. */
    public static double multiplier(Branch b, int rank, TreeRules t) {
        return 1.0 + Math.max(0, rank) * t.perRank(b) / 100.0;
    }

    // =================================================================================================================
    // BANDWIDTH
    // =================================================================================================================

    /** What a Wizard of this level, with these Realizer Capacity ranks, can handle. */
    public static int capacity(int level, int capacityRanks, Rules r) {
        Bandwidth b = r.bandwidth();
        return b.baseCapacity() + Math.max(0, level - 1) * b.perLevelTenths() / 10 + Math.max(0, capacityRanks) * r.tree().perRank(Branch.CAPACITY);
    }

    /** What a module costs (0 for none). */
    public static int moduleCost(Kind k, int tier, Bandwidth b) {
        if (tier < 1 || tier > 3) return 0;
        return b.cost()[k.ordinal() * 3 + tier - 1];
    }

    // =================================================================================================================
    // CR-UNIT MODELS: the AST's Mk I, II, III, and DEM's Mk II and Mk III (DEM Industries' own line)
    // =================================================================================================================

    /** Models 1..5: Mk I, Mk II, Mk III, DEM Mk II, DEM Mk III (0: not a CR-Unit piece). */
    public static final int MODELS = 5;
    private static final String[] MODEL_NAMES = {"Mk I", "Mk II", "Mk III", "DEM Mk II", "DEM Mk III"};

    public static int model(int tier, boolean dem) {
        if (tier < 1 || tier > 3 || (dem && tier < 2)) return 0;
        return dem ? tier + 2 : tier;
    }

    public static int tierOf(int model) {
        return model < 1 || model > MODELS ? 0 : model <= 3 ? model : model - 2;
    }

    public static boolean dem(int model) {
        return model >= 4 && model <= MODELS;
    }

    public static String modelName(int model) {
        return model < 1 || model > MODELS ? "-" : MODEL_NAMES[model - 1];
    }

    /** How many coils a suit of this model takes. */
    public static int maxCoils(int suitModel, Bandwidth b) {
        return suitModel < 1 || suitModel > MODELS ? 0 : b.maxCoils()[suitModel - 1];
    }

    /**
     * What a CR-Unit can run: its Wiring Suit's own, each other piece worn (0 for none), and its coils (never more than it takes).
     * Everything by model. No Wiring Suit (0): nothing.
     */
    public static int suitBandwidth(int suitModel, int[] otherPieces, int coils, Bandwidth b) {
        if (suitModel < 1 || suitModel > MODELS) return 0;
        int total = b.suit()[suitModel - 1];
        for (int m : otherPieces) if (m >= 1 && m <= MODELS) total += b.piece()[m - 1];
        return total + Math.max(0, Math.min(coils, maxCoils(suitModel, b))) * b.coil();
    }

    // =================================================================================================================
    // HEAT
    // =================================================================================================================

    /** A suit's top heat (units) with these Heat Tolerance ranks. */
    public static int maxHeat(int toleranceRanks, Rules r) {
        return (int) Math.round(r.heat().maxHeat() * UNIT * multiplier(Branch.TOLERANCE, toleranceRanks, r.tree()));
    }

    /** Units a suit sheds a tick with these Heat Sinks ranks, working hard or not. */
    public static int suitCooling(int coolingRanks, boolean working, Rules r) {
        return suitCooling(coolingRanks, working, false, r);
    }

    /** ...and a DEM Wiring Suit sheds it at the DEM cooling percent. */
    public static int suitCooling(int coolingRanks, boolean working, boolean dem, Rules r) {
        double c = r.heat().coolPerSecond() * UNIT / 20.0 * multiplier(Branch.COOLING, coolingRanks, r.tree());
        if (working) c = c * r.heat().activeCoolPercent() / 100.0;
        if (dem) c = c * Math.max(0, r.dem().coolingPercent()) / 100.0;
        return (int) Math.round(c);
    }

    /** Units a tick of flying adds, with these thrusters. */
    public static int flightHeat(int tier, Rules r) {
        if (tier < 1 || tier > 3) return 0;
        return r.heat().flightHeat()[tier - 1] * UNIT / 20;
    }

    /** Units absorbing this much damage adds. */
    public static int territoryHeat(float absorbed, Rules r) {
        return absorbed <= 0 ? 0 : Math.round(absorbed * r.heat().territoryHeat() * UNIT);
    }

    /** Units a weapon sheds a tick, with these Heat Sinks ranks. */
    public static int weaponCooling(Weapon w, int coolingRanks, Rules r) {
        return (int) Math.round(r.weapons().cool()[w.ordinal()] * UNIT / 20.0 * multiplier(Branch.COOLING, coolingRanks, r.tree()));
    }

    /** A weapon's top heat (units): always 100 points. */
    public static int weaponMax() {
        return 100 * UNIT;
    }

    // =================================================================================================================
    // MODULES AND WEAPONS
    // =================================================================================================================

    private static int at(int[] a, int tier) {
        return tier < 1 || tier > 3 ? 0 : a[tier - 1];
    }

    /** Flying speed (the vanilla number: 0.05 is a creative player's) with these thrusters and Thrusters ranks. */
    public static float flightSpeed(int tier, int mobilityRanks, Rules r) {
        return (float) (at(r.modules().flightSpeed(), tier) / 100.0 * multiplier(Branch.MOBILITY, mobilityRanks, r.tree()));
    }

    /** The Territory's strength, in tenths of a point of damage, with these Territory ranks (0 without the module). */
    public static int shield(int tier, int territoryRanks, Rules r) {
        return (int) Math.round(at(r.modules().shield(), tier) * 10 * multiplier(Branch.TERRITORY, territoryRanks, r.tree()));
    }

    /** What it gets back a second, in tenths. */
    public static int regen(int tier, Rules r) {
        return at(r.modules().regen(), tier);
    }

    /** A shot's damage (the missile launcher: its explosion's power) with this overclock, these Firepower ranks, in Overdrive or not. */
    public static float damage(Weapon w, int overclockTier, int firepowerRanks, boolean overdrive, Rules r) {
        return damage(w, overclockTier, firepowerRanks, overdrive, false, r);
    }

    /** ...and in a DEM Wiring Suit, the DEM damage bonus on top (added to the overclock's, like Overdrive's). */
    public static float damage(Weapon w, int overclockTier, int firepowerRanks, boolean overdrive, boolean dem, Rules r) {
        double d = r.weapons().damage()[w.ordinal()] / 10.0;
        double bonus = at(r.modules().overclockDamage(), overclockTier) / 100.0 + (overdrive ? r.techniques().overdriveDamage() / 100.0 : 0)
                + (dem ? Math.max(0, r.dem().damagePercent()) / 100.0 : 0);
        if (w == Weapon.MISSILE) return (float) Math.min(d * 2, d * (1.0 + (bonus + (multiplier(Branch.FIREPOWER, firepowerRanks, r.tree()) - 1)) / 2));
        return (float) (d * (1.0 + bonus) * multiplier(Branch.FIREPOWER, firepowerRanks, r.tree()));
    }

    /** Ticks between shots with this overclock (at least 1 for a weapon that has any). */
    public static int cooldown(Weapon w, int overclockTier, Rules r) {
        int c = r.weapons().cooldown()[w.ordinal()];
        if (c <= 0) return 0;
        return Math.max(1, (int) Math.round(c * (1.0 - at(r.modules().overclockSpeed(), overclockTier) / 100.0)));
    }

    /** Units a shot adds with this overclock (none in Overdrive). */
    public static int shotHeat(Weapon w, int overclockTier, boolean overdrive, Rules r) {
        if (overdrive) return 0;
        return (int) Math.round(r.weapons().heat()[w.ordinal()] * UNIT * (1.0 + at(r.modules().overclockHeat(), overclockTier) / 100.0));
    }

    /** How far a scanner of this tier reaches. */
    public static int scannerRange(int tier, Rules r) {
        return at(r.modules().scannerRange(), tier);
    }

    /** Whether a scanner of this tier picks this up. */
    public static boolean scans(int tier, Signal s) {
        return tier >= s.tier;
    }

    // =================================================================================================================
    // FOR THE SCREENS
    // =================================================================================================================

    /** One line on what a module of this tier does, for tooltips and the loadout screen. */
    public static String describe(Kind k, int tier, Rules r) {
        if (tier < 1 || tier > 3) return "";
        Modules m = r.modules();
        return switch (k) {
            case FLIGHT -> "Flight, speed " + m.flightSpeed()[tier - 1] + ", " + r.heat().flightHeat()[tier - 1] + " heat/s";
            case TERRITORY -> "Absorbs " + m.shield()[tier - 1] + " damage, back " + m.regen()[tier - 1] / 10.0 + "/s";
            case OVERCLOCK -> "+" + m.overclockDamage()[tier - 1] + "% damage, -" + m.overclockSpeed()[tier - 1] + "% cooldown, +"
                    + m.overclockHeat()[tier - 1] + "% heat";
            case SCANNER -> "Reiryoku within " + m.scannerRange()[tier - 1] + " blocks" + (tier >= 3 ? ", all hostiles" : tier >= 2 ? ", players, AST" : "");
        };
    }

    /** Which techniques a player can see: the ones she knows. (The cast checks the rest.) */
    public static List<String> titles(List<Technique> known) {
        List<String> out = new ArrayList<>();
        for (Technique t : known) out.add(t.title);
        return out;
    }
}
