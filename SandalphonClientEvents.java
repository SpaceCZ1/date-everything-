package datealive;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * Sandalphon and the other heavy spirit weapons on the client. CLIENT ONLY.
 * - The "datealive:charge" item property that switches Sandalphon's glow models (sandalphon_sword.json).
 * - Players hold the heavy weapons (Sandalphon, the halberds, Nahemah) with both hands in third person and swing them
 *   through their combo, and raise Zafkiel's guns to aim ({@link SpiritWeaponThirdPerson}). Mobs keep their normal pose.
 *   First person is {@link SandalphonFirstPerson} and {@link SpiritWeaponFirstPerson}.
 * - The full-body animations (legs, lean) are set up when the game starts ({@link FullBodyAnimations}).
 */
@EventBusSubscriber(modid = DateALiveMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SandalphonClientEvents {
    private SandalphonClientEvents() {}

    /** Both hands on the weapon in the main hand (charging too), swung through its combo; null = the normal pose (it's in the
     *  off hand). */
    static final IClientItemExtensions TWO_HANDED = new IClientItemExtensions() {
        @Override
        public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
            return twoHanded(hand) ? SpiritWeaponThirdPerson.pose() : null;
        }
    };

    static boolean twoHanded(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND;
    }

    /** Zafkiel's guns in the main hand: raised to aim while you sneak, kicked up by each shot; otherwise held as usual (null). */
    static final IClientItemExtensions GUN = new IClientItemExtensions() {
        @Override
        public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
            return hand == InteractionHand.MAIN_HAND ? SpiritWeaponThirdPerson.gunPose(entity, stack) : null;
        }
    };

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(
                DateALiveMod.SANDALPHON_SWORD.get(),
                ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, SandalphonCharge.PROPERTY),
                (stack, level, entity, seed) -> SandalphonSwordItem.getCharge(stack, entity)));
        // Camael's halberd unfolding into its cannon for Megiddo (models camael_halberd_unfolding, camael_cannon)
        event.enqueueWork(() -> ItemProperties.register(
                DateALiveMod.CAMAEL_HALBERD.get(),
                ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "cannon"),
                (stack, level, entity, seed) -> entity instanceof net.minecraft.world.entity.player.Player p ? CamaelCannon.form(p) : 0));
        event.enqueueWork(FullBodyAnimations::setUp);
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        // FIX: Michael's Key wasn't here last time, so in third person it was held as a plain item instead of its lance hold
        event.registerItem(TWO_HANDED, DateALiveMod.SANDALPHON_SWORD.get(), DateALiveMod.CAMAEL_HALBERD.get(), DateALiveMod.MICHAEL_HALBERD.get(),
                DateALiveMod.NAHEMAH_SWORD.get(), DateALiveMod.MICHAEL_KEY.get(), DateALiveMod.RAPHAEL_LANCE.get(), DateALiveMod.LUCIFUGUS_SABER.get());
        event.registerItem(GUN, DateALiveMod.ZAFKIEL_PISTOL.get(), DateALiveMod.ZAFKIEL_MUSKET.get());
    }
}
