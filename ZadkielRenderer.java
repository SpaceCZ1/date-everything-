package datealive;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Draws Zadkiel, the giant frost rabbit ({@code geo/entity/zadkiel.geo.json}, its texture and animations), its head turned the
 * way its rider looks. It doesn't topple over when beaten: it vanishes instead (its animation). CLIENT ONLY.
 */
public class ZadkielRenderer extends GeoEntityRenderer<ZadkielEntity> {
    public ZadkielRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "zadkiel"), true));
        this.shadowRadius = 1.1F;
    }

    @Override
    protected float getDeathMaxRotation(ZadkielEntity z) {
        return 0;
    }
}
