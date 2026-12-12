package datealive;

import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Wildfire's Female Gender Mod (wildfire_gender; docs/43), looked up by name: nothing of it is needed to build this mod, and
 * without it nothing here runs. Read from its 3.2.2 jar (with javap, never run):
 *
 * <ul>
 *   <li><b>Armor:</b> it draws its chest shape over any chestplate, wrapped in the chestplate's armor texture. This mod's
 *       Astral Dresses and the custom CR-Unit are GeckoLib models drawn from textures of their own, not their armor material's
 *       (its shape would come out in diamond or netherite for a dress, in the Mk III suit's look for the custom one), so they get its armor capability (WildfireAPI.GENDER_ARMOR_CAPABILITY, an IGenderArmor made with a
 *       Proxy) saying the model already covers the chest: it draws nothing over them. The CR-Units and DEM suits have real
 *       armor textures and are left to it.</li>
 *   <li><b>Gender:</b> each player's is in its PlayerConfig (WildfireGender.getPlayerById), MALE, FEMALE or OTHER. On a
 *       client, changing your own (updateGender, needsSync) sends it to everyone; saveGenderInfo keeps it in its file.</li>
 * </ul>
 *
 * If anything of it is missing or throws, the bridge switches itself off (and says so once in the log).
 */
@EventBusSubscriber(modid = DateALiveMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class FgmBridge {
    private FgmBridge() {}

    static final String MODID = "wildfire_gender";
    static final Logger LOG = LoggerFactory.getLogger("datealive");
    static volatile boolean broken;

    public static boolean loaded() {
        try {
            return !broken && ModList.get() != null && ModList.get().isLoaded(MODID);
        } catch (Throwable t) {
            return false;
        }
    }

    static void fail(String what, Throwable t) {
        if (!broken) LOG.warn("Date A Live: the Female Gender Mod bridge stopped working ({}) and is switched off: {}", what, t.toString());
        broken = true;
    }

    // =================================================================================================================
    // ARMOR
    // =================================================================================================================

    /** The chestplates whose model already covers the chest (GeckoLib: the Astral and Demon Dresses, the custom CR-Unit). */
    public static boolean covers(Item item) {
        return item instanceof ArmorItem a && a.getType() == ArmorItem.Type.CHESTPLATE && (item instanceof AstralDressItem || item instanceof CustomCrUnitItem);
    }

    /** What the IGenderArmor answers: it covers the chest, always hides it, holds it still; armor stands don't copy anything. */
    static Object answer(String method) {
        return switch (method) {
            case "coversBreasts", "alwaysHidesBreasts" -> Boolean.TRUE;
            case "armorStandsCopySettings" -> Boolean.FALSE;
            case "physicsResistance" -> 1.0F;
            case "tightness" -> 0.0F;
            default -> null;
        };
    }

    /** An IGenderArmor of its own (a Proxy: its interface is only known by name). */
    static Object armor(Class<?> iface) {
        return Proxy.newProxyInstance(iface.getClassLoader(), new Class<?>[]{iface}, (proxy, m, args) -> switch (m.getName()) {
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> args != null && args.length == 1 && proxy == args[0];
            case "toString" -> "Date A Live: the model covers the chest";
            default -> answer(m.getName());
        });
    }

    @SubscribeEvent
    @SuppressWarnings("unchecked")
    public static void registerArmor(RegisterCapabilitiesEvent event) {
        if (!loaded()) return;
        try {
            Class<?> api = Class.forName("com.wildfire.api.WildfireAPI");
            Class<?> iface = Class.forName("com.wildfire.api.IGenderArmor");
            ItemCapability<Object, Void> cap = (ItemCapability<Object, Void>) api.getField("GENDER_ARMOR_CAPABILITY").get(null);
            Object armor = armor(iface);
            List<ItemLike> items = new ArrayList<>();
            for (Item item : net.minecraft.core.registries.BuiltInRegistries.ITEM) if (covers(item)) items.add(item);
            if (!items.isEmpty()) event.registerItem(cap, (stack, ctx) -> armor, items.toArray(new ItemLike[0]));
            LOG.info("Date A Live: told the Female Gender Mod that {} chestplates already cover the chest", items.size());
        } catch (Throwable t) {
            fail("armor", t);
        }
    }

    // =================================================================================================================
    // GENDER (client: a player's, and your own)
    // =================================================================================================================

    private static Method byId, getGender, updateGender, save;
    private static Field needsSync;
    private static Class<?> genderEnum;

    private static boolean look() throws ReflectiveOperationException {
        if (byId != null) return true;
        Class<?> main = Class.forName("com.wildfire.main.WildfireGender");
        Class<?> config = Class.forName("com.wildfire.main.entitydata.PlayerConfig");
        Class<?> entity = Class.forName("com.wildfire.main.entitydata.EntityConfig");
        genderEnum = Class.forName("com.wildfire.main.Gender");
        getGender = entity.getMethod("getGender");
        updateGender = config.getMethod("updateGender", genderEnum);
        save = config.getMethod("saveGenderInfo", config);
        needsSync = config.getField("needsSync");
        byId = main.getMethod("getPlayerById", UUID.class);
        return true;
    }

    /** A player's gender there (MALE, FEMALE, OTHER), or null (it doesn't know them yet, or it isn't there). */
    public static String gender(UUID id) {
        if (!loaded()) return null;
        try {
            look();
            Object cfg = byId.invoke(null, id);
            Object g = cfg == null ? null : getGender.invoke(cfg);
            return g instanceof Enum<?> e ? e.name() : null;
        } catch (Throwable t) {
            fail("gender", t);
            return null;
        }
    }

    /** Your own gender there (it tells everyone); save: keep it in its file too (not for a Spirit's time as a girl). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean setGender(UUID id, String name, boolean keep) {
        if (!loaded() || name == null) return false;
        try {
            look();
            Object cfg = byId.invoke(null, id);
            if (cfg == null) return false;
            Object g = Enum.valueOf((Class) genderEnum, name);
            updateGender.invoke(cfg, g);
            needsSync.setBoolean(cfg, true);
            if (keep) save.invoke(null, cfg);
            return true;
        } catch (Throwable t) {
            fail("setting the gender", t);
            return false;
        }
    }
}
