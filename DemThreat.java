package datealive;

import java.util.ArrayList;
import java.util.List;

/**
 * DEM Industries' attention, as numbers: one player's Threat (0-100, shown as stars like a wanted level), what raises it, how it
 * fades, when DEM send a strike team and what is in it, and the defenses (the Base Core, the Territory Shield, the Reiryoku
 * turrets and conduits). Plain Java, so it can be tested on its own. The config's [dem] fills the rules.
 *
 * Only spirits and Shidos draw DEM's eye: a spirit's crystal, or spirits sealed inside a Shido, are what DEM want.
 */
public final class DemThreat {
    private DemThreat() {}

    public static final int MAX = 100;
    public static final int STARS = 5;

    /** What raises Threat (the amounts are the rules'). */
    public enum Cause { SEAL, FISSURE, DEM_KILLED, ADEPTUS_KILLED, WRECK_CLEARED }

    /** How a raid can end. */
    public enum Outcome { WON, HELD, BREACHED, DOWNED, CALLED_OFF }

    /** Where the stars show: on the screen, only in the Spirit Journal, or nowhere (DEM still come, and the radio still warns). */
    public enum Display {
        HUD, JOURNAL, HIDDEN;

        public static Display of(String s) {
            if (s != null) for (Display d : values()) if (d.name().equalsIgnoreCase(s.trim())) return d;
            return HUD;
        }
    }

    /** Where a strike team goes: your Base Core, one of your Fissure Extractors, or wherever you are. */
    public enum Target { BASE, OUTPOST, PLAYER }

    /** DEM's named Adepti: the two strongest Wizards alive. */
    public enum Named {
        ELLEN(1, "Ellen Mathers", "Pendragon"), ARTEMISIA(2, "Artemisia Bell Ashcroft", "Ashcroft-Beta");

        public final int rank;
        public final String title;
        /** Her CR-Unit's name. */
        public final String unit;

        Named(int rank, String title, String unit) {
            this.rank = rank;
            this.title = title;
            this.unit = unit;
        }

        public static Named of(int ordinal) {
            return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : null;
        }
    }

    // =================================================================================================================
    // RULES
    // =================================================================================================================

    /**
     * @param seal Threat for sealing a spirit
     * @param fissurePerThousand Threat for every 1,000 Reiryoku you harvest from fissures
     * @param freeExtractors how many of your Fissure Extractors DEM shrug off
     * @param extraExtractorPercent how much more each Extractor past that makes harvesting count (percent)
     * @param quietMinutes how long since Threat last rose before it starts to fade
     * @param stars the Threat each star starts at (5 values, rising)
     */
    public record ThreatRules(boolean enabled, int seal, int fissurePerThousand, int freeExtractors, int extraExtractorPercent, int demKilled,
                              int adeptusKilled, int wreckCleared, int quietMinutes, int decayPerMinute, int[] stars, Display display,
                              boolean warnings) {
        public static final ThreatRules DEFAULT = new ThreatRules(true, 15, 6, 2, 50, 2, 8, 10, 5, 2,
                new int[]{10, 30, 50, 70, 90}, Display.HUD, true);
    }

    /**
     * @param minStars the stars at which DEM start raiding
     * @param cooldownMinutes the least time between raids, at 2, 3, 4 and 5 stars
     * @param waveSeconds the time between a raid's waves (Bandersnatch, then Nibelcol, then Adepti)
     * @param baseRadius how near your Base Core you must be for them to go for it
     * @param outpostRadius how near one of your Fissure Extractors (with no Base Core near)
     * @param huntInField with neither near: they come at you where you are (false: they wait for you to go home)
     * @param leashRadius go this far from the raid and they call it off
     */
    public record RaidRules(boolean enabled, int minStars, int[] cooldownMinutes, int warningSeconds, int maxMinutes, int waveSeconds,
                            int baseRadius, int outpostRadius, boolean huntInField, boolean overworldOnly, int leashRadius,
                            int wonDrop, int heldDrop, int breachedDrop, int downedDrop) {
        public static final RaidRules DEFAULT = new RaidRules(true, 2, new int[]{25, 20, 15, 10}, 30, 8, 25, 96, 48, true, true, 160,
                30, 10, 40, 30);
    }

    /**
     * What a strike team is. Bandersnatch at the raid's lowest stars, one more for each star past it; Nibelcol from
     * {@code nibelcolStars}, Adepti from {@code adeptusStars}, and at {@code namedStars} a chance of a named Adeptus.
     */
    public record SquadRules(int perPod, int bandersnatch, int bandersnatchPerStar, int nibelcolStars, int nibelcol, int nibelcolPerStar,
                             int adeptusStars, int adeptus, int adeptusPerStar, int namedStars, int namedChance, int maxUnits) {
        public static final SquadRules DEFAULT = new SquadRules(3, 3, 1, 3, 6, 3, 4, 1, 1, 5, 25, 24);
    }

    /** Damage in tenths. */
    public record NibelcolRules(int health, int damage, int dropChance) {
        public static final NibelcolRules DEFAULT = new NibelcolRules(12, 40, 50);
    }

    /**
     * A ranked Adeptus (3 to 10; lower is stronger: each rank above 10 adds the per-rank numbers). Damage in tenths.
     * The named ones have their own health and Territory; they withdraw at {@code retreatPercent} health instead of dying.
     */
    public record AdeptusRules(int health, int healthPerRank, int shield, int shieldPerRank, int laserDamage, int bladeDamage, int fireTicks,
                               int ellenHealth, int ellenShield, int artemisiaHealth, int artemisiaShield, int namedBladeDamage, int retreatPercent) {
        public static final AdeptusRules DEFAULT = new AdeptusRules(60, 8, 120, 15, 70, 90, 24, 400, 400, 320, 300, 140, 15);
    }

    /**
     * The Base Core. Strike damage is a second, by what is hitting it (Bandersnatch, Nibelcol, Adeptus, named).
     * A breached core goes offline for {@code offlineMinutes}, and DEM take {@code stealPercent} of the Reiryoku stored within
     * {@code stealRadius}. Explosion power in tenths of a TNT's 40.
     */
    public record BaseRules(int integrity, int regenPerSecond, int regenDelaySeconds, int offlineMinutes, int stealPercent, int stealRadius,
                            int griefPower, int[] strike) {
        public static final BaseRules DEFAULT = new BaseRules(1200, 2, 30, 10, 50, 24, 30, new int[]{4, 2, 8, 20});
    }

    /**
     * The Territory Shield. Its upkeep is at the default radius; it grows with the dome's area. Strength in points (a point stops
     * a point of damage); each Territory Amplifier adds {@code amplifierPercent}; regaining a point costs {@code fePerPoint}.
     */
    public record ShieldRules(int capacity, int maxInput, int radius, int minRadius, int maxRadius, int upkeep, int strength,
                              int amplifierPercent, int regenPerSecond, int fePerPoint, int rebootSeconds, int pushCost,
                              boolean blocksAst, boolean blocksMonsters) {
        public static final ShieldRules DEFAULT = new ShieldRules(2_000_000, 20_000, 16, 6, 32, 40, 1500, 50, 20, 200, 30, 2, true, false);
    }

    /** Damage in tenths; Reiryoku per shot. {@code territoryPercent}: what a beam does to a Territory (DEM's shields). */
    public record TurretRules(int beamRange, int beamDamage, int beamTicks, int beamCost, int territoryPercent, int pulseRange, int pulseDamage,
                              int pulseTicks, int pulseCost, int buffer, boolean targetAst, boolean targetMonsters) {
        public static final TurretRules DEFAULT = new TurretRules(32, 120, 20, 4, 200, 10, 60, 30, 8, 1000, false, true);
    }

    /** Reiryoku a tick through a conduit network; the most conduits in one; whether Fissure Extractors feed them. */
    public record ConduitRules(int rate, int maxNetwork, boolean extractorFeeds) {
        public static final ConduitRules DEFAULT = new ConduitRules(100, 1024, true);
    }

    /** The Signal Scrambler: how much Threat it takes away, and how often it works. */
    public record ScramblerRules(int drop, int cooldownMinutes) {
        public static final ScramblerRules DEFAULT = new ScramblerRules(20, 15);
    }

    // =================================================================================================================
    // STARS
    // =================================================================================================================

    /** How many stars a Threat is (0 to 5). */
    public static int stars(int level, ThreatRules r) {
        int n = 0;
        int[] at = r.stars();
        for (int i = 0; i < Math.min(STARS, at.length); i++) if (level >= at[i]) n = i + 1;
        return n;
    }

    /** "★★★☆☆". */
    public static String starText(int stars) {
        int s = Math.max(0, Math.min(STARS, stars));
        return "★".repeat(s) + "☆".repeat(STARS - s);
    }

    /** Whether the stars show anywhere, and on the screen. */
    public static boolean visible(Display d, boolean gamerule) {
        return gamerule && d != Display.HIDDEN;
    }

    public static boolean onHud(Display d, boolean gamerule) {
        return gamerule && d == Display.HUD;
    }

    /** What DEM call you over the radio, by stars. */
    public static String label(int stars) {
        return switch (Math.max(0, Math.min(STARS, stars))) {
            case 0 -> "unknown";
            case 1 -> "person of interest";
            case 2 -> "target";
            case 3 -> "priority target";
            case 4 -> "high-value target";
            default -> "most wanted";
        };
    }

    // =================================================================================================================
    // ONE PLAYER'S THREAT
    // =================================================================================================================

    /** One player's Threat, and when it last rose, when the last raid began and when the Signal Scrambler was last used. */
    public static final class Meter {
        private int level;
        private long lastRaise, lastRaid, lastScramble;
        /** What a fractional raise left over (harvesting a little Reiryoku at a time). Not saved. */
        private double carry;

        public Meter() {}

        public Meter(int level, long lastRaise, long lastRaid, long lastScramble) {
            this.level = clamp(level);
            this.lastRaise = lastRaise;
            this.lastRaid = lastRaid;
            this.lastScramble = lastScramble;
        }

        public int level() { return level; }
        public long lastRaise() { return lastRaise; }
        public long lastRaid() { return lastRaid; }
        public long lastScramble() { return lastScramble; }

        public int stars(ThreatRules r) { return DemThreat.stars(level, r); }

        /** Raises it by {@code amount} (fractions add up). Returns the new stars if it gained one, -1 if not. */
        public int raise(double amount, long now, ThreatRules r) {
            if (!r.enabled() || amount <= 0) return -1;
            int before = stars(r);
            double total = amount + carry;
            int whole = (int) Math.floor(total + 1e-9);
            carry = Math.max(0.0, total - whole);
            if (whole <= 0) return -1;
            level = clamp(level + whole);
            lastRaise = Math.max(1, now);
            int after = stars(r);
            return after > before ? after : -1;
        }

        /** Raises it for a cause. */
        public int raise(Cause cause, long now, ThreatRules r) {
            return raise(amount(cause, r), now, r);
        }

        /** Raises it for Reiryoku harvested, with {@code extractors} of your Extractors at work. */
        public int harvested(int reiryoku, int extractors, long now, ThreatRules r) {
            return raise(fissureThreat(reiryoku, extractors, r), now, r);
        }

        /** Once a minute: it fades once it hasn't risen for a while, and never during a raid. */
        public boolean decay(long now, boolean raiding, ThreatRules r) {
            if (raiding || level <= 0) return false;
            if (lastRaise != 0 && now - lastRaise < Math.max(0, r.quietMinutes()) * 1200L) return false;
            int before = level;
            level = clamp(level - Math.max(0, r.decayPerMinute()));
            return level != before;
        }

        /** High enough, and the last raid long enough ago. */
        public boolean raidDue(long now, ThreatRules t, RaidRules r) {
            if (!t.enabled() || !r.enabled()) return false;
            int s = stars(t);
            if (s < Math.max(1, r.minStars())) return false;
            return lastRaid == 0 || now - lastRaid >= cooldownTicks(s, r);
        }

        public void raidStarted(long now) {
            lastRaid = Math.max(1, now);
        }

        /** A raid that never got going (you went out of reach): the wait counts from half the time. */
        public void raidCalledOff(long now, RaidRules r, ThreatRules t) {
            long half = cooldownTicks(Math.max(r.minStars(), stars(t)), r) / 2;
            lastRaid = Math.max(1, now - half);
        }

        public void raidEnded(Outcome outcome, RaidRules r) {
            level = clamp(level - drop(outcome, r));
        }

        /** The Signal Scrambler: Threat down, if it's had time to recharge and no raid is on. Returns what it took away. */
        public int scramble(long now, boolean raiding, ScramblerRules r) {
            if (raiding || !scramblerReady(now, r)) return 0;
            int before = level;
            level = clamp(level - Math.max(0, r.drop()));
            lastScramble = Math.max(1, now);
            return before - level;
        }

        public boolean scramblerReady(long now, ScramblerRules r) {
            return lastScramble == 0 || now - lastScramble >= Math.max(0, r.cooldownMinutes()) * 1200L;
        }

        public void set(int value, long now) {
            level = clamp(value);
            lastRaise = Math.max(1, now);
            carry = 0;
        }

        /** Clears everything (an operator's /demthreat clear). */
        public void clear() {
            level = 0;
            lastRaise = lastRaid = lastScramble = 0;
            carry = 0;
        }
    }

    /** A cause's Threat. */
    public static int amount(Cause cause, ThreatRules r) {
        return Math.max(0, switch (cause) {
            case SEAL -> r.seal();
            case FISSURE -> r.fissurePerThousand();
            case DEM_KILLED -> r.demKilled();
            case ADEPTUS_KILLED -> r.adeptusKilled();
            case WRECK_CLEARED -> r.wreckCleared();
        });
    }

    /** Threat for {@code reiryoku} harvested with {@code extractors} at work: more for each one past the free ones. */
    public static double fissureThreat(int reiryoku, int extractors, ThreatRules r) {
        if (reiryoku <= 0) return 0;
        int extra = Math.max(0, extractors - Math.max(0, r.freeExtractors()));
        double scale = 1.0 + extra * Math.max(0, r.extraExtractorPercent()) / 100.0;
        return reiryoku / 1000.0 * Math.max(0, r.fissurePerThousand()) * scale;
    }

    /** The least time between raids at that many stars, in ticks. */
    public static long cooldownTicks(int stars, RaidRules r) {
        int[] m = r.cooldownMinutes();
        if (m.length == 0) return 0;
        int i = Math.max(0, Math.min(m.length - 1, stars - 2));
        return Math.max(0, m[i]) * 1200L;
    }

    /** How much a raid's end takes off. */
    public static int drop(Outcome o, RaidRules r) {
        return Math.max(0, switch (o) {
            case WON -> r.wonDrop();
            case HELD -> r.heldDrop();
            case BREACHED -> r.breachedDrop();
            case DOWNED -> r.downedDrop();
            case CALLED_OFF -> 0;
        });
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(MAX, v));
    }

    // =================================================================================================================
    // THE STRIKE TEAM
    // =================================================================================================================

    /** What a raid sends: Bandersnatch in drop pods, a Nibelcol swarm, ranked Adepti, and maybe a named one. */
    public record Squad(int bandersnatch, int pods, int nibelcol, int adeptus, Named named) {
        public int total() {
            return bandersnatch + nibelcol + adeptus + (named == null ? 0 : 1);
        }

        /** The waves, in order: 0 Bandersnatch, 1 Nibelcol, 2 the Adepti (with the named one). Empty ones are skipped. */
        public List<Integer> waves() {
            List<Integer> w = new ArrayList<>();
            if (bandersnatch > 0) w.add(0);
            if (nibelcol > 0) w.add(1);
            if (adeptus > 0 || named != null) w.add(2);
            return w;
        }
    }

    /**
     * The strike team for that many stars. {@code roll} (0-99) decides a named Adeptus (when {@code namedAllowed}), and
     * {@code ellen} which one. Over {@code maxUnits}, the swarm shrinks first, then the Bandersnatch.
     */
    public static Squad squad(int stars, SquadRules r, int minStars, int roll, boolean namedAllowed, boolean ellen) {
        int over = Math.max(0, stars - Math.max(1, minStars));
        int band = Math.max(0, r.bandersnatch() + over * Math.max(0, r.bandersnatchPerStar()));
        int nib = stars >= r.nibelcolStars() ? Math.max(0, r.nibelcol() + (stars - r.nibelcolStars()) * Math.max(0, r.nibelcolPerStar())) : 0;
        int ad = stars >= r.adeptusStars() ? Math.max(0, r.adeptus() + (stars - r.adeptusStars()) * Math.max(0, r.adeptusPerStar())) : 0;
        Named named = namedAllowed && stars >= r.namedStars() && roll < Math.max(0, r.namedChance()) ? (ellen ? Named.ELLEN : Named.ARTEMISIA) : null;
        int cap = Math.max(1, r.maxUnits()) - (named == null ? 0 : 1);
        int excess = band + nib + ad - Math.max(0, cap);
        if (excess > 0) {
            int cut = Math.min(nib, excess);
            nib -= cut;
            excess -= cut;
        }
        if (excess > 0) {
            int cut = Math.min(band, excess);
            band -= cut;
            excess -= cut;
        }
        if (excess > 0) ad = Math.max(0, ad - excess);
        int per = Math.max(1, r.perPod());
        int pods = (band + per - 1) / per;
        return new Squad(band, pods, nib, ad, named);
    }

    /** How many Bandersnatch go in each pod: as even as can be, the first ones taking any extra. */
    public static int[] podLoads(int bandersnatch, int pods) {
        if (pods <= 0) return new int[0];
        int[] loads = new int[pods];
        for (int i = 0; i < pods; i++) loads[i] = bandersnatch / pods + (i < bandersnatch % pods ? 1 : 0);
        return loads;
    }

    /** A ranked Adeptus's health and Territory (rank 3 to 10). */
    public static int adeptusHealth(int rank, AdeptusRules r) {
        return Math.max(1, r.health() + (10 - clampRank(rank)) * Math.max(0, r.healthPerRank()));
    }

    public static int adeptusShield(int rank, AdeptusRules r) {
        return Math.max(0, r.shield() + (10 - clampRank(rank)) * Math.max(0, r.shieldPerRank()));
    }

    public static int clampRank(int rank) {
        return Math.max(3, Math.min(10, rank));
    }

    /** A named Adeptus's health and Territory. */
    public static int namedHealth(Named n, AdeptusRules r) {
        return Math.max(1, n == Named.ELLEN ? r.ellenHealth() : r.artemisiaHealth());
    }

    public static int namedShield(Named n, AdeptusRules r) {
        return Math.max(0, n == Named.ELLEN ? r.ellenShield() : r.artemisiaShield());
    }

    /** Whether a named Adeptus at this health withdraws (she never dies: she flies off, beaten). */
    public static boolean retreats(float health, float max, AdeptusRules r) {
        return max > 0 && health <= max * Math.max(0, r.retreatPercent()) / 100.0F;
    }

    // =================================================================================================================
    // WHERE AND HOW IT ENDS
    // =================================================================================================================

    /** Where a raid goes. Distances are -1 where there is none (no Base Core, no Extractor in that world). */
    public static Target where(double baseDistance, double outpostDistance, RaidRules r) {
        if (baseDistance >= 0 && baseDistance <= r.baseRadius()) return Target.BASE;
        if (outpostDistance >= 0 && outpostDistance <= r.outpostRadius()) return Target.OUTPOST;
        return r.huntInField() ? Target.PLAYER : null;
    }

    /**
     * How a raid stands (null: still on).
     * @param allSpawned every wave is down on the ground
     * @param alive the strike team still standing
     * @param integrity the Base Core's (or outpost's) integrity; -1 for a raid on the player
     * @param playerDown the player it came for died (a raid on the player only)
     * @param away the player went out of reach (logged out, out of the world or past the leash)
     */
    public static Outcome check(boolean allSpawned, int alive, int integrity, boolean playerDown, boolean away, long elapsed, RaidRules r) {
        if (integrity == 0) return Outcome.BREACHED;
        if (integrity < 0 && playerDown) return Outcome.DOWNED;
        if (away) return Outcome.CALLED_OFF;
        if (allSpawned && alive <= 0) return Outcome.WON;
        if (elapsed >= Math.max(1, r.maxMinutes()) * 1200L) return Outcome.HELD;
        return null;
    }

    /** What a strike does a second to the core or the shield: 0 Bandersnatch, 1 Nibelcol, 2 Adeptus, 3 named. */
    public static int strike(int kind, BaseRules r) {
        int[] s = r.strike();
        return kind >= 0 && kind < s.length ? Math.max(0, s[kind]) : 0;
    }

    /** The core a second later: back up once it hasn't been hit for a while. */
    public static int coreRegen(int integrity, int max, int secondsSinceHit, BaseRules r) {
        if (integrity <= 0) return Math.max(0, integrity);
        if (secondsSinceHit < Math.max(0, r.regenDelaySeconds())) return Math.min(integrity, max);
        return Math.min(max, integrity + Math.max(0, r.regenPerSecond()));
    }

    /** What DEM take from a store of Reiryoku in a breach. */
    public static int stolen(int amount, BaseRules r) {
        return (int) ((long) Math.max(0, amount) * Math.max(0, Math.min(100, r.stealPercent())) / 100);
    }

    // =================================================================================================================
    // THE TERRITORY SHIELD
    // =================================================================================================================

    /** FE a tick to hold a dome of that radius up. */
    public static int shieldUpkeep(int radius, ShieldRules r) {
        int base = Math.max(1, r.radius());
        return (int) Math.round(Math.max(0, r.upkeep()) * (double) radius * radius / ((double) base * base));
    }

    public static int shieldRadius(int wanted, ShieldRules r) {
        int lo = Math.max(1, r.minRadius()), hi = Math.max(lo, r.maxRadius());
        return Math.max(lo, Math.min(hi, wanted));
    }

    /** Its full strength, with that many Territory Amplifiers. */
    public static int shieldStrength(int amplifiers, ShieldRules r) {
        return (int) Math.round(Math.max(0, r.strength()) * (1.0 + Math.max(0, amplifiers) * Math.max(0, r.amplifierPercent()) / 100.0));
    }

    /** The points it can win back this second with {@code energy} FE: {points, FE it costs}. */
    public static int[] shieldRegen(int strength, int max, long energy, ShieldRules r) {
        int want = Math.min(Math.max(0, r.regenPerSecond()), Math.max(0, max - strength));
        int cost = Math.max(0, r.fePerPoint());
        if (cost > 0) want = (int) Math.min(want, energy / cost);
        return new int[]{want, want * cost};
    }

    /** Inside a dome of that radius (a sphere around the generator). */
    public static boolean inside(double dx, double dy, double dz, double radius) {
        return dx * dx + dy * dy + dz * dz < radius * radius;
    }

    /** Where something inside gets pushed to: just outside the dome, straight out from the middle (straight up from the very middle). */
    public static double[] pushOut(double dx, double dy, double dz, double radius) {
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-6) return new double[]{0, radius + 0.6, 0};
        double k = (radius + 0.6) / len;
        return new double[]{dx * k, dy * k, dz * k};
    }

    /** Whether something moving from one point to the next went in through the dome. */
    public static boolean entering(double[] from, double[] to, double radius) {
        return !inside(from[0], from[1], from[2], radius) && inside(to[0], to[1], to[2], radius);
    }

    // =================================================================================================================
    // TURRETS
    // =================================================================================================================

    /** A beam's damage (tenths): more on a target whose Territory is up. */
    public static int beamDamage(boolean territoryUp, TurretRules r) {
        int d = Math.max(0, r.beamDamage());
        return territoryUp ? (int) ((long) d * Math.max(0, r.territoryPercent()) / 100) : d;
    }

    /** A full container emptied into a turret's store: {what's left in the container, the store}. */
    public static int[] drain(int container, int store, int storeMax) {
        int take = Math.max(0, Math.min(container, storeMax - store));
        return new int[]{container - take, store + take};
    }

    /** Whether it can fire: enough Reiryoku for a shot. */
    public static boolean canFire(int store, int cost) {
        return store >= Math.max(0, cost);
    }
}
