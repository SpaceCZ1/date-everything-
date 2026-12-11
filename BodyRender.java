package datealive;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Players' bodies as this mod draws them (docs/43, docs/44; the shape and its physics are in BodyShape). CLIENT only.
 *
 * <ul>
 *   <li><b>The chest:</b> a smooth natural shape on both player models, drawn from the player's own skin (the jacket layer
 *       over it), shaped by her eight sliders, moving with its physics and settling with gravity. Over a chestplate it's drawn
 *       in the armor's texture, over an Astral Dress in the dress's own cloth; a rigid suit has none. Without the Female Gender
 *       Mod (it draws its own on the skin and on armor); over the dresses, with it too.</li>
 *   <li><b>Slim and wide arms:</b> a feminine body gets the slim-armed model and a masculine one the wide, whatever the skin
 *       says: the other model draws her instead (in first person too).</li>
 *   <li><b>Animations:</b> the shape is placed on the body part as the game and the Player Animation Library leave it, so it
 *       follows their bends and twists, and those movements push its physics too.</li>
 * </ul>
 */
public final class BodyRender {
    private BodyRender() {}

    /** The gender screen's choice, shown on your own model while it's open (null: none). */
    public record Preview(boolean feminine, BodyShape.Shape shape) {}

    static Preview preview;
    static final ThreadLocal<Boolean> SWAPPING = ThreadLocal.withInitial(() -> false);

    /** Each player in sight: where they were last tick, how they were moving, the motion and the body's tilt (for gravity). */
    static final class Track {
        double x, y, z, vy, forward;
        float yaw, bend, twist, pitch;
        boolean started;
        BodyShape.Motion motion = BodyShape.Motion.REST;
    }

    static final Map<UUID, Track> TRACKS = new HashMap<>();
    /** The torso's turn as last drawn (by the game, or an animation): x and y rotation. */
    static final Map<UUID, float[]> TORSO = new HashMap<>();

    static boolean local(Player p) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getUUID().equals(p.getUUID());
    }

    /** Her body now: the screen's preview for you while it's open, otherwise what the server says. */
    static boolean feminine(Player p) {
        if (preview != null && local(p)) return preview.feminine();
        return GenderService.feminine(p);
    }

    static BodyShape.Shape shape(Player p) {
        if (preview != null && local(p) && preview.shape() != null) return preview.shape();
        return BodyShape.shape(p.getData(DateALiveMod.CHEST), p.getData(DateALiveMod.SHAPE));
    }

    /** Whether her body is decided (she chose, or she's a Spirit transformed and they're girls, or the screen's showing one). */
    static boolean decided(Player p) {
        return (preview != null && local(p)) || PlayerGender.chosen(GenderService.gender(p))
                || PlayerGender.girlNow(GenderService.spiritNow(p), DateALiveConfig.genderRules());
    }

    /** The arms she should have (null: her skin's). */
    static Boolean slim(Player p) {
        return PlayerGender.slim(DateALiveConfig.bodyLook(), decided(p), feminine(p));
    }

    // =================================================================================================================
    // WHAT'S OVER HER CHEST
    // =================================================================================================================

    /** What's on her chest: what kind, how hard (armor's defense), what to draw it from, and its textures (each with a tint). */
    record Covering(BodyShape.Cover cover, int defense, BodyShape.Projection projection, List<ResourceLocation> textures, List<Integer> tints) {
        static final Covering BARE = new Covering(BodyShape.Cover.NONE, 0, BodyShape.SKIN, List.of(), List.of());
        static final Covering RIGID = new Covering(BodyShape.Cover.RIGID, 0, null, List.of(), List.of());
    }

    static Covering covering(Player p) {
        ItemStack stack = p.getItemBySlot(EquipmentSlot.CHEST);
        if (stack.isEmpty()) return Covering.BARE;
        Item item = stack.getItem();
        if (item instanceof CustomCrUnitItem) return Covering.RIGID;               // a hard suit: flat
        if (item instanceof AstralDressItem dress && AstralDresses.designed(dress.spirit())) {
            if (!AstralDressItem.shows(stack, EquipmentSlot.CHEST)) return Covering.BARE;
            int style = AstralDressItem.style(stack);
            BodyShape.Projection face = DressChests.of(dress.spirit(), style);
            if (face == null) return Covering.RIGID;
            return new Covering(BodyShape.Cover.DRESS, 0, face,
                    List.of(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, AstralDresses.texture(dress.spirit(), style))), List.of(0xFFFFFFFF));
        }
        if (item instanceof ArmorItem armor && armor.getType() == ArmorItem.Type.CHESTPLATE) {
            List<ResourceLocation> textures = new ArrayList<>();
            List<Integer> tints = new ArrayList<>();
            for (ArmorMaterial.Layer layer : armor.getMaterial().value().layers()) {
                textures.add(layer.texture(false));
                tints.add(layer.dyeable() ? 0xFF000000 | DyedItemColor.getOrDefault(stack, DyedItemColor.LEATHER_COLOR) : 0xFFFFFFFF);
            }
            return new Covering(BodyShape.Cover.ARMOR, armor.getDefense(), BodyShape.ARMOR, textures, tints);
        }
        return Covering.BARE;                                                   // an elytra, say: it doesn't cover the chest
    }

    /** What's drawn on her now (the settings, the Female Gender Mod, her body, invisibility, what she wears). */
    static BodyShape.Draw drawn(Player p, Covering c) {
        return BodyShape.draw(DateALiveConfig.bodyLook().chestShape(), DateALiveConfig.bodyOverArmor(), FgmBridge.loaded(), feminine(p), p.isInvisible(), c.cover());
    }

    // =================================================================================================================
    // THE CHEST LAYER
    // =================================================================================================================

    @EventBusSubscriber(modid = DateALiveMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Layers {
        private Layers() {}

        @SubscribeEvent
        public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
            for (PlayerSkin.Model model : event.getSkins()) {
                EntityRenderer<? extends Player> r = event.getSkin(model);
                if (r instanceof PlayerRenderer pr) pr.addLayer(new ChestLayer(pr));
            }
        }
    }

    public static final class ChestLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        public ChestLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            PlayerModel<AbstractClientPlayer> model = this.getParentModel();
            TORSO.put(p.getUUID(), new float[]{model.body.xRot, model.body.yRot});          // for the physics: animations move it
            Covering c = covering(p);
            BodyShape.Draw what = drawn(p, c);
            if (what == BodyShape.Draw.NOTHING) return;
            BodyShape.Shape s = shape(p);
            Track t = TRACKS.get(p.getUUID());
            BodyShape.Motion m = t == null || !DateALiveConfig.bodyLook().bounce() ? BodyShape.Motion.REST : t.motion;
            float freedom = BodyShape.freedom(c.cover(), c.defense());
            BodyShape.Pull g = BodyShape.pull(t == null ? 0 : t.pitch, s, freedom);
            pose.pushPose();
            model.body.translateAndRotate(pose);
            int overlay = LivingEntityRenderer.getOverlayCoords(p, 0.0F);
            switch (what) {
                case SKIN -> {
                    VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(p.getSkin().texture()));
                    draw(pose, vc, BodyShape.mesh(s, BodyShape.SKIN, m, g), light, overlay, 0xFFFFFFFF);
                    if (p.isModelPartShown(PlayerModelPart.JACKET)) draw(pose, vc, BodyShape.mesh(s, BodyShape.JACKET, m, g), light, overlay, 0xFFFFFFFF);
                }
                case ARMOR -> {
                    for (int i = 0; i < c.textures().size(); i++) {
                        draw(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(c.textures().get(i))), BodyShape.mesh(s, BodyShape.ARMOR, m, g), light, overlay, c.tints().get(i));
                    }
                }
                case DRESS -> draw(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(c.textures().get(0))), BodyShape.mesh(s, c.projection(), m, g), light, overlay, 0xFFFFFFFF);
                default -> { }
            }
            pose.popPose();
        }
    }

    /** Each corner in model units (pixels / 16), its texture place, its own normal (so the shading is smooth). */
    static void draw(PoseStack pose, VertexConsumer vc, List<BodyShape.Face> faces, int light, int overlay, int argb) {
        PoseStack.Pose last = pose.last();
        for (BodyShape.Face f : faces) {
            for (BodyShape.Vert c : f.corners()) {
                vc.addVertex(last, c.x() / 16f, c.y() / 16f, c.z() / 16f).setColor(argb).setUv(c.u(), c.v())
                        .setOverlay(overlay).setLight(light).setNormal(last, c.nx(), c.ny(), c.nz());
            }
        }
    }

    // =================================================================================================================
    // SLIM AND WIDE ARMS, AND THE PHYSICS
    // =================================================================================================================

    @EventBusSubscriber(modid = DateALiveMod.MODID, value = Dist.CLIENT)
    public static final class Events {
        private Events() {}

        /** The model with the arms her body should have, if her skin's has the others. */
        static PlayerRenderer other(AbstractClientPlayer p) {
            Boolean slim = slim(p);
            if (slim == null) return null;
            boolean skinSlim = p.getSkin().model() == PlayerSkin.Model.SLIM;
            if (slim == skinSlim) return null;
            EntityRenderer<? extends Player> r = Minecraft.getInstance().getEntityRenderDispatcher().getSkinMap().get(slim ? PlayerSkin.Model.SLIM : PlayerSkin.Model.WIDE);
            return r instanceof PlayerRenderer pr ? pr : null;
        }

        @SubscribeEvent
        public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
            if (SWAPPING.get() || !(event.getEntity() instanceof AbstractClientPlayer p)) return;
            PlayerRenderer other = other(p);
            if (other == null || other == event.getRenderer()) return;
            event.setCanceled(true);
            SWAPPING.set(true);
            try {
                other.render(p, p.getYRot(), event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
            } finally {
                SWAPPING.set(false);
            }
        }

        /** Your own arm in first person. */
        @SubscribeEvent
        public static void onRenderArm(RenderArmEvent event) {
            AbstractClientPlayer p = event.getPlayer();
            PlayerRenderer other = other(p);
            if (other == null) return;
            event.setCanceled(true);
            if (event.getArm() == HumanoidArm.RIGHT) other.renderRightHand(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), p);
            else other.renderLeftHand(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), p);
        }

        /** The physics and gravity: every player in sight, each tick. */
        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) {
                TRACKS.clear();
                TORSO.clear();
                return;
            }
            Set<UUID> seen = new HashSet<>();
            for (Player p : mc.level.players()) {
                seen.add(p.getUUID());
                tick(p, TRACKS.computeIfAbsent(p.getUUID(), id -> new Track()));
            }
            TRACKS.keySet().retainAll(seen);
            TORSO.keySet().retainAll(seen);
        }
    }

    /** How far the body is tipped forward, by its pose (radians): crouching, swimming or flying, lying in a bed. */
    static float pitchOf(Player p) {
        Pose pose = p.getPose();
        if (pose == Pose.SLEEPING) return (float) (-Math.PI / 2);
        if (pose == Pose.SWIMMING) return (float) (Math.PI / 2 * p.getSwimAmount(1.0F));
        if (pose == Pose.FALL_FLYING) return (float) (Math.PI / 2);
        if (pose == Pose.CROUCHING) return 0.5F;
        return 0;
    }

    /** One tick of one player: what the body did since the last, then the springs, then gravity's tilt (eased in). */
    static void tick(Player p, Track t) {
        double vx = 0, vy = 0, vz = 0;
        if (t.started) {                                                        // the first look: nothing moved yet
            vx = p.getX() - t.x;
            vy = p.getY() - t.y;
            vz = p.getZ() - t.z;
        }
        double yawRad = Math.toRadians(p.yBodyRot);
        double forward = -Math.sin(yawRad) * vx + Math.cos(yawRad) * vz;
        float[] torso = TORSO.getOrDefault(p.getUUID(), new float[2]);
        if (t.started) {
            BodyShape.Input in = new BodyShape.Input(vy - t.vy, Math.sqrt(vx * vx + vz * vz), p.walkDist, Mth.wrapDegrees(p.yBodyRot - t.yaw),
                    forward - t.forward, p.hurtTime > 0 && p.hurtTime == p.hurtDuration, torso[0] - t.bend, torso[1] - t.twist);
            Covering c = covering(p);
            float freedom = BodyShape.freedom(c.cover(), c.defense());
            t.motion = BodyShape.step(t.motion, in, shape(p), freedom);
        }
        t.x = p.getX();
        t.y = p.getY();
        t.z = p.getZ();
        t.vy = vy;
        t.forward = forward;
        t.yaw = p.yBodyRot;
        t.bend = torso[0];
        t.twist = torso[1];
        t.pitch += (pitchOf(p) - t.pitch) * 0.25F;
        t.started = true;
    }
}
