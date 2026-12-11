package datealive;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Draws the angels ({@link AngelModel}) glued to their spirit: each frame it's put exactly where {@link Angels#place} has it
 * around her as she's drawn (so it never lags behind her; a flying cannon where {@link Angels#cannonAt} has it), turned the
 * way she faces, at its size, popping in when it appears.
 * The keyhole glows. In first person you don't see your own book, nor your broom while it guards you, unless they're doing
 * something (they'd be in your face). CLIENT ONLY.
 */
public class AngelRenderer extends GeoEntityRenderer<AngelEntity> {
    /** The way the one being drawn faces (GeckoLib turns non-living entities by this, see {@link #applyRotations}). */
    private float yaw;

    public AngelRenderer(EntityRendererProvider.Context context) {
        super(context, new AngelModel());
    }

    /** Where an angel is drawn this frame, and the way it faces: {x, y, z, yaw}. With its spirit, or where it is (the keyhole). */
    static double[] placement(AngelEntity a, float pt) {
        Player p = a.owner();
        Angels.Kind k = a.kind();
        if (p == null || k.anchor == Angels.Anchor.FIXED) {
            return new double[]{Mth.lerp(pt, a.xo, a.getX()), Mth.lerp(pt, a.yo, a.getY()), Mth.lerp(pt, a.zo, a.getZ()), a.getYRot()};
        }
        float yaw = k.anchor == Angels.Anchor.HEAD ? Mth.rotLerp(pt, p.yHeadRotO, p.yHeadRot) : Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot);
        double px = Mth.lerp(pt, p.xo, p.getX()), py = Mth.lerp(pt, p.yo, p.getY()), pz = Mth.lerp(pt, p.zo, p.getZ());
        double[] o = k.cannon() ? a.cannonOffset(px, py, pz, a.level().getGameTime() + pt, yaw) : Angels.place(k, a.slot(), a.count(), a.tickCount + pt, yaw);
        return new double[]{px + o[0], py + o[1], pz + o[2], yaw};
    }

    @Override
    public void render(AngelEntity a, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        if (hiddenFromOwner(a, partialTick)) return;
        double[] at = placement(a, partialTick);
        poseStack.pushPose();
        poseStack.translate((float) (at[0] - Mth.lerp(partialTick, a.xo, a.getX())), (float) (at[1] - Mth.lerp(partialTick, a.yo, a.getY())),
                (float) (at[2] - Mth.lerp(partialTick, a.zo, a.getZ())));
        Angels.Kind k = a.kind();
        float s = k.scale * (k == Angels.Kind.KEYHOLE ? 1 : Angels.popIn(a.tickCount + partialTick));
        poseStack.scale(s, s, s);
        this.yaw = (float) at[3];
        super.render(a, entityYaw, partialTick, poseStack, bufferSource, k == Angels.Kind.KEYHOLE ? LightTexture.FULL_BRIGHT : packedLight);
        poseStack.popPose();
    }

    /** GeckoLib turns a non-living entity as if it faced south; ours face their spirit's way (or the keyhole its own). */
    @Override
    protected void applyRotations(AngelEntity a, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        super.applyRotations(a, poseStack, ageInTicks, this.yaw, partialTick, nativeScale);
    }

    /** Your own book, and your broom while it guards, aren't drawn in first person unless they're doing something. */
    static boolean hiddenFromOwner(AngelEntity a, float pt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || a.ownerId() != mc.player.getId() || !mc.options.getCameraType().isFirstPerson()) return false;
        Angels.Kind k = a.kind();
        if (k != Angels.Kind.BOOK && !(k == Angels.Kind.BROOM && a.held())) return false;
        return k.action(a.animationNow(pt)) < 0;
    }

    /** Some are big (the organ's pipes): drawn whenever near enough. */
    @Override
    public boolean shouldRender(AngelEntity a, Frustum frustum, double camX, double camY, double camZ) {
        return a.distanceToSqr(camX, camY, camZ) < 96 * 96;
    }
}
