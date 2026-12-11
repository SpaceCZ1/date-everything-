package datealive;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;

/**
 * Draws an astral dress on whoever wears it (players, spirits, anything with a humanoid armor layer) as a GeckoLib model: the
 * wearer's spirit's design that the piece shows ({@link AstralDressItem#style}). GeckoLib moves each part of the model with the
 * matching part of the body (bones armorHead, armorBody, armorRightArm, ... as listed in {@link AstralDresses#BONES}) and shows
 * the parts each piece covers. CLIENT only.
 */
public class AstralDressRenderer extends GeoArmorRenderer<AstralDressItem> {
    public AstralDressRenderer() {
        super(new Model());
    }

    /** The pieces her dress's tier doesn't show yet (or a torn dress has lost for now) aren't drawn (AstralDressItem.shows). */
    @Override
    protected void applyBoneVisibilityBySlot(EquipmentSlot slot) {
        super.applyBoneVisibilityBySlot(slot);
        ItemStack stack = getCurrentStack();
        if (stack != null && !AstralDressItem.shows(stack, slot)) setAllBonesVisible(false);
    }

    /** GeckoLib asks each dress item for this. It draws the dresses that have designs, and leaves the rest to the game (null). */
    public static final class Provider implements GeoRenderProvider {
        private AstralDressRenderer renderer;

        @Override
        public <T extends LivingEntity> HumanoidModel<?> getGeoArmorRenderer(T entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<T> original) {
            if (stack == null || !(stack.getItem() instanceof AstralDressItem dress) || !AstralDresses.designed(dress.spirit())) return null;
            if (this.renderer == null) this.renderer = new AstralDressRenderer();
            return this.renderer;
        }
    }

    /** The model and texture of the design the piece being drawn shows. */
    @SuppressWarnings("deprecation")
    static final class Model extends GeoModel<AstralDressItem> {
        static ResourceLocation at(String path) {
            return ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, path);
        }

        static int style(GeoRenderer<AstralDressItem> renderer) {
            if (renderer instanceof GeoArmorRenderer<AstralDressItem> armor && armor.getCurrentStack() != null) return AstralDressItem.style(armor.getCurrentStack());
            return 0;
        }

        @Override
        public ResourceLocation getModelResource(AstralDressItem dress, GeoRenderer<AstralDressItem> renderer) {
            return at(AstralDresses.model(dress.spirit(), style(renderer)));
        }

        @Override
        public ResourceLocation getTextureResource(AstralDressItem dress, GeoRenderer<AstralDressItem> renderer) {
            return at(AstralDresses.texture(dress.spirit(), style(renderer)));
        }

        @Override
        public ResourceLocation getModelResource(AstralDressItem dress) {
            return at(AstralDresses.model(dress.spirit(), 0));
        }

        @Override
        public ResourceLocation getTextureResource(AstralDressItem dress) {
            return at(AstralDresses.texture(dress.spirit(), 0));
        }

        @Override
        public ResourceLocation getAnimationResource(AstralDressItem dress) {
            return at(AstralDresses.ANIMATIONS);
        }
    }
}
