package datealive;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import org.joml.Matrix4f;

/**
 * The Moon's sky on the player's game (docs/36): pitch black, no fog, no clouds; the stars (Moon.Sky's); the sun; and Earth,
 * hanging still in the same place. CLIENT ONLY.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MoonClient {
    private MoonClient() {}

    public static final ResourceLocation EFFECTS = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "moon");
    static final ResourceLocation EARTH = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "textures/environment/earth.png");
    static final ResourceLocation SUN = ResourceLocation.withDefaultNamespace("textures/environment/sun.png");
    static final float[][] STARS = Moon.Sky.stars(10842L, Moon.Sky.STAR_COUNT);

    @SubscribeEvent
    public static void onEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(EFFECTS, new Sky());
    }

    /** The Moon's sky: black, no fog, no clouds; drawn by draw(). */
    static final class Sky extends DimensionSpecialEffects {
        Sky() {
            super(Float.NaN, false, SkyType.NONE, false, false);
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 fog, float brightness) {
            return Vec3.ZERO;
        }

        @Override
        public boolean isFoggyAt(int x, int y) {
            return false;
        }

        @Override
        public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelView, Camera camera, Matrix4f projection, boolean isFoggy, Runnable setupFog) {
            draw(modelView);
            return true;
        }
    }

    /** One textured square {@code size} across, 100 blocks straight up from the pose. */
    static void square(Matrix4f m, float size) {
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        b.addVertex(m, -size, 100.0F, -size).setUv(0.0F, 0.0F);
        b.addVertex(m, size, 100.0F, -size).setUv(1.0F, 0.0F);
        b.addVertex(m, size, 100.0F, size).setUv(1.0F, 1.0F);
        b.addVertex(m, -size, 100.0F, size).setUv(0.0F, 1.0F);
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    static void draw(Matrix4f modelView) {
        PoseStack ps = new PoseStack();
        ps.mulPose(modelView);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        // the stars
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder stars = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f m = ps.last().pose();
        for (float[] s : STARS) {
            for (int c = 0; c < 4; c++) stars.addVertex(m, s[c * 3], s[c * 3 + 1], s[c * 3 + 2]).setColor(s[12], s[12], s[12] * 1.05F, 1.0F);
        }
        BufferUploader.drawWithShader(stars.buildOrThrow());
        // the sun: bright, added on
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(Moon.Sky.SUN_YAW));
        ps.mulPose(Axis.XP.rotationDegrees(90.0F - Moon.Sky.SUN_HEIGHT));
        RenderSystem.setShaderTexture(0, SUN);
        square(ps.last().pose(), Moon.Sky.SUN_SIZE);
        ps.popPose();
        // Earth: lit by the sun, hanging still
        RenderSystem.defaultBlendFunc();
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(Moon.Sky.EARTH_YAW));
        ps.mulPose(Axis.XP.rotationDegrees(90.0F - Moon.Sky.EARTH_HEIGHT));
        RenderSystem.setShaderTexture(0, EARTH);
        square(ps.last().pose(), Moon.Sky.EARTH_SIZE);
        ps.popPose();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }
}
