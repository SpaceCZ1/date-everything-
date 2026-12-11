package datealive;

/**
 * What a Wiring Suit (a CR-Unit's chest piece) carries: one module of each kind at most (tier I to III, or none) and its
 * Bandwidth Coils. The modules go with the suit: take it off and put on another, and you wear the other's loadout.
 *
 * A module only goes in if the whole loadout still fits the bandwidth the Wizard can run (the smaller of what the CR-Unit can
 * run and what she can handle). If it stops fitting later (lighter pieces, a lower level), the suit is overloaded and runs
 * nothing until it fits again. Kept on the suit as "f,t,o,s,coils" (WizardSuit). Plain Java, so it can be tested.
 *
 * A socket can hold a Prototype module instead (a player's own design, built in a Prototype Workshop): its tier is its core's,
 * its bandwidth its tier's plus or minus what its regulator and conduit change, and what it does is scaled by its parts
 * (WizardSuit.effect, WizardSuit.heatPercent). Its design follows the tiers: "f,t,o,s,coils;flight:core,regulator,conduit".
 * A loadout written before prototypes existed reads the same as ever.
 */
public final class Loadout {
    private final int[] tiers = new int[Wizards.Kind.values().length];
    private final Prototypes.Design[] protos = new Prototypes.Design[Wizards.Kind.values().length];
    private int coils;

    public int tier(Wizards.Kind k) { return tiers[k.ordinal()]; }
    public int coils() { return coils; }

    /** The Prototype module in this socket (null: a standard module, or none). */
    public Prototypes.Design prototype(Wizards.Kind k) { return protos[k.ordinal()]; }

    /** The bandwidth one socket uses (a prototype: its tier's, changed by its parts, at least 1). */
    public int cost(Wizards.Kind k, Wizards.Bandwidth b) {
        int t = tiers[k.ordinal()];
        if (t == 0) return 0;
        Prototypes.Design d = protos[k.ordinal()];
        return d == null ? Wizards.moduleCost(k, t, b) : costOf(d, b);
    }

    static int costOf(Prototypes.Design d, Wizards.Bandwidth b) {
        return Prototypes.module(d, Prototypes.StatRules.DEFAULT).cost(d.gear().kind, b);
    }

    public boolean empty() {
        for (int t : tiers) if (t > 0) return false;
        return coils == 0;
    }

    /** The bandwidth its modules use. */
    public int used(Wizards.Bandwidth b) {
        int u = 0;
        for (Wizards.Kind k : Wizards.Kind.values()) u += cost(k, b);
        return u;
    }

    /** It asks for more than the Wizard can run: it runs nothing. */
    public boolean overloaded(int bandwidth, Wizards.Bandwidth b) {
        return used(b) > bandwidth;
    }

    public enum Result {
        OK(""), BAD_TIER("That isn't a module."), SAME("That module is already in."),
        TOO_MUCH("Not enough Realizer Bandwidth for that."), NO_ROOM("This Wiring Suit takes no more coils.");

        public final String message;

        Result(String message) { this.message = message; }
    }

    /** Whether a module of this kind and tier can go in (replacing the one there), for a Wizard who can run {@code bandwidth}. */
    public Result canInstall(Wizards.Kind k, int tier, int bandwidth, Wizards.Bandwidth b) {
        if (k == null || tier < 1 || tier > 3) return Result.BAD_TIER;
        if (tiers[k.ordinal()] == tier && protos[k.ordinal()] == null) return Result.SAME;
        int after = used(b) - cost(k, b) + Wizards.moduleCost(k, tier, b);
        return after > bandwidth ? Result.TOO_MUCH : Result.OK;
    }

    /** Whether a Prototype module of this design can go in (replacing what's in its socket). */
    public Result canInstall(Prototypes.Design d, int bandwidth, Wizards.Bandwidth b) {
        if (d == null || d.gear().kind == null) return Result.BAD_TIER;
        Wizards.Kind k = d.gear().kind;
        if (d.equals(protos[k.ordinal()])) return Result.SAME;
        int after = used(b) - cost(k, b) + costOf(d, b);
        return after > bandwidth ? Result.TOO_MUCH : Result.OK;
    }

    /** Puts it in (after canInstall said OK). Returns the tier of the one it replaced (0: none), to give back. */
    public int install(Wizards.Kind k, int tier) {
        int was = tiers[k.ordinal()];
        tiers[k.ordinal()] = Math.max(0, Math.min(3, tier));
        protos[k.ordinal()] = null;
        return was;
    }

    /** Puts a Prototype module in (after canInstall said OK), in its kind's socket. */
    public void install(Prototypes.Design d) {
        Wizards.Kind k = d.gear().kind;
        tiers[k.ordinal()] = Prototypes.module(d, Prototypes.StatRules.DEFAULT).tier();
        protos[k.ordinal()] = d;
    }

    /** Takes it out. Returns its tier (0: there was none). */
    public int remove(Wizards.Kind k) {
        int was = tiers[k.ordinal()];
        tiers[k.ordinal()] = 0;
        protos[k.ordinal()] = null;
        return was;
    }

    public Result canAddCoil(int suitTier, Wizards.Bandwidth b) {
        return coils >= Wizards.maxCoils(suitTier, b) ? Result.NO_ROOM : Result.OK;
    }

    /** Fits one more coil (after canAddCoil said OK). Coils stay in for good. */
    public void addCoil() {
        coils++;
    }

    // =================================================================================================================
    // AS TEXT
    // =================================================================================================================

    public String format() {
        StringBuilder sb = new StringBuilder();
        for (int t : tiers) sb.append(t).append(',');
        sb.append(coils);
        for (int i = 0; i < protos.length; i++) if (protos[i] != null && tiers[i] > 0) sb.append(';').append(protos[i].format());
        return sb.toString();
    }

    /** Reads it back; an empty loadout for anything that doesn't read. */
    public static Loadout parse(String s) {
        Loadout l = new Loadout();
        if (s == null || s.isEmpty()) return l;
        String[] parts = s.split(";");
        s = parts[0];
        try {
            String[] p = s.split(",");
            if (p.length != l.tiers.length + 1) return l;
            for (int i = 0; i < l.tiers.length; i++) {
                int t = Integer.parseInt(p[i].trim());
                l.tiers[i] = t >= 0 && t <= 3 ? t : 0;
            }
            l.coils = Math.max(0, Math.min(64, Integer.parseInt(p[l.tiers.length].trim())));
        } catch (RuntimeException e) {
            return new Loadout();
        }
        for (int i = 1; i < parts.length; i++) {
            Prototypes.Design d = Prototypes.Design.parse(parts[i].trim());
            if (d == null || d.gear().kind == null) continue;                 // a weapon design (or nonsense) has no socket
            l.install(d);
        }
        return l;
    }

    public Loadout copy() {
        return parse(format());
    }
}
