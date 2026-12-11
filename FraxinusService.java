package datealive;

import com.mojang.logging.LogUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * "Ask Fraxinus" in AI talks (the rules are in Fraxinus). The AI writes one piece of advice from the talk so far: usually
 * Reine's good advice, sometimes Kannazuki's terrible advice. Scripted talks handle the button on the client.
 */
public final class FraxinusService {
    private FraxinusService() {}

    private static final Logger LOG = LogUtils.getLogger();
    /** Hints used per talk (the talk object is the key, so a new talk starts at 0). */
    private static final Map<AiTalk, Integer> USED = new WeakHashMap<>();

    public static void ask(ServerPlayer player, int targetId) {
        MinecraftServer server = player.getServer();
        AiTalk talk = TalkService.aiTalkOf(player);
        Fraxinus.Rules rules = DateALiveConfig.fraxinusRules();
        if (server == null) return;
        if (talk == null) {                                   // a scripted talk: the hint was shown on the client already
            CompoundTag d = player.getPersistentData();
            if (rules.hintsForTalk() > 0 && d.getBoolean(ConversationService.P_ACTIVE) && d.getInt(ConversationService.P_TARGET) == targetId) {
                ModAdvancements.award(player, "fraxinus");
            }
            return;
        }
        if (talk.targetId != targetId || talk.ended() || !talk.opened()) return;
        int used = USED.getOrDefault(talk, 0);
        if (used >= rules.hintsForTalk()) return;
        USED.put(talk, used + 1);
        ModAdvancements.award(player, "fraxinus");

        boolean wrong = player.getRandom().nextInt(100) < rules.wrongChance();
        String speaker = Fraxinus.speaker(wrong);
        Entity e = player.serverLevel().getEntity(targetId);
        LivingEntity spirit = e instanceof LivingEntity l ? l : null;
        String personality = spirit == null ? "a Spirit"
                : SpiritPersonas.personality(SpiritPersona.ensure(spirit).personality()).description();
        AiSettings settings = DateALiveConfig.aiSettings();
        if (settings.problem() != null) {
            send(player, targetId, speaker, Fraxinus.fallback(wrong));
            return;
        }
        String playerName = player.getName().getString();
        String system = Fraxinus.system(wrong, talk.spiritName, personality, playerName);
        List<AiRequests.ChatTurn> turns = List.of(new AiRequests.ChatTurn(true, Fraxinus.transcript(talk.turns(), talk.spiritName, playerName)));
        AiRequests.HttpCall call = AiRequests.build(settings, system, turns);
        AiHttp.post(call, settings.timeoutSeconds()).thenAccept(result -> server.execute(() -> {
            AiRequests.Answer answer = result.status() == -1 ? new AiRequests.Answer(null, result.error(), false)
                    : AiRequests.read(settings.provider(), result.status(), result.body());
            String advice = Fraxinus.fallback(wrong);
            if (answer.ok()) {
                String said = SpiritReply.parse(answer.text()).reply();
                if (!said.equals("...")) advice = said;
            } else {
                LOG.warn("[Date A Live] Fraxinus advice failed: {}", answer.error());
            }
            send(player, targetId, speaker, advice);
        }));
    }

    private static void send(ServerPlayer player, int targetId, String speaker, String text) {
        PacketDistributor.sendToPlayer(player, new FraxinusAdvicePayload(targetId, speaker, text));
    }
}
