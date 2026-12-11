package datealive;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a Nibelcol: a slim figure in black (textures/entity/nibelcol.png), a little smaller than a player. CLIENT ONLY. */
public class NibelcolRenderer extends HumanoidMobRenderer<NibelcolEntity, HumanoidModel<NibelcolEntity>> {
    static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "textures/entity/nibelcol.png");
    public static final float SCALE = 0.85F;

    public NibelcolRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)), 0.35F);
    }

    @Override
    public ResourceLocation getTextureLocation(NibelcolEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(NibelcolEntity entity, PoseStack pose, float partialTick) {
        pose.scale(SCALE, SCALE, SCALE);
    }
}
