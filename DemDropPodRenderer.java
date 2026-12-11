package datealive;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Draws a DEM drop pod ({@code geo/entity/dem_drop_pod.geo.json}; its engine and lights glow). CLIENT ONLY. */
public class DemDropPodRenderer extends GeoEntityRenderer<DemDropPodEntity> {
    public DemDropPodRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "dem_drop_pod")));
        this.shadowRadius = 0.9F;
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
