package datealive;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * Draws the Reiryoku turrets ({@code geo/block/reiryoku_beam_turret.geo.json}, {@code reiryoku_pulse_turret.geo.json}): the head
 * turns to its target (the block entity sends which one) and the barrel tilts up or down to it; with nobody to aim at, the head
 * sweeps slowly. Its crystal glows. CLIENT ONLY.
 */
public class ReiryokuTurretRenderer extends GeoBlockRenderer<ReiryokuTurretBlockEntity> {
    public ReiryokuTurretRenderer(BlockEntityRendererProvider.Context context) {
        super(new Model());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, path);
    }

    /** The head's turn and the barrel's tilt toward a point (from the block's middle), in radians: {yaw, pitch}. */
    public static float[] aim(double dx, double dy, double dz) {
        double flat = Math.sqrt(dx * dx + dz * dz);
        return new float[]{(float) Math.atan2(-dx, -dz), (float) Math.atan2(dy, Math.max(1.0E-4, flat))};
    }

    @SuppressWarnings("deprecation")   // GeckoLib still asks for these, the older way
    static final class Model extends GeoModel<ReiryokuTurretBlockEntity> {
        @Override
        public ResourceLocation getModelResource(ReiryokuTurretBlockEntity be) {
            return rl(be.pulse() ? "geo/block/reiryoku_pulse_turret.geo.json" : "geo/block/reiryoku_beam_turret.geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(ReiryokuTurretBlockEntity be) {
            return rl(be.pulse() ? "textures/block/turret/reiryoku_pulse_turret.png" : "textures/block/turret/reiryoku_beam_turret.png");
        }

        @Override
        public ResourceLocation getAnimationResource(ReiryokuTurretBlockEntity be) {
            return rl(be.pulse() ? "animations/block/reiryoku_pulse_turret.animation.json" : "animations/block/reiryoku_beam_turret.animation.json");
        }

        @Override
        public void setCustomAnimations(ReiryokuTurretBlockEntity be, long instanceId, AnimationState<ReiryokuTurretBlockEntity> state) {
            super.setCustomAnimations(be, instanceId, state);
            GeoBone yaw = getAnimationProcessor().getBone("yaw");
            GeoBone pitch = getAnimationProcessor().getBone("pitch");
            if (yaw == null || be.getLevel() == null) return;
            Entity t = be.targetId() >= 0 ? be.getLevel().getEntity(be.targetId()) : null;
            if (t != null) {
                double x = t.getX() - (be.getBlockPos().getX() + 0.5), z = t.getZ() - (be.getBlockPos().getZ() + 0.5);
                double y = t.getY() + t.getBbHeight() * 0.5 - (be.getBlockPos().getY() + 0.85);
                float[] a = aim(x, y, z);
                yaw.setRotY(a[0]);
                if (pitch != null) pitch.setRotX(a[1]);
            } else {
                yaw.setRotY((float) ((be.getLevel().getGameTime() + state.getPartialTick()) * 0.02 % (Math.PI * 2)));
                if (pitch != null) pitch.setRotX(0F);
            }
        }
    }
}
