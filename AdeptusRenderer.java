package datealive;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws an Adeptus: a ranked one in her DEM CR-Unit (the armor layer shows it), Ellen Mathers and Artemisia Bell Ashcroft in their
 * own looks (textures/entity/ellen_mathers.png, artemisia.png). Laser blade in hand, rifle in the other. CLIENT ONLY.
 */
public class AdeptusRenderer extends HumanoidMobRenderer<AdeptusWizardEntity, HumanoidModel<AdeptusWizardEntity>> {
    static final ResourceLocation RANKED = tex("adeptus_wizard"), ELLEN = tex("ellen_mathers"), ARTEMISIA = tex("artemisia");

    static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "textures/entity/" + name + ".png");
    }

    public AdeptusRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)), 0.5F);
        this.addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM_INNER_ARMOR)),
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM_OUTER_ARMOR)),
                context.getModelManager()));
    }

    /** Which look (for tests too). */
    static ResourceLocation texture(DemThreat.Named named) {
        if (named == DemThreat.Named.ELLEN) return ELLEN;
        if (named == DemThreat.Named.ARTEMISIA) return ARTEMISIA;
        return RANKED;
    }

    @Override
    public ResourceLocation getTextureLocation(AdeptusWizardEntity entity) {
        return texture(entity.named());
    }
}
