package datealive;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/**
 * The other spirit weapons in first person, drawn as the game draws them in your hand, but moving with weight:
 * <ul>
 *   <li>Camael's and Michael's halberds and Nahemah swing through the same combo as Sandalphon (a slash, a reverse slash, a
 *   slam), timed by {@link SpiritWeaponAttacks}, and don't dip after every attack.</li>
 *   <li>Zafkiel's pistol and musket handle like the guns in Timeless and Classics Zero: hold sneak to aim down the sights (the
 *   gun comes to the middle and the view zooms in), each shot kicks the gun back and your aim up, the gun sways behind your
 *   turns, and it's lowered while you sprint.</li>
 * </ul>
 * CLIENT ONLY.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID, value = Dist.CLIENT)
public final class SpiritWeaponFirstPerson {
    private SpiritWeaponFirstPerson() {}

    /** Aiming down the sights takes this many ticks to come up (and to go back down). */
    static final float AIM_TICKS = 4;
    /** How far turning drags the gun behind (blocks per degree turned in a tick), at most SWAY_MAX blocks, easing back. */
    static final float SWAY = 0.0022F, SWAY_MAX = 0.06F, SWAY_EASE = 0.45F;

    private static float aim, aimO, sprint, sprintO;
    private static float swayX, swayY, swayXO, swayYO;
    private static float lastYaw, lastPitch;
    private static boolean wasCooling;
    private static Item cooledItem;
    /** When the last shot was fired (ticks). */
    private static float shotAt = -1000;
    /** When the weapon was last drawn and started rising, and which it was. */
    private static float lastDrawn = -1000, raiseStart = -1000;
    private static Item lastItem;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        aimO = aim;
        sprintO = sprint;
        swayXO = swayX;
        swayYO = swayY;
        if (player == null) return;
        SpiritWeaponStyle s = SpiritWeapons.style(player.getMainHandItem());
        boolean gun = s != null && !s.melee;
        // aiming: sneaking with a gun, not sprinting
        float aimTarget = gun && player.isShiftKeyDown() && !player.isSprinting() ? 1 : 0;
        if (aimTarget > aim) aim = Math.min(aimTarget, aim + 1 / AIM_TICKS);
        else if (aimTarget < aim) aim = Math.max(aimTarget, aim - 1 / AIM_TICKS);
        sprint += ((player.isSprinting() && !player.isUsingItem() ? 1 : 0) - sprint) * 0.3F;
        // sway: the gun lags behind your turns, then eases back (less while aiming)
        float dYaw = Mth.wrapDegrees(player.getYRot() - lastYaw), dPitch = player.getXRot() - lastPitch;
        lastYaw = player.getYRot();
        lastPitch = player.getXRot();
        float k = 1 - 0.6F * aim;
        swayX = Mth.clamp(swayX * SWAY_EASE - dYaw * SWAY * k, -SWAY_MAX, SWAY_MAX);
        swayY = Mth.clamp(swayY * SWAY_EASE + dPitch * SWAY * k, -SWAY_MAX, SWAY_MAX);
        // a shot: the cooldown of the gun in your hand has just started (the server only starts it when the shot went off);
        // switching to a gun that's still cooling down from earlier isn't one
        Item held = player.getMainHandItem().getItem();
        boolean cooling = gun && player.getCooldowns().isOnCooldown(held);
        if (cooling && !wasCooling && cooledItem == held) shot(player, s);
        wasCooling = cooling;
        cooledItem = held;
    }

    /** A shot went off: the gun kicks back (drawn from shotAt), and your aim kicks up a little. */
    static void shot(LocalPlayer player, SpiritWeaponStyle s) {
        shotAt = player.tickCount;
        SpiritWeaponThirdPerson.shot(player);                                 // (your arms kick in third person too)
        if (!DateALiveConfig.weaponsCameraRecoil()) return;
        float kick = s.cameraKick() * (1 - 0.3F * aim);
        player.setXRot(Mth.clamp(player.getXRot() - kick, -90, 90));
        player.setYRot(player.getYRot() + kick * 0.25F * (player.getRandom().nextBoolean() ? 1 : -1));
    }

    @SubscribeEvent
    public static void onFov(ComputeFovModifierEvent event) {
        Minecraft mc = Minecraft.getInstance();
        SpiritWeaponStyle s = mc.player == null ? null : SpiritWeapons.style(mc.player.getMainHandItem());
        if (s == null || s.melee) return;
        float a = Mth.lerp(mc.getTimer().getGameTimeDeltaPartialTick(false), aimO, aim);
        event.setNewFovModifier(event.getNewFovModifier() * Mth.lerp(SandalphonPose.heavyF(a), 1, s.aimZoom()));
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ItemStack stack = event.getItemStack();
        SpiritWeaponStyle s = SpiritWeapons.style(stack);
        if (player == null || s == null || s == SpiritWeaponStyle.GREATSWORD) return;   // (Sandalphon has its own hold)
        event.setCanceled(true);
        float pt = event.getPartialTick(), now = player.tickCount + pt;
        boolean holding = player.getMainHandItem() == stack || player.getMainHandItem().getItem() == stack.getItem();
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        SpiritWeaponStyle.Move m = move(s, now, pt, holding);
        float equip = equip(holding, stack.getItem(), now, event.getEquipProgress());
        float side = right ? 1 : -1;

        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        float swing = s.melee ? 0 : event.getSwingProgress();                // the guns keep vanilla's quick melee swing
        if (swing > 0) {
            float f5 = -0.4F * Mth.sin(Mth.sqrt(swing) * (float) Math.PI), f6 = 0.2F * Mth.sin(Mth.sqrt(swing) * (float) Math.PI * 2), f10 = -0.2F * Mth.sin(swing * (float) Math.PI);
            ps.translate(side * f5, f6, f10);
        }
        ps.translate(side * 0.56F, -0.52F + equip * -0.6F, -0.72F);         // where the game holds an item
        ps.translate(side * (float) m.dx(), (float) m.dy(), (float) m.dz());
        ps.mulPose(Axis.XP.rotationDegrees((float) m.rx()));
        ps.mulPose(Axis.YP.rotationDegrees(side * (float) m.ry()));
        ps.mulPose(Axis.ZP.rotationDegrees(side * (float) m.rz()));
        if (swing > 0) {
            float f = Mth.sin(swing * swing * (float) Math.PI), f1 = Mth.sin(Mth.sqrt(swing) * (float) Math.PI);
            ps.mulPose(Axis.YP.rotationDegrees(side * (45.0F + f * -20.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * f1 * -20.0F));
            ps.mulPose(Axis.XP.rotationDegrees(f1 * -80.0F));
            ps.mulPose(Axis.YP.rotationDegrees(side * -45.0F));
        }
        mc.getItemRenderer().renderStatic(player, stack, right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                !right, ps, event.getMultiBufferSource(), player.level(), event.getPackedLight(), OverlayTexture.NO_OVERLAY, player.getId());
        ps.popPose();
    }

    /** Everything that moves the weapon this frame: breathing, sprinting, its attack (melee) or aim, kick and sway (guns). */
    static SpiritWeaponStyle.Move move(SpiritWeaponStyle s, float now, float pt, boolean holding) {
        float run = Mth.lerp(pt, sprintO, sprint), a = SandalphonPose.heavyF(Mth.lerp(pt, aimO, aim));
        SpiritWeaponStyle.Move m = SpiritWeaponStyle.breathe(now).times(1 - a).plus(s.sprint().times(SandalphonPose.heavyF(run) * (1 - a)));
        if (s.melee) {
            float swing = holding ? SpiritWeaponAttacks.progress(now, s) : 0;
            return m.plus(s.firstPerson(swing, SpiritWeaponAttacks.combo(), SpiritWeaponAttacks.chainedFrom(now, s)));
        }
        m = m.plus(s.aim().times(a)).plus(s.recoil(now - shotAt, a));
        return m.plus(new SpiritWeaponStyle.Move(Mth.lerp(pt, swayXO, swayX), Mth.lerp(pt, swayYO, swayY), 0, 0, 0, 0));
    }

    /**
     * How lowered the weapon is (0 = in your hand, 1 = down): it rises when it appears (switched to it, back in first person,
     * respawned) and doesn't dip after attacks; switching away from it, vanilla's lowering.
     */
    static float equip(boolean holding, Item item, float now, float vanillaEquip) {
        if (now - lastDrawn > SandalphonFirstPerson.GAP_TICKS || now < lastDrawn || item != lastItem) raiseStart = now;
        lastDrawn = now;
        lastItem = item;
        return holding ? 1 - Mth.clamp((now - raiseStart) / SandalphonFirstPerson.RAISE_TICKS, 0, 1) : vanillaEquip;
    }
}
