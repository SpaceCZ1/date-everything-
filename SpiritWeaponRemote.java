package datealive;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Other players' swings with heavy spirit weapons, as the server passes them on, for drawing them in third person. CLIENT ONLY. */
@EventBusSubscriber(modid = DateALiveMod.MODID, value = Dist.CLIENT)
public final class SpiritWeaponRemote {
    private SpiritWeaponRemote() {}

    /** One player's current swing: when it started (this client's game time), which attack, chained from where, with what. */
    record Swing(double start, int combo, float chainedFrom, SpiritWeaponStyle style, boolean[] whooshed) {}

    static final Map<Integer, Swing> SWINGS = new HashMap<>();

    /** From the server: a player's swing, charged slash or shot (about yourself: your charged slash went off). */
    static void onSync(SpiritWeaponSwingSyncPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (p.entityId() == mc.player.getId()) {
            if (p.combo() == SpiritWeaponSwingSyncPayload.CHARGED) SpiritWeaponAttacks.chargedSwing();
            return;
        }
        if (!(mc.level.getEntity(p.entityId()) instanceof Player pl)) return;
        if (p.combo() == SpiritWeaponSwingSyncPayload.SHOT) {
            SpiritWeaponThirdPerson.shot(pl);
            return;
        }
        SpiritWeaponStyle style = SpiritWeapons.melee(pl.getMainHandItem());
        if (style == null) return;
        if (p.combo() == SpiritWeaponSwingSyncPayload.CHARGED) {
            // swung down from where they held it charging: its own arms and animation, and the whoosh right away
            SWINGS.remove(p.entityId());
            SpiritWeaponThirdPerson.released(pl);
            FullBodyAnimations.get().charged(pl);
            SpiritWeaponAttacks.whoosh(pl, style);
            return;
        }
        int combo = Math.floorMod(p.combo(), SpiritWeaponStyle.COMBO);
        float chained = Float.isFinite(p.chainedFrom()) ? Math.max(0, Math.min(0.999F, p.chainedFrom())) : 0;
        SWINGS.put(p.entityId(), new Swing(mc.level.getGameTime(), combo, chained, style, new boolean[1]));
        SpiritWeaponThirdPerson.swung(pl);
        FullBodyAnimations.get().attack(pl, style, combo, chained > 0);
    }

    /** How far through their swing a player is at {@code time} (this client's game time with partial ticks): {swing, combo, chained}. */
    static double[] state(int entityId, double time, SpiritWeaponStyle holding) {
        Swing s = SWINGS.get(entityId);
        if (s == null || s.style != holding) return new double[]{0, 0, 0};
        double p = (time - s.start) / s.style.ticks;
        if (!(p >= 0 && p < 1)) return new double[]{0, s.combo, 0};
        return new double[]{p, s.combo, s.chainedFrom};
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            SWINGS.clear();
            return;
        }
        long now = mc.level.getGameTime();
        Iterator<Map.Entry<Integer, Swing>> it = SWINGS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Swing> en = it.next();
            Swing s = en.getValue();
            double p = (now - s.start) / s.style.ticks;
            if (p >= 1.5 || p < 0) {                                  // long over (or the world changed): forget it
                it.remove();
                continue;
            }
            if (!s.whooshed[0] && p >= SpiritWeaponStyle.swingStart() - 0.02) {
                s.whooshed[0] = true;
                if (mc.level.getEntity(en.getKey()) instanceof Player pl) SpiritWeaponAttacks.whoosh(pl, s.style);
            }
        }
    }
}
