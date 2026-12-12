package datealive;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/**
 * What your game remembers about the world it's connected to, forgotten when you leave it (docs/38): the DEM threat on your HUD,
 * the last Uplink scan, a bunker preview's spot, where you were in the manual. Otherwise the next world (or server) showed the last one's until it sent its
 * own. CLIENT ONLY.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID, value = Dist.CLIENT)
public final class ClientSession {
    private ClientSession() {}

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        forget();
    }

    static void forget() {
        DemThreatHud.shown = null;
        UplinkScanPayload.last = null;
        BunkerClient.anchor = null;
        BunkerClient.previewUntil = 0;
        ManualClient.last = ManualBook.Place.HOME;                     // the manual opens at its contents in the next world (docs/39)
    }
}
