package datealive;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;

/**
 * Draws a custom CR-Unit piece (docs/33) on whoever wears it, as GeckoLib draws armour: one model holds every piece and every
 * choice of the look, and each bone is drawn only if the piece's look shows it (CustomSuit.Look.shows), in the colour its name
 * asks for (CustomSuit.tint: main, trim, glow drawn at full light, or its own). CLIENT only.
 */
public class CustomCrUnitRenderer extends GeoArmorRenderer<CustomCrUnitItem> {
    public static final String MODEL = "geo/armor/custom_cr_unit.geo.json", TEXTURE = "textures/models/armor/custom_cr_unit.png";

    public CustomCrUnitRenderer() {
        super(new Model());
    }

    /** What the piece being drawn looks like now (set for each piece before its bones are drawn). */
    private CustomSuit.Design design = CustomSuit.Design.DEFAULT;

    @Override
    public void preRender(PoseStack poseStack, CustomCrUnitItem animatable, software.bernie.geckolib.cache.object.BakedGeoModel model, MultiBufferSource bufferSource,
                          VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        ItemStack stack = getCurrentStack();
        this.design = stack == null ? CustomSuit.Design.DEFAULT : CustomCrUnitItem.design(stack);
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }

    @Override
    public void renderRecursively(PoseStack poseStack, CustomCrUnitItem animatable, GeoBone bone, RenderType renderType, MultiBufferSource bufferSource,
                                  VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        CustomSuit.Look look = this.design.look();
        if (!look.shows(bone.getName(), this.design.thrusters())) return;     // a choice this look didn't make: it and what's on it
        int t = CustomSuit.tint(bone.getName());
        int c = colour, light = packedLight;
        if (t == CustomSuit.KEEP) c = 0xFFFFFFFF;
        else if (t >= 0) c = 0xFF000000 | look.rgb(CustomSuit.Colour.values()[t]);
        if (t == CustomSuit.Colour.GLOW.ordinal()) light = LightTexture.FULL_BRIGHT;
        super.renderRecursively(poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick, light, packedOverlay, c);
    }

    /** GeckoLib asks each custom piece for this. */
    public static final class Provider implements GeoRenderProvider {
        private CustomCrUnitRenderer renderer;

        @Override
        public <T extends LivingEntity> HumanoidModel<?> getGeoArmorRenderer(T entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<T> original) {
            if (this.renderer == null) this.renderer = new CustomCrUnitRenderer();
            return this.renderer;
        }
    }

    @SuppressWarnings("deprecation")
    static final class Model extends GeoModel<CustomCrUnitItem> {
        static ResourceLocation at(String path) {
            return ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, path);
        }

        @Override
        public ResourceLocation getModelResource(CustomCrUnitItem piece) {
            return at(MODEL);
        }

        @Override
        public ResourceLocation getTextureResource(CustomCrUnitItem piece) {
            return at(TEXTURE);
        }

        @Override
        public ResourceLocation getAnimationResource(CustomCrUnitItem piece) {
            return at(AstralDresses.ANIMATIONS);
        }

        @Override
        public ResourceLocation getModelResource(CustomCrUnitItem piece, GeoRenderer<CustomCrUnitItem> renderer) {
            return at(MODEL);
        }

        @Override
        public ResourceLocation getTextureResource(CustomCrUnitItem piece, GeoRenderer<CustomCrUnitItem> renderer) {
            return at(TEXTURE);
        }
    }
}
