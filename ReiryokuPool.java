package datealive;

import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * A player's Reiryoku (docs/41): the one place the mod reads and changes it.
 *
 * <p>Normally it's this mod's own: the REIRYOKU attachment, its bar and its regen. With Tensura: Reincarnated installed and
 * {@code [tensura] reiryokuIsMagicules} on, it's Tensura's magicules instead (Compat.Pool):
 * <ul>
 *   <li>1 Reiryoku is {@code reiryokuToMagicules} magicules (1,000).</li>
 *   <li>Her Spirit's Reiryoku raises her max magicules by as much (Shido's share of each sealed Spirit too).</li>
 *   <li>Tensura regenerates them; this mod's regen and bar are off.</li>
 *   <li>Tensura's own menus say Reiryoku where they said Magicule (a built-in resource pack, added only with Tensura).</li>
 * </ul>
 * Everything else in the mod still counts in Reiryoku: costs, drains and refills come through here and are converted.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class ReiryokuPool {
    private ReiryokuPool() {}

    /** How often her max magicules follow her Spirit's Reiryoku (ticks). */
    static final int CAPACITY_EVERY = 20;

    /** Whether her Reiryoku is another mod's now (Tensura's magicules). */
    public static boolean magicules(Player p) {
        return Compat.pool() != null;
    }

    /** Her Reiryoku now. */
    public static int get(Player p) {
        Compat.Pool x = Compat.pool();
        if (x != null) {
            Double v = Compat.pooled(x, () -> x.amount(p), null);
            if (v != null) return PowerScale.whole(v, x.rate());
        }
        return p.getData(DateALiveMod.REIRYOKU);
    }

    /** The most she can hold. */
    public static int max(Player p) {
        Compat.Pool x = Compat.pool();
        if (x != null) {
            Double v = Compat.pooled(x, () -> x.max(p), null);
            if (v != null) return PowerScale.whole(v, x.rate());
        }
        return SpiritStats.getForPlayer(p).maxReiryoku();
    }

    /** Sets her Reiryoku (never below 0). With magicules, only the difference changes: what's left over a whole Reiryoku stays. */
    public static void set(Player p, int reiryoku) {
        int v = Math.max(0, reiryoku);
        Compat.Pool x = Compat.pool();
        if (x != null) {
            Boolean done = Compat.pooled(x, () -> {
                double now = x.amount(p);
                x.setAmount(p, PowerScale.change(now, PowerScale.whole(now, x.rate()), v, x.rate()));
                return true;
            }, null);
            if (done != null) return;
        }
        p.setData(DateALiveMod.REIRYOKU, v);
    }

    /** Takes some away (a drain, an upkeep): never below 0. */
    public static void spend(Player p, int reiryoku) {
        if (reiryoku <= 0) return;
        Compat.Pool x = Compat.pool();
        if (x != null) {
            Boolean done = Compat.pooled(x, () -> {
                x.setAmount(p, Math.max(0, x.amount(p) - reiryoku * x.rate()));
                return true;
            }, null);
            if (done != null) return;
        }
        p.setData(DateALiveMod.REIRYOKU, Math.max(0, p.getData(DateALiveMod.REIRYOKU) - reiryoku));
    }

    /** Full (a crystal, a seal, a ritual, Michael's Shifuru). With magicules, her max first follows her Spirit's Reiryoku. */
    public static void fill(Player p) {
        Compat.Pool x = Compat.pool();
        if (x != null) {
            Boolean done = Compat.pooled(x, () -> {
                x.capacity(p, capacity(p));
                x.setAmount(p, Math.max(x.amount(p), x.max(p)));
                return true;
            }, null);
            if (done != null) return;
        }
        p.setData(DateALiveMod.REIRYOKU, SpiritStats.getForPlayer(p).maxReiryoku());
    }

    /** Her Spirit's power taken away (purified): this mod's Reiryoku to 0; with magicules, the share her Spirit gave her. */
    public static void lose(Player p) {
        Compat.Pool x = Compat.pool();
        if (x != null) {
            Boolean done = Compat.pooled(x, () -> {
                x.capacity(p, 0);
                x.setAmount(p, Math.min(x.amount(p), x.max(p)));
                return true;
            }, null);
            if (done != null) return;
        }
        p.setData(DateALiveMod.REIRYOKU, 0);
    }

    /** Whether this mod's regen fills it: always for its own Reiryoku; with magicules only if {@code ownRegen} says so. */
    public static boolean regenerates(Player p) {
        Compat.Pool x = Compat.pool();
        return x == null || Boolean.TRUE.equals(Compat.pooled(x, x::ownRegen, false));
    }

    /** Her Spirit's Reiryoku that counts toward her max magicules (0 if spiritMagicules is off). */
    static int capacity(Player p) {
        return DateALiveConfig.tensuraRules().spiritMagicules() ? Math.max(0, SpiritStats.getForPlayer(p).maxReiryoku()) : 0;
    }

    /** Every second: her max magicules follow her Spirit's Reiryoku (levels, sealing, a new Angel); none when the pool is off. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player p = event.getEntity();
        if (p.level().isClientSide() || p.tickCount % CAPACITY_EVERY != 0) return;
        Compat.Pool any = Compat.registeredPool();
        if (any == null) return;
        boolean on = Compat.pool() == any;
        Compat.pooled(any, () -> {
            any.capacity(p, on ? capacity(p) : 0);
            return true;
        }, null);
    }

    /** The resource pack that renames Tensura's Magicule to Reiryoku: with Tensura only, always on, above every other pack. */
    static final String RENAME_PACK = "resourcepacks/tensura_reiryoku";

    /** Registered on the mod bus (DateALiveMod). */
    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != net.minecraft.server.packs.PackType.CLIENT_RESOURCES || !ModList.get().isLoaded("tensura")) return;
        event.addPackFinders(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, RENAME_PACK),
                net.minecraft.server.packs.PackType.CLIENT_RESOURCES, net.minecraft.network.chat.Component.literal("Date A Live: Tensura's Magicule as Reiryoku"),
                net.minecraft.server.packs.repository.PackSource.BUILT_IN, true, net.minecraft.server.packs.repository.Pack.Position.TOP);
    }
}
