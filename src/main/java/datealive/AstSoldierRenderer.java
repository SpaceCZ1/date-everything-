package datealive;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;

public class AstSoldierRenderer extends HumanoidMobRenderer<AstSoldierEntity, HumanoidModel<AstSoldierEntity>> {

    // NEW: Updated ResourceLocation syntax!
    private static final ResourceLocation AST_TEXTURE = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "textures/entity/ast_soldier.png");

    public AstSoldierRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        // FIX: HumanoidMobRenderer has no armor layer by default, so worn armor was invisible on this mob.
        this.addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager()));
    }

    @Override
    public ResourceLocation getTextureLocation(AstSoldierEntity entity) {
        return AST_TEXTURE;
    }
}