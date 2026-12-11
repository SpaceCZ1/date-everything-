package datealive;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * Other mods (docs/40). Every mod's power counts through the game's own attributes (health, armor, attack) and through
 * attributes listed in the settings; a mod with a power of its own plugs in a {@link PowerSource} (Tensura does, through
 * TensuraBridge, only when Tensura is installed). Another mod or an add-on can register its own with {@link #register}.
 *
 * <p>A mod can also stand in for Reiryoku itself with a {@link Pool} (docs/41: Tensura's magicules); ReiryokuPool uses it.
 *
 * <p>A source or pool that breaks (a different version of its mod, say) is switched off and logged once; the game goes on
 * without it.
 */
public final class Compat {
    private Compat() {}

    /** What a mod with its own power can tell this one, and do for it. Every method has a harmless default. */
    public interface PowerSource {
        /** Its mod id ("tensura"). */
        String id();

        /** Its name, for people. */
        String name();

        /** How much stronger it makes this creature or player (1: no different). */
        default double multiplier(LivingEntity e) { return 1.0; }

        /** How much of a Reiryoku shortfall it could pay for this player (without paying). */
        default int coverable(Player p, int shortBy) { return 0; }

        /** Pays for up to that much of a Reiryoku shortfall; returns how much it paid for. Server side. */
        default int cover(Player p, int shortBy) { return 0; }

        /** How much faster this player draws the AST's and DEM's attention (1: no different). */
        default double attention(Player p) { return 1.0; }

        /** One of this mod's creatures has appeared ("ast", "bandersnatch", "nibelcol", "adeptus", "spirit", "demon_king", "westcott"). */
        default void appeared(LivingEntity e, String kind) {}

        /** Lines about this player, for /datealive compat and the settings screen. */
        default List<String> describe(Player p) { return List.of(); }
    }

    /**
     * Another mod's energy standing in for Reiryoku (docs/41: Tensura's magicules), in its own units: ReiryokuPool converts at
     * {@link #rate}. Server and client (the client only asks whether it's in use, for the bar).
     */
    public interface Pool {
        /** Its mod id ("tensura"). */
        String id();

        /** Its name, for people. */
        String name();

        /** Whether it stands in for Reiryoku now (its settings). */
        boolean active();

        /** Its units for each Reiryoku (at least 1). */
        double rate();

        /** What she has. */
        double amount(Player p);

        /** Sets what she has (never below 0). */
        void setAmount(Player p, double amount);

        /** The most she can hold. */
        double max(Player p);

        /** Her Spirit's Reiryoku as part of her max (0: none, taken off again). Called every second and before she's filled. */
        void capacity(Player p, int reiryoku);

        /** Whether this mod's own regen adds to it too. */
        default boolean ownRegen() { return false; }

        /** What it's called ("magicules"). */
        default String unit() { return "energy"; }
    }

    static final List<PowerSource> SOURCES = new CopyOnWriteArrayList<>();
    static final List<String> BROKEN = new CopyOnWriteArrayList<>();
    static volatile Pool POOL;

    /** Another mod's energy as Reiryoku (one at a time: a later one replaces it). */
    public static void registerPool(Pool p) {
        POOL = p;
        if (p != null) BROKEN.remove(p.id() + " (Reiryoku)");
    }

    /** The pool registered, in use or not (null: none). */
    public static Pool registeredPool() {
        return POOL;
    }

    /** The pool standing in for Reiryoku now, or null (this mod's own Reiryoku). */
    public static Pool pool() {
        Pool p = POOL;
        return p != null && Boolean.TRUE.equals(pooled(p, p::active, false)) ? p : null;
    }

    /** Calls the pool; if it throws, it's switched off (logged once) and Reiryoku is this mod's own again. */
    static <T> T pooled(Pool p, Supplier<T> call, T otherwise) {
        try {
            return call.get();
        } catch (Throwable t) {
            if (POOL == p) {
                POOL = null;
                BROKEN.add(p.id() + " (Reiryoku)");
                com.mojang.logging.LogUtils.getLogger().warn("Date A Live: {}'s energy as Reiryoku stopped working and is switched off "
                        + "(this mod's own Reiryoku is used): {}", p.name(), t.toString());
            }
            return otherwise;
        }
    }

    /** Adds a source (one with the same id is replaced). */
    public static void register(PowerSource s) {
        SOURCES.removeIf(o -> o.id().equals(s.id()));
        BROKEN.remove(s.id());
        SOURCES.add(s);
    }

    /** The sources in use. */
    public static List<PowerSource> sources() {
        return List.copyOf(SOURCES);
    }

    /** At start-up: the bridges for the mods that are installed (their classes are only touched then). */
    public static void detect() {
        if (ModList.get().isLoaded("tensura")) TensuraBridge.install();
    }

    /** Calls a source; if it throws (another version of its mod), it's switched off and logged once. */
    static <T> T safe(PowerSource s, Supplier<T> call, T otherwise) {
        try {
            return call.get();
        } catch (Throwable t) {
            if (SOURCES.remove(s)) {
                BROKEN.add(s.id());
                com.mojang.logging.LogUtils.getLogger().warn("Date A Live: the {} compatibility stopped working and is switched off: {}", s.name(), t.toString());
            }
            return otherwise;
        }
    }

    // =================================================================================================================
    // POWER
    // =================================================================================================================

    static double attribute(LivingEntity e, Holder<Attribute> a) {
        AttributeInstance i = e.getAttribute(a);
        return i == null ? 0.0 : i.getValue();
    }

    /** Her attributes, as power reads them. */
    public static PowerScale.Stats stats(LivingEntity e) {
        return new PowerScale.Stats(attribute(e, Attributes.MAX_HEALTH), attribute(e, Attributes.ATTACK_DAMAGE), attribute(e, Attributes.ARMOR),
                attribute(e, Attributes.ARMOR_TOUGHNESS));
    }

    /** The listed attributes she has, by id. */
    static Map<String, Double> extraValues(LivingEntity e, List<PowerScale.Extra> extras) {
        Map<String, Double> out = new HashMap<>();
        for (PowerScale.Extra x : extras) {
            ResourceLocation id = ResourceLocation.tryParse(x.attribute());
            if (id == null) continue;
            Optional<Holder.Reference<Attribute>> a = BuiltInRegistries.ATTRIBUTE.getHolder(id);
            AttributeInstance i = a.isPresent() ? e.getAttribute(a.get()) : null;
            if (i != null) out.put(x.attribute(), i.getValue());
        }
        return out;
    }

    /** How strong she is: her attributes, the listed attributes, and every source. */
    public static double power(LivingEntity e) {
        PowerScale.Rules r = DateALiveConfig.compatRules();
        List<PowerScale.Extra> extras = PowerScale.extras(DateALiveConfig.compatExtras(), new ArrayList<>());
        List<Double> m = new ArrayList<>();
        m.add(PowerScale.extrasMultiplier(extraValues(e, extras), extras));
        for (PowerSource s : SOURCES) m.add(safe(s, () -> s.multiplier(e), 1.0));
        return PowerScale.power(PowerScale.power(stats(e), r), m);
    }

    /** How much stronger an enemy gets against her. */
    public static double enemyFactor(Player p) {
        PowerScale.Rules r = DateALiveConfig.compatRules();
        return r.mode() == PowerScale.Mode.OFF ? 1.0 : PowerScale.enemyFactor(power(p), r);
    }

    /** An enemy appearing here: against the strongest player near (1 with nobody near). */
    public static double enemyFactorAt(ServerLevel level, double x, double y, double z) {
        PowerScale.Rules r = DateALiveConfig.compatRules();
        if (r.mode() == PowerScale.Mode.OFF) return 1.0;
        double range = Math.max(1, r.range()), best = 0;
        boolean anyone = false;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || p.distanceToSqr(x, y, z) > range * range) continue;
            anyone = true;
            best = Math.max(best, PowerScale.enemyFactor(power(p), r));
        }
        return anyone ? best : 1.0;
    }

    // =================================================================================================================
    // WHAT THE SOURCES DO
    // =================================================================================================================

    /** How much of a Reiryoku shortfall the sources could pay. */
    public static int coverable(Player p, int shortBy) {
        int left = Math.max(0, shortBy), paid = 0;
        for (PowerSource s : SOURCES) {
            if (left <= 0) break;
            final int need = left;
            int c = Math.max(0, Math.min(need, safe(s, () -> s.coverable(p, need), 0)));
            paid += c;
            left -= c;
        }
        return paid;
    }

    /** Pays what the sources can of a shortfall; returns what's left to overdraw. */
    public static int cover(Player p, int shortBy) {
        int left = Math.max(0, shortBy);
        for (PowerSource s : SOURCES) {
            if (left <= 0) break;
            final int need = left;
            left -= Math.max(0, Math.min(need, safe(s, () -> s.cover(p, need), 0)));
        }
        return left;
    }

    /** How much faster she draws attention, from every source. */
    public static double attention(Player p) {
        double a = 1.0;
        for (PowerSource s : SOURCES) a *= Math.max(0, safe(s, () -> s.attention(p), 1.0));
        return a;
    }

    /** One of this mod's creatures appeared: each source may give it something (Tensura: its EP). */
    public static void appeared(LivingEntity e, String kind) {
        for (PowerSource s : SOURCES) safe(s, () -> {
            s.appeared(e, kind);
            return true;
        }, false);
    }

    /** What /datealive compat and the settings screen show: the scaling, each source (or why not), each player's power. */
    public static List<String> status(MinecraftServer server) {
        List<String> out = new ArrayList<>();
        PowerScale.Rules r = DateALiveConfig.compatRules();
        out.add("Power scaling: " + ConfigEdit.show(r.mode()) + (r.mode() == PowerScale.Mode.AUTO ? " (past " + r.threshold() + "%, up to " + r.maxPercent() + "%)"
                : r.mode() == PowerScale.Mode.ALWAYS ? " (" + r.minPercent() + "% to " + r.maxPercent() + "%)" : ""));
        List<String> problems = new ArrayList<>();
        List<PowerScale.Extra> extras = PowerScale.extras(DateALiveConfig.compatExtras(), problems);
        out.add("Other mods' attributes: " + (extras.isEmpty() ? "none listed" : extras.size() + " listed"));
        out.addAll(problems);
        for (PowerSource s : SOURCES) out.add(s.name() + ": on");
        Pool pool = pool();
        out.add("Reiryoku: " + (pool == null ? "this mod's own" : pool.unit() + " (" + pool.name() + "), 1 Reiryoku = " + ConfigEdit.show((long) pool.rate())));
        out.add("Female Gender Mod: " + (FgmBridge.loaded() ? "installed (genders kept the same; the Astral Dresses keep their own chest)" : "not installed (this mod's own body shapes)"));
        for (String b : BROKEN) out.add(b + ": switched off (it stopped working; see the log)");
        if (!ModList.get().isLoaded("tensura")) out.add("Tensura: Reincarnated: not installed");
        if (server != null)
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                double pw = power(p);
                out.add(p.getGameProfile().getName() + ": power " + PowerScale.show(pw) + ", enemies " + Math.round(PowerScale.enemyFactor(pw, r) * 100) + "%");
                for (PowerSource s : SOURCES) for (String line : safe(s, () -> s.describe(p), List.<String>of())) out.add("  " + line);
            }
        return out;
    }
}
