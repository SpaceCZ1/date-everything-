package datealive;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

import java.util.EnumMap;
import java.util.Map;

/**
 * The angels' GeckoLib models ({@link Angels.Kind}: {@code geo/entity/<id>.geo.json}, its texture and animations). A cannon's
 * aim bone is turned toward what it shoots: the point a skill or its dart sent it at, else the target it tracks, else (gathered)
 * where you look, else the way it's flying. CLIENT ONLY.
 * (GeckoLib 4.9 still asks for the files through these one-argument methods; they're only marked old.)
 */
@SuppressWarnings("deprecation")
public class AngelModel extends GeoModel<AngelEntity> {
    private static final Map<Angels.Kind, ResourceLocation[]> FILES = new EnumMap<>(Angels.Kind.class);

    static ResourceLocation[] files(Angels.Kind k) {
        return FILES.computeIfAbsent(k, x -> new ResourceLocation[]{
                ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "geo/entity/" + x.id + ".geo.json"),
                ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "textures/entity/" + x.id + ".png"),
                ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "animations/entity/" + x.id + ".animation.json")});
    }

    @Override
    public ResourceLocation getModelResource(AngelEntity a) {
        return files(a.kind())[0];
    }

    @Override
    public ResourceLocation getTextureResource(AngelEntity a) {
        return files(a.kind())[1];
    }

    @Override
    public ResourceLocation getAnimationResource(AngelEntity a) {
        return files(a.kind())[2];
    }

    @Override
    public void setCustomAnimations(AngelEntity a, long instanceId, AnimationState<AngelEntity> state) {
        super.setCustomAnimations(a, instanceId, state);
        if (!a.kind().cannon()) return;
        float pt = state.getPartialTick();
        double[] at = AngelRenderer.placement(a, pt);
        Vec3 from = new Vec3(at[0], at[1], at[2]);
        Vec3 to = aimedAt(a, pt);
        Vec3 d = to != null ? to.subtract(from) : a.gathered(a.level().getGameTime() + pt) > 0.5 ? lookOf(a.owner(), pt) : flying(a, pt);
        if (d == null) return;
        float[] r = Angels.aim(d.x, d.y, d.z, at[3]);
        getBone("aim").ifPresent(b -> {
            b.setRotX(r[0]);
            b.setRotY(r[1]);
        });
    }

    /** What the cannon aims at: the point a skill or its dart sent it at, else the target it tracks (null: neither). */
    static Vec3 aimedAt(AngelEntity a, float pt) {
        Vec3 p = a.aimPoint();
        if (p != null) return p;
        if (a.targetId() >= 0 && a.level().getEntity(a.targetId()) instanceof LivingEntity t) {
            return t.getPosition(pt).add(0, t.getBbHeight() * 0.6, 0);
        }
        return null;
    }

    /** Which way it's flying (its nose leads while it has nothing to aim at). */
    static Vec3 flying(AngelEntity a, float pt) {
        Player p = a.owner();
        if (p == null) return null;
        double now = a.level().getGameTime() + pt;
        double[] h = a.heading(p.getX(), p.getY(), p.getZ(), now, Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot));
        return new Vec3(h[0], h[1], h[2]);
    }

    static Vec3 lookOf(Player p, float pt) {
        return p == null ? null : p.getViewVector(pt);
    }
}
