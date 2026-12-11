package datealive;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws Isaac Westcott (docs/37): his own look (textures/entity/isaac_westcott.png: ash-blond hair, a black suit, a dark tie),
 * a little taller than a man, Beelzebub in his hand. CLIENT ONLY.
 */
public class WestcottRenderer extends HumanoidMobRenderer<WestcottEntity, HumanoidModel<WestcottEntity>> {
    static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "textures/entity/isaac_westcott.png");
    /** How much bigger than a man he's drawn. */
    static final float SCALE = 1.08F;

    public WestcottRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.55F);
    }

    @Override
    protected void scale(WestcottEntity entity, PoseStack pose, float partialTick) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(WestcottEntity entity) {
        return TEXTURE;
    }
}
