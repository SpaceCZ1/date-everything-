package datealive;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * The Ratatoskr Manual on the server (docs/39): a copy for everyone the first time they join (the [manual] setting), and opening
 * it, with the advancements that unlock its late-game pages.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class ManualService {
    private ManualService() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) welcome(sp);
    }

    /** Her first time here: the manual, once (the setting allowing). */
    static boolean welcome(ServerPlayer sp) {
        if (sp.getData(DateALiveMod.MANUAL_GIVEN) || !DateALiveConfig.manualRules().giveOnFirstJoin()) return false;
        sp.setData(DateALiveMod.MANUAL_GIVEN, true);
        ItemHandlerHelper.giveItemToPlayer(sp, new ItemStack(DateALiveMod.RATATOSKR_MANUAL.get()));
        return true;
    }

    /** Opens the manual for her: what she's earned goes with it. */
    public static void open(ServerPlayer sp, boolean atBlock) {
        PacketDistributor.sendToPlayer(sp, new OpenManualPayload(earned(sp), DateALiveConfig.manualRules().lockEntries(), atBlock));
    }

    /** The mod's advancements she has. */
    static List<String> earned(ServerPlayer sp) {
        List<String> out = new ArrayList<>();
        MinecraftServer server = sp.getServer();
        if (server == null) return out;
        for (AdvancementHolder h : server.getAdvancements().getAllAdvancements()) {
            if (!h.id().getNamespace().equals(DateALiveMod.MODID)) continue;
            if (sp.getAdvancements().getOrStartProgress(h).isDone()) out.add(h.id().toString());
        }
        return out;
    }
}
