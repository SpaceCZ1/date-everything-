package datealive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Your attacks with the heavy spirit weapons (Sandalphon, the halberds, Nahemah), like Better Combat: each click is a slow,
 * heavy swing, attacks in a row make a combo (a slash, a reverse slash, a slam), and with heavy attacks on ([weapons]
 * heavyAttacks) the blow lands when the swing gets there, not on the click, and a click during a swing starts the next one as
 * soon as it can. A whoosh as each swing starts, a heavy thud and a small shake when a blow lands. Everyone around sees your
 * swings ({@link SpiritWeaponSwingPayload}). The first-person drawing is {@link SandalphonFirstPerson} and
 * {@link SpiritWeaponFirstPerson}, third person {@link SpiritWeaponThirdPerson}. CLIENT ONLY.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID, value = Dist.CLIENT)
public final class SpiritWeaponAttacks {
    private SpiritWeaponAttacks() {}

    /** Attacking again starts the next attack only once the current one is this far through (it flows straight on from there),
     *  so fast clicking doesn't jerk it. With heavy attacks, a click before that starts it then. */
    static final float RESTART_AFTER = 0.75F;
    /** The combo goes on if you attack again within this long (ticks) after an attack ends; after a longer pause it starts over. */
    static final float COMBO_PAUSE_TICKS = 10;
    /** How hard a landed blow shakes the view (degrees), and for how long (ticks). */
    static final float HIT_SHAKE = 0.9F;
    static final int HIT_SHAKE_TICKS = 7;

    /** The weapon of the current (or last) attack. */
    private static SpiritWeaponStyle style = SpiritWeaponStyle.GREATSWORD;
    /** When the current attack started (ticks), and the main arm's swing as last seen (to spot a new swing). */
    private static float slashStart = -1000;
    /** Which attack of the combo this is (0 = slash, 1 = reverse slash, 2 = slam), and how far through the one before it was
     *  when it followed straight on (0 = it started from rest). */
    private static int combo;
    private static float chainedFrom;
    /** Heavy attacks: the current attack's blow hasn't landed yet, and a click came during it (the next one starts as soon as
     *  it can). The whoosh has played. */
    private static boolean blowPending, queued, whooshed = true;
    private static boolean wasSwinging;
    private static int lastSwingTime;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        // a new swing of the main arm that we didn't start (mining with it, an old-style swing): a heavy swing too
        boolean started = player.swinging && player.swingingArm == InteractionHand.MAIN_HAND && (!wasSwinging || player.swingTime < lastSwingTime);
        wasSwinging = player.swinging;
        lastSwingTime = player.swingTime;
        SpiritWeaponStyle held = SpiritWeapons.melee(player.getMainHandItem());
        if (started && held != null) startSlash(player.tickCount, held);
        heavyTick(mc, player, held, player.tickCount);
    }

    /**
     * A click with a heavy weapon (at a creature or at nothing; blocks are mined as usual). Heavy attacks: the swing starts and
     * the blow lands when the blade gets there ({@link #heavyTick}). Otherwise the hit lands now, like vanilla, and the swing is
     * ours. Either way, vanilla's quick arm swing is left out (everyone sees ours instead). Firing a gun doesn't swing it either.
     */
    @SubscribeEvent
    public static void onAttackKey(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (event.getHand() != InteractionHand.MAIN_HAND || player == null) return;
        if (event.isUseItem()) {
            // firing Zafkiel's guns: the shot kicks the gun back (SpiritWeaponFirstPerson), it doesn't swipe it like a punch
            SpiritWeaponStyle gun = SpiritWeapons.style(player.getMainHandItem());
            if (gun != null && !gun.melee) event.setSwingHand(false);
            return;
        }
        if (!event.isAttack()) return;
        SpiritWeaponStyle held = SpiritWeapons.melee(player.getMainHandItem());
        if (held == null || !animated(held)) return;
        if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK) return;
        event.setSwingHand(false);
        if (heavyAttacks(mc)) {
            event.setCanceled(true);                     // no hit now: it lands with the swing
            attack(player.tickCount, held);
        } else {
            startSlash(player.tickCount, held);          // vanilla's hit lands now; the swing is ours
        }
    }

    /** This weapon is drawn our way (Sandalphon only with the two-handed view on). */
    static boolean animated(SpiritWeaponStyle s) {
        return s != SpiritWeaponStyle.GREATSWORD || DateALiveConfig.sandalphonFirstPerson();
    }

    /** Heavy attacks are on, and you're in first person (where you see the swing). */
    static boolean heavyAttacks(Minecraft mc) {
        return DateALiveConfig.weaponsHeavyAttacks() && mc.options.getCameraType().isFirstPerson();
    }

    /** A heavy attack's click: the next attack now, or as soon as the current one can be followed on. */
    static void attack(float now, SpiritWeaponStyle s) {
        float p = slashProgress(now);
        if (p > 0 && p < RESTART_AFTER && s == style) {
            queued = true;
            return;
        }
        startSlash(now, s);
        blowPending = true;
    }

    /** Sandalphon's attack (for the tests and the old callers). */
    static void attack(float now) {
        attack(now, SpiritWeaponStyle.GREATSWORD);
    }

    /**
     * Each tick: the whoosh as the swing starts, a pending blow lands once the blade reaches its hit (on whatever is under the
     * crosshair then), and a click that came during the swing starts the next attack as soon as it can. Blow and click are
     * dropped if you put the weapon away or switch to another (or time went back: respawned).
     */
    static void heavyTick(Minecraft mc, LocalPlayer player, SpiritWeaponStyle held, float now) {
        if (held != style || now < slashStart) {
            blowPending = false;
            queued = false;
            whooshed = true;
            return;
        }
        float raw = (now - slashStart) / ticks();
        if (!whooshed && raw >= SpiritWeaponStyle.swingStart() - 0.02) {
            whooshed = true;
            whoosh(player, style);
        }
        if (blowPending && raw >= style.hitTime(combo)) {
            blowPending = false;
            land(mc, player);
        }
        float p = slashProgress(now);
        if (queued && (p == 0 || p >= RESTART_AFTER)) {
            queued = false;
            startSlash(now, style);
            blowPending = true;
        }
    }

    /** Sandalphon's tick (for the tests). */
    static void heavyTick(Minecraft mc, LocalPlayer player, boolean holding, float now) {
        heavyTick(mc, player, holding ? SpiritWeaponStyle.GREATSWORD : null, now);
    }

    /** The blow lands: like vanilla's attack, on the creature under the crosshair (a thud and a shake), or a miss. */
    static void land(Minecraft mc, LocalPlayer player) {
        if (mc.gameMode == null) return;
        if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY && mc.hitResult instanceof EntityHitResult hit) {
            mc.gameMode.attack(player, hit.getEntity());
            player.level().playLocalSound(hit.getEntity().getX(), hit.getEntity().getY(), hit.getEntity().getZ(),
                    SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, 0.8F, 0.65F + 0.1F * style.whooshPitch, false);
            ScreenShake.start(HIT_SHAKE, HIT_SHAKE_TICKS);
        } else {
            player.resetAttackStrengthTicker();
        }
    }

    /** The whoosh of a heavy swing (lower for heavier weapons), at whoever swings it. */
    static void whoosh(net.minecraft.world.entity.player.Player player, SpiritWeaponStyle s) {
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS,
                0.9F, s.whooshPitch, false);
    }

    /**
     * Starts an attack now, unless one is still in its first part (then it finishes first). Within the end of the last one
     * or soon after it, it's the next attack of the combo; after a pause (or with another weapon), the combo starts over.
     * Everyone around is told, so they see it too.
     */
    static void startSlash(float now, SpiritWeaponStyle s) {
        startSlash(now, s, false);
    }

    /**
     * {@link #startSlash(float, SpiritWeaponStyle)}; {@code charged}: it's your charged slash going off, which the server has
     * already told everyone about (and which has its own animation), so it isn't sent on.
     */
    static void startSlash(float now, SpiritWeaponStyle s, boolean charged) {
        float p = slashProgress(now);
        if (p > 0 && p < RESTART_AFTER && s == style) return;
        boolean follows = s == style && now >= slashStart && now - slashStart < ticks() + COMBO_PAUSE_TICKS;
        combo = follows ? (combo + 1) % SpiritWeaponStyle.COMBO : 0;
        chainedFrom = s == style ? p : 0;                      // 0 when the last one is over
        style = s;
        slashStart = now;
        whooshed = false;
        if (charged) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() != null) PacketDistributor.sendToServer(new SpiritWeaponSwingPayload(combo, chainedFrom));
        if (mc.player != null) {
            SpiritWeaponThirdPerson.swung(mc.player);
            FullBodyAnimations.get().attack(mc.player, s, combo, chainedFrom > 0);
        }
    }

    /** Sandalphon's attack (for the tests and the old callers). */
    static void startSlash(float now) {
        startSlash(now, SpiritWeaponStyle.GREATSWORD);
    }

    /** How hard letting loose a charged slash shakes the view (degrees), and for how long (ticks). */
    static final float CHARGED_SHAKE = 1.6F;
    static final int CHARGED_SHAKE_TICKS = 9;

    /**
     * The server says your charged slash went off: in first person it swings as the next attack of the combo; in third person
     * it's swung down from where you held it charging ({@link SpiritWeaponThirdPerson}, {@link FullBodyAnimations}); the view jolts.
     */
    static void chargedSwing() {
        LocalPlayer player = Minecraft.getInstance().player;
        SpiritWeaponStyle held = player == null ? null : SpiritWeapons.melee(player.getMainHandItem());
        if (held == null) return;
        startSlash(player.tickCount, held, true);
        SpiritWeaponThirdPerson.released(player);
        FullBodyAnimations.get().charged(player);
        ScreenShake.start(CHARGED_SHAKE, CHARGED_SHAKE_TICKS);
    }

    /** The weapon of the current (or last) attack. */
    static SpiritWeaponStyle style() {
        return style;
    }

    /** How long the current attack takes (ticks). */
    static float ticks() {
        return style.ticks;
    }

    /** Which attack of the combo is (or was last) playing: 0 = slash, 1 = reverse slash, 2 = slam. */
    static int combo() {
        return combo;
    }

    /** How far through the attack before it the current one started (0 = from rest, or no attack under way). */
    static float chainedFrom(float now) {
        return now >= slashStart && now - slashStart < ticks() ? chainedFrom : 0;
    }

    /** How far through the attack we are (0..1), or 0 when not attacking. */
    static float slashProgress(float now) {
        float p = (now - slashStart) / ticks();
        return p > 0 && p < 1 ? p : 0;
    }

    /** How far through an attack with this weapon we are (0 when the current attack is another weapon's). */
    static float progress(float now, SpiritWeaponStyle s) {
        return s == style ? slashProgress(now) : 0;
    }

    /** How far through the attack before it this weapon's current attack started (0 for another weapon's). */
    static float chainedFrom(float now, SpiritWeaponStyle s) {
        return s == style ? chainedFrom(now) : 0;
    }
}
