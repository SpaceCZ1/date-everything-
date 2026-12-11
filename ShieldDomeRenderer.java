package datealive;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

/**
 * Draws a Territory Shield's dome while it's up: a sphere of hexagons (textures/misc/territory_shield.png) drifting slowly,
 * seen from inside and out. It's faint when the shield is strong, brighter as it weakens (red below a quarter), and it flares
 * where it was just hit. CLIENT ONLY.
 */
public class ShieldDomeRenderer implements BlockEntityRenderer<ShieldGeneratorBlockEntity> {
    static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "textures/misc/territory_shield.png");
    public static final int RINGS = 16, SEGMENTS = 32;

    public ShieldDomeRenderer(BlockEntityRendererProvider.Context context) {}

    /** The dome's colour and opacity: {r, g, b, a} (0-255) for its strength (0-1) and how fresh the last hit is (0-1). */
    public static int[] colour(float strength, float hit) {
        boolean low = strength < 0.25F;
        int r = low ? 255 : 110, g = low ? 70 : 200, b = low ? 90 : 255;
        int a = (int) Math.min(200, 28 + (1 - strength) * 40 + hit * 110);
        return new int[]{r, g, b, a};
    }

    @Override
    public void render(ShieldGeneratorBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!be.up() || be.getLevel() == null) return;
        float radius = be.radius();
        double time = be.getLevel().getGameTime() + partialTick;
        float hit = (float) Math.max(0, 1 - (time - be.lastHit()) / 12.0);
        int[] c = colour(be.shownStrength(), hit);
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        PoseStack.Pose p = pose.last();
        float drift = (float) (time * 0.002 % 1.0);
        for (int ring = 0; ring < RINGS; ring++) {
            double t0 = Math.PI * ring / RINGS, t1 = Math.PI * (ring + 1) / RINGS;
            for (int seg = 0; seg < SEGMENTS; seg++) {
                double p0 = Math.PI * 2 * seg / SEGMENTS, p1 = Math.PI * 2 * (seg + 1) / SEGMENTS;
                float u0 = (float) seg / SEGMENTS * 8 + drift, u1 = (float) (seg + 1) / SEGMENTS * 8 + drift;
                float v0 = (float) ring / RINGS * 4, v1 = (float) (ring + 1) / RINGS * 4;
                float[] a = point(radius, t0, p0), b = point(radius, t0, p1), d = point(radius, t1, p1), e = point(radius, t1, p0);
                quad(vc, p, a, b, d, e, u0, u1, v0, v1, c);           // from outside
                quad(vc, p, e, d, b, a, u0, u1, v1, v0, c);           // from inside
            }
        }
        pose.popPose();
    }

    static float[] point(float r, double theta, double phi) {
        return new float[]{(float) (r * Math.sin(theta) * Math.cos(phi)), (float) (r * Math.cos(theta)), (float) (r * Math.sin(theta) * Math.sin(phi))};
    }

    static void quad(VertexConsumer vc, PoseStack.Pose p, float[] a, float[] b, float[] d, float[] e, float u0, float u1, float v0, float v1, int[] c) {
        vertex(vc, p, a, u0, v0, c);
        vertex(vc, p, b, u1, v0, c);
        vertex(vc, p, d, u1, v1, c);
        vertex(vc, p, e, u0, v1, c);
    }

    static void vertex(VertexConsumer vc, PoseStack.Pose p, float[] at, float u, float v, int[] c) {
        float len = (float) Math.sqrt(at[0] * at[0] + at[1] * at[1] + at[2] * at[2]);
        float nx = len == 0 ? 0 : at[0] / len, ny = len == 0 ? 1 : at[1] / len, nz = len == 0 ? 0 : at[2] / len;
        vc.addVertex(p, at[0], at[1], at[2]).setColor(c[0], c[1], c[2], c[3]).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(p, nx, ny, nz);
    }

    @Override
    public boolean shouldRenderOffScreen(ShieldGeneratorBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    /** All of the dome (NeoForge asks this to know when it's on screen). */
    public AABB getRenderBoundingBox(ShieldGeneratorBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(be.radius() + 1);
    }
}
