package datealive;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Quaternionf;

import java.util.List;

/**
 * Sandalphon in first person, held like a gun in Timeless and Classics Zero: your own two arms on the grip, and the sword
 * breathes, rises when you switch to it, swings when you attack, is raised while you charge and carried low while you sprint
 * (the movement is in {@link SandalphonPose}). You see its edge, not its flat, except while charging. Its swings (timed by
 * {@link SpiritWeaponAttacks}) leave a cyan trail behind the blade. The off hand is hidden: it's on the sword. CLIENT ONLY.
 * Config: [sandalphon] twoHandedFirstPerson = false brings back the normal one-handed view.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID, value = Dist.CLIENT)
public final class SandalphonFirstPerson {
    private SandalphonFirstPerson() {}

    /** The glowing trail's picture: bright at the edge nearest the tip, fading inward and along its length. */
    static final ResourceLocation TRAIL_TEXTURE = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "textures/effect/slash_trail.png");
    /** The trail's colour (Sandalphon's cyan). */
    static final int TRAIL_R = 90, TRAIL_G = 235, TRAIL_B = 255;

    /** The sprint pose, eased in and out (this tick and last tick, for smooth frames). */
    private static float sprint, sprintO;
    /** The main hand was drawn as Sandalphon this frame (the off hand comes right after it). */
    private static boolean swordThisFrame;
    /** When Sandalphon was last drawn, and when it started rising into your hands (ticks, with partial ticks). */
    private static float lastDrawn = -1000, raiseStart = -1000;
    /** How long it takes to rise into your hands. */
    static final float RAISE_TICKS = 6;
    /** Not drawn for this long (third person, another item): it rises again when it comes back. Long enough for a slow PC. */
    static final float GAP_TICKS = 10;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        sprintO = sprint;
        float target = player != null && player.isSprinting() && !player.isUsingItem() ? 1.0F : 0.0F;
        sprint += (target - sprint) * 0.3F;
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        if (event.getHand() == InteractionHand.MAIN_HAND) {
            swordThisFrame = event.getItemStack().is(DateALiveMod.SANDALPHON_SWORD.get()) && DateALiveConfig.sandalphonFirstPerson();
            if (!swordThisFrame) return;
            event.setCanceled(true);
            draw(mc, player, event);
        } else if (swordThisFrame) {
            event.setCanceled(true);                                      // the off hand is on the sword
        }
    }

    private static void draw(Minecraft mc, LocalPlayer player, RenderHandEvent event) {
        ItemStack sword = event.getItemStack();
        float pt = event.getPartialTick();
        boolean leftHanded = player.getMainArm() == HumanoidArm.LEFT;
        PlayerSkin skin = player.getSkin();
        boolean holding = player.getMainHandItem().is(DateALiveMod.SANDALPHON_SWORD.get());
        float now = player.tickCount + pt;
        float swing = SpiritWeaponAttacks.progress(now, SpiritWeaponStyle.GREATSWORD), chained = SpiritWeaponAttacks.chainedFrom(now, SpiritWeaponStyle.GREATSWORD);
        float equip = equip(holding, now, event.getEquipProgress()), charge = SandalphonSwordItem.getSmoothCharge(sword, player, pt);
        float run = Mth.lerp(pt, sprintO, sprint);
        boolean slim = skin.model() == PlayerSkin.Model.SLIM;
        int combo = SpiritWeaponAttacks.combo();
        SandalphonPose.Frame f = SandalphonPose.frame(equip, swing, combo, chained, charge, now, run, leftHanded, slim);

        PoseStack ps = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        int light = event.getPackedLight();

        ps.pushPose();
        apply(ps, f.sword());
        // NONE: no item transform of its own, the pose decides everything; the player is passed so the charge glow shows
        mc.getItemRenderer().renderStatic(player, sword, ItemDisplayContext.NONE, false, ps, buffers, player.level(), light,
                OverlayTexture.NO_OVERLAY, player.getId());
        ps.popPose();

        drawTrail(ps, buffers, SandalphonPose.trail(equip, swing, combo, chained, charge, now, run, leftHanded, slim));

        if (player.isInvisible()) return;
        PlayerRenderer renderer = (PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer(player);
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        ResourceLocation texture = skin.texture();
        // the main arm holds the upper grip, the other arm the lower one
        drawArm(ps, buffers, light, texture, leftHanded ? model.leftArm : model.rightArm, leftHanded ? model.leftSleeve : model.rightSleeve,
                player.isModelPartShown(leftHanded ? PlayerModelPart.LEFT_SLEEVE : PlayerModelPart.RIGHT_SLEEVE), f.mainArm());
        drawArm(ps, buffers, light, texture, leftHanded ? model.rightArm : model.leftArm, leftHanded ? model.rightSleeve : model.leftSleeve,
                player.isModelPartShown(leftHanded ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE), f.offArm());
    }

    /**
     * The cyan trail behind the blade (view space): a glowing ribbon from near the tip inward, through where the blade was a
     * moment ago, fading with age. It shines on its own (full brightness) and is see-through.
     */
    static void drawTrail(PoseStack ps, MultiBufferSource buffers, List<double[][]> trail) {
        if (trail.size() < 2) return;
        VertexConsumer buf = buffers.getBuffer(RenderType.entityTranslucentEmissive(TRAIL_TEXTURE));
        PoseStack.Pose pose = ps.last();
        for (int j = 0; j + 1 < trail.size(); j++) {
            double[][] a = trail.get(j), b = trail.get(j + 1);
            float ua = (float) j / (trail.size() - 1), ub = (float) (j + 1) / (trail.size() - 1);
            int alphaA = (int) (255 * a[2][0]), alphaB = (int) (255 * b[2][0]);
            if (alphaA <= 0 && alphaB <= 0) continue;
            vertex(buf, pose, a[0], ua, 0, alphaA);
            vertex(buf, pose, a[1], ua, 1, alphaA);
            vertex(buf, pose, b[1], ub, 1, alphaB);
            vertex(buf, pose, b[0], ub, 0, alphaB);
        }
    }

    private static void vertex(VertexConsumer buf, PoseStack.Pose pose, double[] p, float u, float v, int alpha) {
        buf.addVertex(pose, (float) p[0], (float) p[1], (float) p[2]).setColor(TRAIL_R, TRAIL_G, TRAIL_B, Math.max(0, Math.min(255, alpha)))
                .setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, 1);
    }

    /**
     * How lowered the sword is (0 = in your hands, 1 = down). Holding it: it rises when it appears (switched to it, back in first
     * person, respawned), and it doesn't dip while an attack recharges like vanilla items do (the swing is the attack
     * animation). Switching away from it: vanilla's lowering.
     */
    static float equip(boolean holding, float now, float vanillaEquip) {
        if (now - lastDrawn > GAP_TICKS || now < lastDrawn) raiseStart = now;  // it just appeared
        lastDrawn = now;
        return holding ? 1 - Mth.clamp((now - raiseStart) / RAISE_TICKS, 0, 1) : vanillaEquip;
    }

    /** One arm (and its sleeve layer) with its own pose zeroed, so the placement alone decides where it is; restored after. */
    static void drawArm(PoseStack ps, MultiBufferSource buffers, int light, ResourceLocation texture, ModelPart arm, ModelPart sleeve,
                        boolean sleeveShown, SandalphonPose.Place place) {
        PartPose armPose = arm.storePose(), sleevePose = sleeve.storePose();
        boolean armVisible = arm.visible, sleeveVisible = sleeve.visible;
        ps.pushPose();
        try {
            arm.loadPose(PartPose.ZERO);
            sleeve.loadPose(PartPose.ZERO);
            arm.visible = true;
            sleeve.visible = sleeveShown;
            apply(ps, place);
            arm.render(ps, buffers.getBuffer(RenderType.entitySolid(texture)), light, OverlayTexture.NO_OVERLAY);
            sleeve.render(ps, buffers.getBuffer(RenderType.entityTranslucent(texture)), light, OverlayTexture.NO_OVERLAY);
        } finally {
            ps.popPose();
            arm.loadPose(armPose);
            sleeve.loadPose(sleevePose);
            arm.visible = armVisible;
            sleeve.visible = sleeveVisible;
        }
    }

    /** translate, rotate, scale: the placement's view = T * R * S * local. */
    static void apply(PoseStack ps, SandalphonPose.Place p) {
        ps.translate((float) p.tx(), (float) p.ty(), (float) p.tz());
        ps.mulPose(new Quaternionf((float) p.qx(), (float) p.qy(), (float) p.qz(), (float) p.qw()));
        ps.scale((float) p.sx(), (float) p.sy(), (float) p.sz());
    }
}
