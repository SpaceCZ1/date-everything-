package datealive;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * Draws an Energy Slash as a glowing cyan crescent flying along its way ({@link SlashWave}), with a fainter, wider glow around
 * it. It shines on its own and is see-through. A charged slash is twice the size and fades out at the end of its flight.
 */
public class EnergySlashRenderer extends EntityRenderer<EnergySlashEntity> {
    static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "textures/entity/energy_slash.png");
    /** How many panels the crescent is bent into. */
    static final int PANELS = 12;

    public EnergySlashRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(EnergySlashEntity entity) {
        return TEXTURE;
    }

    /** It's much wider than the entity, so draw it whenever it's near (it lives a second or two). */
    @Override
    public boolean shouldRender(EnergySlashEntity entity, Frustum frustum, double camX, double camY, double camZ) {
        return entity.distanceToSqr(camX, camY, camZ) < 96 * 96;
    }

    @Override
    public void render(EnergySlashEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        Vec3 v = entity.getDeltaMovement();
        boolean charged = entity.isCharged();
        float alpha = alpha(entity.tickCount + partialTicks, charged);
        if (alpha <= 0) return;
        SlashWave.Frame frame = SlashWave.frame(new double[]{v.x, v.y, v.z}, entity.getRoll());
        double[][] strip = SlashWave.strip(frame, charged, PANELS);
        VertexConsumer buf = buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        crescent(buf, pose, strip, 1.0, alpha);            // the blade of light
        crescent(buf, pose, strip, 1.3, alpha * 0.35F);    // its glow
    }

    /** How bright it is at {@code age} ticks: fading in at once, and a charged one fading out over its last three ticks. */
    static float alpha(float age, boolean charged) {
        float in = Math.min(1, age / 1.5F);
        float out = charged ? Math.min(1, (SlashWave.CHARGED_LIFETIME - age) / 3) : 1;
        return Math.max(0, Math.min(in, out));
    }

    /** The strip as quads, scaled by {@code size} about the entity, {@code alpha} bright (the picture gives the colour). */
    static void crescent(VertexConsumer buf, PoseStack.Pose pose, double[][] strip, double size, float alpha) {
        int a = Math.max(0, Math.min(255, (int) (255 * alpha)));
        for (int i = 0; i + 1 < strip.length / 2; i++) {
            vertex(buf, pose, strip[2 * i], size, a);
            vertex(buf, pose, strip[2 * i + 1], size, a);
            vertex(buf, pose, strip[2 * i + 3], size, a);
            vertex(buf, pose, strip[2 * i + 2], size, a);
        }
    }

    private static void vertex(VertexConsumer buf, PoseStack.Pose pose, double[] p, double size, int alpha) {
        buf.addVertex(pose, (float) (p[0] * size), (float) (p[1] * size), (float) (p[2] * size)).setColor(255, 255, 255, alpha)
                .setUv((float) p[3], (float) p[4]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
