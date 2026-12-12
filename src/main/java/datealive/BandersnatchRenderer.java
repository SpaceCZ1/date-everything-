package datealive;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * Draws a Bandersnatch ({@code geo/entity/bandersnatch.geo.json}, its texture and animations). Its eye and vents glow
 * ({@code bandersnatch_glowmask.png}); the hex shell of its Territory shows only while the Territory is up. CLIENT ONLY.
 */
public class BandersnatchRenderer extends GeoEntityRenderer<BandersnatchEntity> {
    public BandersnatchRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.6F;
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    /** The model, with the Territory's shell hidden while it's down. */
    static final class Model extends DefaultedEntityGeoModel<BandersnatchEntity> {
        Model() {
            super(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "bandersnatch"), true);
        }

        @Override
        public void setCustomAnimations(BandersnatchEntity b, long instanceId, AnimationState<BandersnatchEntity> state) {
            super.setCustomAnimations(b, instanceId, state);
            GeoBone shell = getAnimationProcessor().getBone("shield");
            if (shell != null) shell.setHidden(b.shield() <= 0);
        }
    }
}
