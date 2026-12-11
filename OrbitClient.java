package datealive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * Orbit on the player's game (docs/31): the shuttles' looks (GeckoLib: geo/entity/ratatoskr_pod.geo.json and
 * dem_drop_cruiser.geo.json, their engines glowing), the pilot's up and down keys (jump and sprint), and the sky up there: the
 * night sky with its stars, no clouds, no dark ground below the horizon. CLIENT ONLY.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class OrbitClient {
    private OrbitClient() {}

    public static final ResourceLocation EFFECTS = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "orbit");

    /** The pilot's keys: 1 up (jump), 2 down (sprint). */
    static int keys() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options == null || mc.screen != null) return 0;
        return (mc.options.keyJump.isDown() ? 1 : 0) | (mc.options.keySprint.isDown() ? 2 : 0);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        ShuttleEntity.KEYS = OrbitClient::keys;
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(DateALiveMod.RATATOSKR_POD.get(), c -> new ShuttleRenderer(c, "ratatoskr_pod"));
        event.registerEntityRenderer(DateALiveMod.DROP_CRUISER.get(), c -> new ShuttleRenderer(c, "dem_drop_cruiser"));
    }

    @SubscribeEvent
    public static void onEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(EFFECTS, new Sky());
    }

    /** Orbit's sky: stars, no clouds, black fog. */
    static final class Sky extends DimensionSpecialEffects {
        Sky() {
            super(Float.NaN, false, SkyType.NORMAL, false, false);
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 fog, float brightness) {
            return fog.scale(0.15);
        }

        @Override
        public boolean isFoggyAt(int x, int y) {
            return false;
        }
    }

    /** A shuttle's look. */
    static final class ShuttleRenderer extends GeoEntityRenderer<ShuttleEntity> {
        ShuttleRenderer(EntityRendererProvider.Context context, String model) {
            super(context, new DefaultedEntityGeoModel<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, model)));
            this.shadowRadius = model.equals("dem_drop_cruiser") ? 1.8F : 1.1F;
            addRenderLayer(new AutoGlowingGeoLayer<>(this));
        }

        @Override
        protected float getDeathMaxRotation(ShuttleEntity s) {
            return 0;
        }
    }
}
