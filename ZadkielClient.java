package datealive;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Riding Zadkiel: your attack (left-click) is its claw and your use key (right-click) its frost breath, instead of what your
 * hand would do. CLIENT ONLY.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID, value = Dist.CLIENT)
public final class ZadkielClient {
    private ZadkielClient() {}

    /** When each can be asked for again (game time), so holding a button doesn't flood the server. */
    private static final long[] NEXT = new long[ZadkielRide.Action.values().length];

    @SubscribeEvent
    public static void onInteract(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (!(mc.player.getVehicle() instanceof ZadkielEntity z) || z.getControllingPassenger() != mc.player) return;
        ZadkielRide.Action a = event.isAttack() ? ZadkielRide.Action.CLAW : event.isUseItem() ? ZadkielRide.Action.BREATH : null;
        if (a == null) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        long now = mc.level.getGameTime();
        if (now < NEXT[a.ordinal()]) return;
        NEXT[a.ordinal()] = now + (a == ZadkielRide.Action.CLAW ? ZadkielRide.CLAW_COOLDOWN : ZadkielRide.BREATH_COOLDOWN);
        PacketDistributor.sendToServer(new ZadkielActionPayload(a.ordinal()));
    }
}
