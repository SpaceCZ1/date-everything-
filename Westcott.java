package datealive;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Isaac Westcott, Demon King Sovereign (docs/37), as plain numbers: his fight (its phases, his attacks, his waves of Nibelcol
 * and corrupted Bandersnatches), how Beelzebub rewrites his pattern to counter the last kind of weapon that hurt him, who his
 * fall rewards (everyone who hurt him and hasn't beaten him before: once each), and what his Sovereign Crystal becomes: the
 * Zero-Strain Adeptus Core or the Omnipotent Sephira Catalyst, and the Catalyst's third Sub-Sephira slot. No Minecraft here.
 */
public final class Westcott {
    private Westcott() {}

    // ================================================================================================================ his numbers
    /**
     * The fight: his health and armour; his attacks' damage (page storm at range, ink blades up close, tenths: 20 = a heart),
     * how often (ticks); how far a blink takes him; his waves (seconds apart; Nibelcol and Bandersnatches in each, phase by phase;
     * the most of his summons alive at once); how much the countered kind of damage is cut (percent), how soon he can rewrite
     * again (ticks), the Reiryoku he drains from a spirit attacker; how far from the throne he wakes and fights; how long with
     * nobody to fight before he goes back to his throne (seconds).
     */
    public record Rules(int health, int armor, int pageDamage, int bladeDamage, int pageTicks, int bladeTicks, int blinkTicks, int blinkRange,
                        int waveSeconds, int nibelcol1, int nibelcol2, int nibelcol3, int bandersnatch1, int bandersnatch2, int bandersnatch3, int maxSummons,
                        int counterPercent, int rewriteTicks, int drainReiryoku, int wakeRange, int arenaRange, int resetSeconds) {
        public static final Rules DEFAULT = new Rules(800, 12, 80, 140, 40, 30, 160, 10,
                22, 3, 4, 6, 0, 1, 2, 14,
                70, 60, 40, 7, 40, 30);
    }

    // ================================================================================================================ phases
    public enum Phase {
        DIRECTOR("Phase I: \"Show me what you've learned.\""),
        DEMON_KING("Phase II: \"Beelzebub, read them for me.\""),
        SOVEREIGN("Phase III: \"Then let the Demon King end this.\"");
        public final String line;
        Phase(String line) { this.line = line; }
    }

    /** His phase from his health: above two thirds, above one third, the rest. */
    public static Phase phase(float health, float max) {
        if (max <= 0) return Phase.SOVEREIGN;
        float f = health / max;
        if (f > 2 / 3F) return Phase.DIRECTOR;
        if (f > 1 / 3F) return Phase.DEMON_KING;
        return Phase.SOVEREIGN;
    }

    /** Each phase quickens him: his attacks come this much sooner (percent of their time). */
    public static int quicken(Phase p) {
        return switch (p) { case DIRECTOR -> 100; case DEMON_KING -> 80; case SOVEREIGN -> 60; };
    }

    /** Ticks till his next attack of a kind, in this phase (at least 5). */
    public static int cooldown(int baseTicks, Phase p) {
        return Math.max(5, Math.max(0, baseTicks) * quicken(p) / 100);
    }

    /** A wave this phase: {Nibelcol, Bandersnatches}, cut down to fit under maxSummons with {@code alive} already up. */
    public static int[] wave(Phase p, int alive, Rules r) {
        int n = switch (p) { case DIRECTOR -> r.nibelcol1(); case DEMON_KING -> r.nibelcol2(); case SOVEREIGN -> r.nibelcol3(); };
        int b = switch (p) { case DIRECTOR -> r.bandersnatch1(); case DEMON_KING -> r.bandersnatch2(); case SOVEREIGN -> r.bandersnatch3(); };
        n = Math.max(0, n);
        b = Math.max(0, b);
        int room = Math.max(0, r.maxSummons() - Math.max(0, alive));
        b = Math.min(b, room);
        n = Math.min(n, room - b);
        return new int[]{n, b};
    }

    // ================================================================================================================ rewriting
    /** The kinds of harm he tells apart (OTHER: falls, the void, anything that isn't a weapon). */
    public enum Kind {
        MELEE("blades and fists", "§5Beelzebub rewrites him: §7blades slide off. He keeps his distance."),
        RANGED("arrows and shots", "§5Beelzebub rewrites him: §7the pages turn shots aside. He comes for you."),
        SPIRIT("spirit powers and magic", "§5Beelzebub rewrites him: §7it reads your Angel. Your Reiryoku bleeds into the book."),
        EXPLOSIVE("explosions", "§5Beelzebub rewrites him: §7blasts wash over him. Nibelcol rise to shield him."),
        OTHER("", "");
        public final String what, line;
        Kind(String what, String line) { this.what = what; this.line = line; }
    }

    /** What kind of harm a damage source is: explosions first, then shots, then spirit and magic, then a blow struck in person. */
    public static Kind classify(boolean explosion, boolean projectile, boolean magic, boolean direct) {
        if (explosion) return Kind.EXPLOSIVE;
        if (projectile) return Kind.RANGED;
        if (magic) return Kind.SPIRIT;
        if (direct) return Kind.MELEE;
        return Kind.OTHER;
    }

    /** Whether he rewrites now: a weapon of a new kind, and the last rewrite long enough ago. */
    public static boolean rewrites(Kind countering, Kind hitBy, long now, long lastRewrite, Rules r) {
        return hitBy != Kind.OTHER && hitBy != countering && now - lastRewrite >= Math.max(0, r.rewriteTicks());
    }

    /** The damage he takes: the kind he counters cut by counterPercent; every other kind in full. */
    public static float taken(float amount, Kind hitBy, Kind countering, Rules r) {
        if (amount <= 0) return 0;
        if (hitBy == Kind.OTHER || hitBy != countering) return amount;
        return amount * (100 - Math.max(0, Math.min(100, r.counterPercent()))) / 100F;
    }

    /** How he fights while countering a kind: from range (countering blades), up close (countering shots), or as he likes. */
    public enum Range { FAR, CLOSE, ANY }

    public static Range range(Kind countering) {
        return switch (countering) { case MELEE -> Range.FAR; case RANGED -> Range.CLOSE; default -> Range.ANY; };
    }

    /** Which attack he uses at distance d (blocks) while countering: blades within 3.5, pages beyond (from range he blinks away first). */
    public static String attack(double d, Kind countering) {
        if (d <= 3.5) return range(countering) == Range.FAR ? "blink" : "blade";
        return range(countering) == Range.CLOSE && d > 6 ? "blink" : "pages";
    }

    // ================================================================================================================ his fall
    /** Who his fall rewards: everyone who hurt him and hasn't beaten him before (once each, in the order they first hurt him). */
    public static List<UUID> rewarded(Map<UUID, Float> hurtBy, Set<UUID> beaten) {
        List<UUID> out = new ArrayList<>();
        for (Map.Entry<UUID, Float> e : hurtBy.entrySet()) {
            if (e.getKey() == null || e.getValue() == null || e.getValue() <= 0 || beaten.contains(e.getKey()) || out.contains(e.getKey())) continue;
            out.add(e.getKey());
        }
        return out;
    }

    /** Whether he wakes for her: the fight's on, she hasn't beaten him, he isn't up already, she's close to his throne. */
    public static boolean wakes(boolean on, boolean beaten, boolean awake, double distanceToThrone, Rules r) {
        return on && !beaten && !awake && distanceToThrone <= Math.max(0, r.wakeRange());
    }

    // ================================================================================================================ what his crystal becomes
    /** The two gifts (a bit each in a player's gifts). */
    public enum Gift {
        ZERO_STRAIN(1, "Zero-Strain Adeptus Core", "§bZero-Strain Adeptus Core bound: §7Neural Strain will never build in you again."),
        CATALYST(2, "Omnipotent Sephira Catalyst", "§dOmnipotent Sephira Catalyst bound: §7overdraw no longer unsettles you, and a third Sephira can resonate with you.");
        public final int bit;
        public final String title, bound;
        Gift(int bit, String title, String bound) { this.bit = bit; this.title = title; this.bound = bound; }
    }

    public static boolean has(int gifts, Gift g) {
        return (gifts & g.bit) != 0;
    }

    public static int with(int gifts, Gift g) {
        return gifts | g.bit;
    }

    /** Why she can't bind it (null: she can): she already has it. */
    public static String bindRefusal(int gifts, Gift g) {
        return has(gifts, g) ? "You've already bound the " + g.title : null;
    }

    /** The Neural Strain she gains: none with the Zero-Strain Core. */
    public static int strainGain(int add, int gifts) {
        return has(gifts, Gift.ZERO_STRAIN) ? 0 : add;
    }

    /** The Spiritual Instability an overdraw builds: none with the Catalyst. */
    public static int instabilityGain(int add, int gifts) {
        return has(gifts, Gift.CATALYST) ? 0 : add;
    }

    // ================================================================================================================ the third slot
    public enum Slot { SECONDARY, TERTIARY }

    /** A Resonance Ritual's slot for this crystal, or why not (a String). */
    public static Object resonance(String primary, String secondary, String tertiary, String crystal, boolean shido, boolean inverse, int gifts) {
        if (inverse) return "Demon Kings cannot achieve Sephira Resonance! Your Qlipha power is too unstable.";
        if (shido || none(primary)) return "Only Pure True Spirits can attempt Sephira Resonance!";
        if (crystal.equals(primary) || crystal.equals(secondary) || crystal.equals(tertiary)) return "You already possess this Angel's power! You must use a DIFFERENT crystal.";
        if (none(secondary)) return Slot.SECONDARY;
        if (!has(gifts, Gift.CATALYST)) return "Your body cannot handle a third crystal!";
        if (none(tertiary)) return Slot.TERTIARY;
        return "Even the Catalyst can't hold a fourth crystal!";
    }

    static boolean none(String s) {
        return s == null || s.isEmpty() || s.equals("none");
    }

    /** Her Resonance partners (second, then third), without blanks or repeats of her own. */
    public static List<String> partners(String primary, String secondary, String tertiary) {
        Set<String> out = new LinkedHashSet<>();
        for (String s : new String[]{secondary, tertiary}) if (!none(s) && !s.equals(primary)) out.add(s);
        return new ArrayList<>(out);
    }
}
