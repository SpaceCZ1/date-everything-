package datealive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Your gender and the Female Gender Mod's, kept the same (docs/43; what to do each time is PlayerGender.sync): your choice here
 * goes there (and into its file); a change in its own menu comes here; while you're a Spirit transformed it shows Female for
 * the time being (not kept in its file). Once a second. CLIENT only.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID, value = Dist.CLIENT)
public final class GenderClient {
    private GenderClient() {}

    static String lastOurs, lastFgm;

    static void forget() {
        lastOurs = null;
        lastFgm = null;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) {
            forget();
            return;
        }
        if (p.tickCount % 20 != 0) return;
        sync(p);
    }

    /** One look: returns what was done. */
    static PlayerGender.Sync sync(LocalPlayer p) {
        PlayerGender.Rules r = DateALiveConfig.genderRules();
        if (!r.femaleGenderMod() || !FgmBridge.loaded()) return PlayerGender.Sync.NONE;
        String gender = p.getData(DateALiveMod.GENDER), body = p.getData(DateALiveMod.BODY);
        String fgm = FgmBridge.gender(p.getUUID());
        if (fgm == null) return PlayerGender.Sync.NONE;                       // it hasn't loaded you yet
        String want = PlayerGender.fgm(gender, body, GenderService.spiritNow(p), r), base = PlayerGender.fgm(gender, body, false, r);
        String ours = gender + "/" + body;
        boolean changed = lastOurs != null && !ours.equals(lastOurs);
        PlayerGender.Sync todo = PlayerGender.sync(want, base, fgm, lastFgm, changed);
        switch (todo) {
            case PUSH, PUSH_SAVE -> {
                FgmBridge.setGender(p.getUUID(), want, todo == PlayerGender.Sync.PUSH_SAVE);
                lastFgm = want;
            }
            case PULL -> {
                String[] mine = PlayerGender.fromFgm(fgm);
                if (mine != null && r.allowChange()) {
                    PacketDistributor.sendToServer(new SetGenderPayload(mine[0], mine[1], p.getData(DateALiveMod.CHEST), p.getData(DateALiveMod.SHAPE)));
                    lastFgm = fgm;
                    lastOurs = mine[0] + "/" + mine[1];                         // when it comes back, it's not a new choice to tell it
                    return todo;
                } else {
                    FgmBridge.setGender(p.getUUID(), want, true);              // changing it is off here: back to yours
                    lastFgm = want;
                }
            }
            case NONE -> lastFgm = fgm;
        }
        lastOurs = ours;
        return todo;
    }
}
