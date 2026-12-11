package datealive;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * Draws Halvanhelev with GeckoLib ({@link HalvanhelevModel}): Sandalphon's throne rising behind you and bursting, its pieces
 * tumbling up into the giant glowing Sandalphon, which comes down ahead of you. All of it glows (drawn at full brightness).
 * CLIENT ONLY.
 */
public class HalvanhelevRenderer extends GeoEntityRenderer<HalvanhelevEntity> {
    public HalvanhelevRenderer(EntityRendererProvider.Context context) {
        super(context, new HalvanhelevModel());
        addRenderLayer(new SwordLayer(this));
    }

    /** It glows. */
    @Override
    public void render(HalvanhelevEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, LightTexture.FULL_BRIGHT);
    }

    /**
     * FIX: GeckoLib turns an entity that isn't alive as if it faced south, so the throne and the sword always faced the same way
     * whichever way you cast it (the blow and the trench went where you faced). Now it's drawn facing the way you did.
     */
    @Override
    protected void applyRotations(HalvanhelevEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        super.applyRotations(entity, poseStack, ageInTicks, entity.getYRot(), partialTick, nativeScale);
    }

    /** Huge, so drawn whenever it's near enough, wherever you look. */
    @Override
    public boolean shouldRender(HalvanhelevEntity entity, Frustum frustum, double camX, double camY, double camZ) {
        return entity.distanceToSqr(camX, camY, camZ) < 160 * 160;
    }

    /** The giant sword: Sandalphon's own model at the sword bone's grip, as big as the timeline says, turned with the bone. */
    static class SwordLayer extends GeoRenderLayer<HalvanhelevEntity> {
        private ItemStack sword;

        SwordLayer(GeoRenderer<HalvanhelevEntity> renderer) {
            super(renderer);
        }

        @Override
        public void renderForBone(PoseStack poseStack, HalvanhelevEntity entity, GeoBone bone, RenderType renderType, MultiBufferSource bufferSource,
                                  VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (!HalvanhelevModel.SWORD_BONE.equals(bone.getName())) return;
            float size = (float) (Halvanhelev.swordSize(entity.tickCount + partialTick) * Halvanhelev.SCALE);
            if (size <= 0) return;
            if (sword == null) sword = new ItemStack(DateALiveMod.SANDALPHON_SWORD.get());
            poseStack.pushPose();
            // (the bone's turn is already applied, about its grip)
            poseStack.translate(bone.getPivotX() / 16, bone.getPivotY() / 16, bone.getPivotZ() / 16);
            poseStack.mulPose(Axis.YP.rotationDegrees(180));                                    // the blade's face toward you
            poseStack.scale(size, size, size);
            poseStack.translate(0.0F, (float) -((SandalphonPose.MAIN_GRIP_Y - 8) / 16), 0.0F);  // its grip on the pivot
            Minecraft.getInstance().getItemRenderer().renderStatic(sword, ItemDisplayContext.NONE, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    poseStack, bufferSource, entity.level(), entity.getId());
            poseStack.popPose();
        }
    }
}
