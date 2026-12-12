package datealive;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * A Reiryoku Container's icon shows how full it is: the "datealive:fill" item property (0, 0.25 .. 1) picks one of its five
 * models (models/item/reiryoku_container.json). CLIENT ONLY.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ReiryokuClientEvents {
    private ReiryokuClientEvents() {}

    public static final String FILL = "fill";

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(
                DateALiveMod.REIRYOKU_CONTAINER_ITEM.get(),
                ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, FILL),
                (stack, level, entity, seed) -> fill(stack)));
    }

    /** 0 empty, 0.25 .. 0.75 partly, 1 full. */
    static float fill(ItemStack stack) {
        int max = ReiryokuContainerItem.max(stack);
        return Reiryoku.fillLevel(ReiryokuContainerItem.amount(stack), max > 0 ? max : DateALiveConfig.reiryokuRules().containerCapacity()) / 4F;
    }
}
