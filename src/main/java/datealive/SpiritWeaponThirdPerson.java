package datealive;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * The spirit weapons' arms in third person (F5, and other players).
 * <ul>
 *   <li>The heavy weapons are held ready with both hands and swung through the same combo as in first person (a slash, a
 *   reverse slash, a slam), your body turning with each swing. Your own swings come from {@link SpiritWeaponAttacks}, other
 *   players' from {@link SpiritWeaponRemote}.</li>
 *   <li>Charging Sandalphon's slash raises it over your right shoulder; letting it go swings it down from there.</li>
 *   <li>Casting Halvanhelev, your arms hold the giant sword up and bring it down with it.</li>
 *   <li>Zafkiel's guns are raised to aim while you sneak (the musket shouldered, the pistol held out in both hands), and each
 *   shot kicks your arms up.</li>
 * </ul>
 * The legs, the lean and the rest of the body are {@link FullBodyAnimations}, which play the same arms from
 * {@link SpiritWeaponBody}, so with or without them the arms are the same.
 *
 * <p>The pose is our own arm pose, added to the game's list of arm poses through {@code META-INF/enumextensions.json} (it
 * needs {@code enumExtensions="META-INF/enumextensions.json"} in your {@code neoforge.mods.toml}). Without it, players hold the
 * weapons with both hands but don't swing them in third person. CLIENT ONLY.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID, value = Dist.CLIENT)
public final class SpiritWeaponThirdPerson {
    private SpiritWeaponThirdPerson() {}

    private static final org.slf4j.Logger LOG = LogUtils.getLogger();

    /** Our arm pose: two-handed, moved by {@link #applyTransform}. Named in META-INF/enumextensions.json. */
    public static final EnumProxy<HumanoidModel.ArmPose> ARM_POSE = new EnumProxy<>(HumanoidModel.ArmPose.class, true,
            (IArmPoseTransformer) SpiritWeaponThirdPerson::applyTransform);

    private static HumanoidModel.ArmPose pose;
    private static boolean missing;

    /** The arm pose for a spirit weapon in the main hand: ours, or the crossbow hold if ours isn't there. */
    public static HumanoidModel.ArmPose pose() {
        if (pose == null && !missing) {
            try {
                pose = ARM_POSE.getValue();
            } catch (Throwable t) {
                pose = null;
            }
            if (pose == null) {
                missing = true;
                LOG.warn("Date A Live: the spirit weapons' third-person swing needs enumExtensions=\"META-INF/enumextensions.json\" in neoforge.mods.toml; using the crossbow hold.");
            }
        }
        return pose != null ? pose : HumanoidModel.ArmPose.CROSSBOW_HOLD;
    }

    // ================================================================================================================ who's doing what
    /** Players letting a charged slash go: when (this client's game time). */
    static final Map<Integer, Double> RELEASES = new HashMap<>();
    /** Players casting Halvanhelev: the giant sword's entity. */
    static final Map<Integer, Integer> CASTS = new HashMap<>();
    /** Players' last shots with Zafkiel's guns: when (this client's game time). */
    static final Map<Integer, Double> SHOTS = new HashMap<>();
    /** How charged each player's Sandalphon looks: {last tick, this tick}. */
    static final Map<Integer, float[]> CHARGES = new HashMap<>();
    /** After you let go, the charging pose eases back down this much a tick (the swing takes over from it). */
    static final float CHARGE_FALL = 0.25F;

    /** This player let a charged slash go just now. */
    static void released(Player player) {
        Double now = gameTime(0);
        if (now != null) RELEASES.put(player.getId(), now);
    }

    /** This player started a swing of the combo: it takes over from a charged slash they let go before it. */
    static void swung(Player player) {
        RELEASES.remove(player.getId());
    }

    /** This player is casting Halvanhelev (the giant sword {@code sword}). */
    static void casting(Player player, Entity sword) {
        CASTS.put(player.getId(), sword.getId());
    }

    /** This player fired one of Zafkiel's guns just now. */
    static void shot(Player player) {
        Double now = gameTime(0);
        if (now != null) SHOTS.put(player.getId(), now);
    }

    /** This client's game time with partial ticks, or null with no world. */
    static Double gameTime(float pt) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? null : mc.level.getGameTime() + (double) pt;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            RELEASES.clear();
            CASTS.clear();
            SHOTS.clear();
            CHARGES.clear();
            FullBodyAnimations.get().tick(null);
            return;
        }
        double now = mc.level.getGameTime();
        RELEASES.values().removeIf(t -> !(now - t >= 0 && now - t < SpiritWeaponBody.RELEASE_TICKS + 2));
        SHOTS.values().removeIf(t -> !(now - t >= 0 && now - t < 40));
        CASTS.values().removeIf(id -> !(mc.level.getEntity(id) instanceof HalvanhelevEntity hv) || hv.tickCount > SpiritWeaponBody.CAST_TICKS);
        // how charged each player's Sandalphon looks: up with the charge, easing back down after they let go
        Map<Integer, float[]> next = new HashMap<>();
        for (Player p : mc.level.players()) {
            float[] c = CHARGES.get(p.getId());
            float last = c == null ? 0 : c[1];
            ItemStack using = p.getUseItem();
            float charge = SpiritWeapons.style(using) == SpiritWeaponStyle.GREATSWORD ? SandalphonSwordItem.getCharge(using, p) : 0;   // (not eating)
            float shown = Math.max(charge, last - CHARGE_FALL);
            if (shown > 0 || last > 0) next.put(p.getId(), new float[]{last, Math.max(0, shown)});
        }
        CHARGES.clear();
        CHARGES.putAll(next);
        FullBodyAnimations.get().tick(mc.level);
    }

    /** How charged this player's Sandalphon looks (0..1), between ticks. */
    static float charge(int id, float pt) {
        float[] c = CHARGES.get(id);
        return c == null ? 0 : Mth.lerp(pt, c[0], c[1]);
    }

    // ================================================================================================================ the arms
    /** Sets both arms for this player (the body's turn too): their swing, charge, cast, or the two-handed hold; or a gun's aim. */
    public static void applyTransform(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        SpiritWeaponStyle gun = entity instanceof Player p ? SpiritWeapons.style(p.getMainHandItem()) : null;
        if (gun != null && !gun.melee) {
            gunTransform(model, entity, gun);
            return;
        }
        float pt = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        double[] look = new double[1];
        SpiritWeaponStyle.Arms a = arms(entity, pt, look);
        if (entity.getMainArm() == HumanoidArm.LEFT) a = a.mirrored();
        float headX = model.head.xRot * (float) look[0], headY = model.head.yRot * (float) look[0], body = (float) a.bodyY();
        model.body.yRot = body;
        model.rightArm.xRot = (float) a.rightX() + headX;
        model.rightArm.yRot = (float) a.rightY() + headY + body;
        model.rightArm.zRot = (float) a.rightZ();
        model.leftArm.xRot = (float) a.leftX() + headX;
        model.leftArm.yRot = (float) a.leftY() + headY + body;
        model.leftArm.zRot = (float) a.leftZ();
        // the shoulders turn with the body (like the game's own attack swing)
        model.rightArm.z = Mth.sin(body) * 5.0F;
        model.rightArm.x = -Mth.cos(body) * 5.0F;
        model.leftArm.z = -Mth.sin(body) * 5.0F;
        model.leftArm.x = Mth.cos(body) * 5.0F;
    }

    /**
     * The arms for this player now (right-handed), and how much their looking up and down moves them ({@code look[0]}):
     * casting Halvanhelev, else letting a charged slash go, else a swing of the combo, else charging, else just holding it
     * (Michael's Key its own way: {@link SpiritWeaponStyle#hold}).
     */
    static SpiritWeaponStyle.Arms arms(LivingEntity entity, float pt, double[] look) {
        look[0] = 1;
        if (!(entity instanceof Player player)) return SpiritWeaponStyle.HOLD;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            Integer sword = CASTS.get(player.getId());
            if (sword != null && mc.level.getEntity(sword) instanceof HalvanhelevEntity hv && hv.tickCount + pt < SpiritWeaponBody.CAST_TICKS) {
                look[0] = 0;
                return SpiritWeaponBody.castArms(hv.tickCount + pt);
            }
            Double released = RELEASES.get(player.getId());
            double since = released == null ? -1 : mc.level.getGameTime() + pt - released;
            if (since >= 0 && since < SpiritWeaponBody.RELEASE_TICKS) {
                look[0] = SpiritWeaponStyle.lookFollow(SpiritWeaponBody.releaseSwing(since));
                return SpiritWeaponBody.releaseArms(since);
            }
        }
        SpiritWeaponStyle style = SpiritWeapons.melee(player.getMainHandItem());
        double[] s = state(entity);
        if (s[0] > 0 || s[2] > 0) {
            look[0] = SpiritWeaponStyle.lookFollow(s[0]);
            return SpiritWeaponStyle.arms(style, s[0], (int) s[1], s[2]);
        }
        float c = charge(player.getId(), pt);
        return c > 0 ? SpiritWeaponStyle.chargeArms(c) : SpiritWeaponStyle.hold(style);
    }

    /** {swing, combo, chained} for whoever this is: you (your own attacks) or another player (as the server told us). */
    static double[] state(LivingEntity entity) {
        if (!(entity instanceof Player player)) return new double[]{0, 0, 0};
        SpiritWeaponStyle style = SpiritWeapons.melee(player.getMainHandItem());
        if (style == null) return new double[]{0, 0, 0};
        Minecraft mc = Minecraft.getInstance();
        float pt = mc.getTimer().getGameTimeDeltaPartialTick(false);
        if (player == mc.player) {
            float now = player.tickCount + pt;
            return new double[]{SpiritWeaponAttacks.progress(now, style), SpiritWeaponAttacks.combo(), SpiritWeaponAttacks.chainedFrom(now, style)};
        }
        if (mc.level == null) return new double[]{0, 0, 0};
        return SpiritWeaponRemote.state(player.getId(), mc.level.getGameTime() + pt, style);
    }

    // ================================================================================================================ guns
    /** Aiming a gun in third person: sneaking with it, not sprinting (as in first person). */
    static boolean aiming(LivingEntity entity) {
        return entity.isShiftKeyDown() && !entity.isSprinting();
    }

    /** How far this player's last shot kicks their arms up now (radians). */
    static double kick(LivingEntity entity, SpiritWeaponStyle gun, float pt) {
        Double at = SHOTS.get(entity.getId());
        Double now = gameTime(pt);
        return at == null || now == null ? 0 : gun.armKick(now - at);
    }

    /** Our pose for a gun in the main hand while it's aimed or kicking; otherwise the game's own (null). */
    static HumanoidModel.ArmPose gunPose(LivingEntity entity, ItemStack stack) {
        SpiritWeaponStyle gun = SpiritWeapons.style(stack);
        if (gun == null || gun.melee) return null;
        float pt = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        return aiming(entity) || kick(entity, gun, pt) > 0 ? pose() : null;
    }

    /**
     * A gun's arms: aimed (the musket shouldered like a crossbow with the other hand under its barrel, the pistol held out in
     * both hands), or held like any item; either way kicked up by a shot. Sneaking (which aiming is) lowers every pose's arms
     * afterwards, so that's made up for here, keeping the gun on what you look at.
     */
    static void gunTransform(HumanoidModel<?> model, LivingEntity entity, SpiritWeaponStyle gun) {
        float kick = (float) kick(entity, gun, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        boolean right = entity.getMainArm() == HumanoidArm.RIGHT;
        ModelPart main = right ? model.rightArm : model.leftArm, off = right ? model.leftArm : model.rightArm;
        float side = right ? 1 : -1;
        if (!aiming(entity)) {
            main.xRot = main.xRot * 0.5F - (float) (Math.PI / 10) - kick;       // the game's item hold, kicked up
            main.yRot = 0;
            return;
        }
        float level = -(float) (Math.PI / 2) + model.head.xRot - (model.crouching ? 0.4F : 0);
        if (gun == SpiritWeaponStyle.MUSKET) {
            main.yRot = side * -0.3F + model.head.yRot;
            off.yRot = side * 0.6F + model.head.yRot;
            main.xRot = level + 0.1F - kick;
            off.xRot = level + (float) (Math.PI / 2) - 1.5F - kick;
        } else {
            main.yRot = side * -0.1F + model.head.yRot;
            off.yRot = side * 0.5F + model.head.yRot;
            main.xRot = level - kick;
            off.xRot = level - kick * 0.8F;
        }
    }
}
