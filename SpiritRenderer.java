package datealive;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;

public class SpiritRenderer extends HumanoidMobRenderer<SpiritEntity, HumanoidModel<SpiritEntity>> {

    // Point this to your default Spirit texture
    private static final ResourceLocation DEFAULT_TEXTURE = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "textures/entity/spirit_default.png");

    public SpiritRenderer(EntityRendererProvider.Context context) {
        // We use the default Minecraft Player model shape
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        // FIX: HumanoidMobRenderer has no armor layer by default, so worn armor was invisible on this mob.
        this.addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager()));
    }

    @Override
    public ResourceLocation getTextureLocation(SpiritEntity entity) {
        // Later on, we can upgrade this to dynamically change the texture based on her spirit_identity!
        return DEFAULT_TEXTURE;
    }
}