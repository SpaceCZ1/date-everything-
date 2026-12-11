package datealive;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;

/**
 * Tensura: Reincarnated (docs/40). Installed only when Tensura is (Compat.detect); nothing else names this class.
 *
 * <ul>
 *   <li>Reiryoku is Tensura's magicules (docs/41, a {@link Compat.Pool}): 1 Reiryoku is reiryokuToMagicules of them, and her
 *       Spirit's Reiryoku raises her max magicules (an attribute modifier on tensura:max_magicule).</li>
 *   <li>A player's max EP counts toward her power, so the AST, DEM and the Spirits keep up with a demon lord (the magicules her
 *       Spirit gave her don't: they're this mod's own power).</li>
 *   <li>This mod's creatures get EP when they appear, so Tensura counts them like its own monsters.</li>
 *   <li>With Reiryoku this mod's own instead: a Spirit or Shido short of it pays the rest with magicules before overdrawing.</li>
 *   <li>A True Demon Lord or True Hero draws the AST's and DEM's attention faster.</li>
 * </ul>
 *
 * <p>Tensura's classes are found by name when it's there (written for Tensura 2.0.1.5 and ManasCore 4.0.0.2), so building this
 * mod needs nothing of Tensura's. A version whose methods differ isn't bridged: the log says so once, and the game goes on.
 */
final class TensuraBridge implements Compat.PowerSource, Compat.Pool {
    static final String GIVEN = "datealive_tensura_ep";
    /** The modifier on her max magicules that her Spirit's Reiryoku gives her. */
    static final ResourceLocation SPIRIT_MAGICULES = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "spirit_reiryoku");
    static final ResourceLocation MAX_MAGICULE = ResourceLocation.fromNamespaceAndPath("tensura", "max_magicule");
    static final String STORAGES = "io.github.manasmods.tensura.storage.TensuraStorages", EXISTENCE = "io.github.manasmods.tensura.storage.ep.IExistence",
            ENERGY = "io.github.manasmods.tensura.util.EnergyHelper", STORAGE = "io.github.manasmods.manascore.storage.api.Storage";

    private final Class<?> storage;
    private final Method existence, getMagicule, setMagicule, setEP, isTrueDemonLord, isTrueHero, getMaxEP, getMaxMagicule, setBaseMaxEP, markDirty;

    /** Tensura's methods, looked up once; throws if this Tensura hasn't them all. */
    TensuraBridge(ClassLoader loader) throws ReflectiveOperationException {
        Class<?> storages = Class.forName(STORAGES, false, loader), ex = Class.forName(EXISTENCE, false, loader), energy = Class.forName(ENERGY, false, loader);
        storage = Class.forName(STORAGE, false, loader);
        existence = storages.getMethod("getExistenceFrom", LivingEntity.class);
        getMagicule = ex.getMethod("getMagicule");
        setMagicule = ex.getMethod("setMagicule", double.class);
        setEP = ex.getMethod("setEP", double.class);
        isTrueDemonLord = ex.getMethod("isTrueDemonLord");
        isTrueHero = ex.getMethod("isTrueHero");
        getMaxEP = energy.getMethod("getMaxEP", LivingEntity.class);
        getMaxMagicule = energy.getMethod("getMaxMagicule", LivingEntity.class);
        setBaseMaxEP = energy.getMethod("setBaseMaxEP", LivingEntity.class, double.class);
        markDirty = storage.getMethod("markDirty");
    }

    /** At start-up, with Tensura installed: the bridge, if this Tensura has what it needs. */
    static boolean install(ClassLoader loader) {
        try {
            TensuraBridge b = new TensuraBridge(loader);
            Compat.register(b);
            Compat.registerPool(b);
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            com.mojang.logging.LogUtils.getLogger().warn("Date A Live: Tensura is installed, but not a version this mod knows (it was written for 2.0.1.5); "
                    + "its compatibility is off: {}", e.toString());
            return false;
        }
    }

    static void install() {
        install(TensuraBridge.class.getClassLoader());
    }

    static PowerScale.TensuraRules rules() {
        return DateALiveConfig.tensuraRules();
    }

    /** One of Tensura's methods; what it throws is thrown on (Compat switches a broken source off). */
    private static Object call(Method m, Object on, Object... args) {
        try {
            return m.invoke(on, args);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("Tensura's " + m.getName() + " failed", e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Her Tensura existence (EP, magicules, titles), or null. */
    private Object existence(LivingEntity e) {
        return call(existence, null, e);
    }

    private double magicules(Object x) {
        return ((Number) call(getMagicule, x)).doubleValue();
    }

    private boolean is(Method title, Object x) {
        return Boolean.TRUE.equals(call(title, x));
    }

    /** Saved and sent to her client (ManasCore's storages). */
    private void changed(Object x) {
        if (storage.isInstance(x)) call(markDirty, x);
    }

    private double maxEP(LivingEntity e) {
        return ((Number) call(getMaxEP, null, e)).doubleValue();
    }

    /** Her max magicules (Tensura's own: the attribute, under any limit Tensura puts on it). */
    private double maxMagicules(LivingEntity e) {
        return ((Number) call(getMaxMagicule, null, e)).doubleValue();
    }

    /** Her max magicules as the game keeps it (null: this Tensura hasn't the attribute, or she hasn't). */
    private static AttributeInstance maxMagiculeAttribute(LivingEntity e) {
        Optional<Holder.Reference<Attribute>> a = BuiltInRegistries.ATTRIBUTE.getHolder(MAX_MAGICULE);
        return a.isPresent() ? e.getAttribute(a.get()) : null;
    }

    /** The magicules her Spirit's Reiryoku gave her (0: none). */
    static double spiritMagicules(LivingEntity e) {
        AttributeInstance i = maxMagiculeAttribute(e);
        AttributeModifier m = i == null ? null : i.getModifier(SPIRIT_MAGICULES);
        return m == null ? 0 : m.amount();
    }

    @Override
    public String id() {
        return "tensura";
    }

    @Override
    public String name() {
        return "Tensura: Reincarnated";
    }

    @Override
    public double multiplier(LivingEntity e) {
        PowerScale.TensuraRules t = rules();
        if (!t.enabled() || !t.powerFromEP()) return 1.0;
        return PowerScale.fromEnergy(maxEP(e) - spiritMagicules(e), t.epBaseline());       // her Spirit's own magicules aren't another mod's power
    }

    @Override
    public int coverable(Player p, int shortBy) {
        PowerScale.TensuraRules t = rules();
        if (!t.enabled() || t.reiryokuIsMagicules() || !t.magiculeBridge() || shortBy <= 0) return 0;
        Object x = existence(p);
        return x == null ? 0 : Math.min(shortBy, PowerScale.reiryokuFor(magicules(x), t));
    }

    @Override
    public int cover(Player p, int shortBy) {
        int c = coverable(p, shortBy);
        if (c <= 0) return 0;
        Object x = existence(p);
        call(setMagicule, x, Math.max(0, magicules(x) - PowerScale.magiculesFor(c, rules())));
        changed(x);
        return c;
    }

    @Override
    public double attention(Player p) {
        PowerScale.TensuraRules t = rules();
        if (!t.enabled()) return 1.0;
        Object x = existence(p);
        return x != null && (is(isTrueDemonLord, x) || is(isTrueHero, x)) ? Math.max(0, t.demonLordAttention()) / 100.0 : 1.0;
    }

    @Override
    public void appeared(LivingEntity e, String kind) {
        PowerScale.TensuraRules t = rules();
        int ep = t.ep(kind);
        if (!t.enabled() || !t.giveEP() || ep <= 0 || e.getPersistentData().getBoolean(GIVEN)) return;
        call(setBaseMaxEP, null, e, (double) ep);
        Object x = existence(e);
        if (x != null) {
            call(setEP, x, (double) ep);
            changed(x);
        }
        e.getPersistentData().putBoolean(GIVEN, true);
    }

    @Override
    public List<String> describe(Player p) {
        Object x = existence(p);
        if (x == null) return List.of();
        String title = is(isTrueDemonLord, x) ? ", True Demon Lord" : is(isTrueHero, x) ? ", True Hero" : "";
        return List.of(String.format(java.util.Locale.ROOT, "Tensura: max EP %,.0f, magicules %,.0f%s", maxEP(p), magicules(x), title));
    }

    // ================================================================================================================ Reiryoku as magicules (docs/41)
    @Override
    public boolean active() {
        PowerScale.TensuraRules t = rules();
        return t.enabled() && t.reiryokuIsMagicules();
    }

    @Override
    public double rate() {
        return Math.max(1, rules().reiryokuToMagicules());
    }

    @Override
    public double amount(Player p) {
        Object x = existence(p);
        return x == null ? 0 : magicules(x);
    }

    @Override
    public void setAmount(Player p, double amount) {
        Object x = existence(p);
        if (x == null) return;
        call(setMagicule, x, Math.max(0, amount));
        changed(x);
    }

    @Override
    public double max(Player p) {
        return maxMagicules(p);
    }

    /** Her Spirit's Reiryoku × the rate on top of her max magicules; written only when it changes. */
    @Override
    public void capacity(Player p, int reiryoku) {
        AttributeInstance i = maxMagiculeAttribute(p);
        if (i == null) return;
        double want = Math.max(0, reiryoku) * rate();
        AttributeModifier m = i.getModifier(SPIRIT_MAGICULES);
        if (want <= 0) {
            if (m != null) i.removeModifier(SPIRIT_MAGICULES);
        } else if (m == null || m.amount() != want) {
            i.addOrReplacePermanentModifier(new AttributeModifier(SPIRIT_MAGICULES, want, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @Override
    public boolean ownRegen() {
        return rules().ownRegen();
    }

    @Override
    public String unit() {
        return "magicules";
    }
}
