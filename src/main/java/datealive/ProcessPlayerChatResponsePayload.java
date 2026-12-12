package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ProcessPlayerChatResponsePayload(int shidoId, int affectionChange) implements CustomPacketPayload {
    public static final Type<ProcessPlayerChatResponsePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "process_player_chat_response"));
    public static final StreamCodec<FriendlyByteBuf, ProcessPlayerChatResponsePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, ProcessPlayerChatResponsePayload::shidoId,
            ByteBufCodecs.INT, ProcessPlayerChatResponsePayload::affectionChange,
            ProcessPlayerChatResponsePayload::new
    );

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(ProcessPlayerChatResponsePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer spirit = (ServerPlayer) context.player();

            // FIX: only react to a message that was really sent to you (SendPlayerChatPayload records it), only once, and
            // only with one of the three reactions the screen offers. Before, you could send any number at any time.
            if (!PayloadChecks.isAllowedAffectionChange(payload.affectionChange())) return;
            long now = spirit.level().getGameTime();
            if (!spirit.getPersistentData().contains("pending_chat_from")
                    || spirit.getPersistentData().getInt("pending_chat_from") != payload.shidoId()
                    || now - spirit.getPersistentData().getLong("pending_chat_time") > 6000L) return;
            spirit.getPersistentData().remove("pending_chat_from");

            // Adjust the Spirit player's persistent affection tag!
            int currentAffection = spirit.getPersistentData().getInt("spirit_affection");
            currentAffection += payload.affectionChange();
            spirit.getPersistentData().putInt("spirit_affection", currentAffection);

            Entity shidoEntity = spirit.level().getEntity(payload.shidoId());
            if (shidoEntity instanceof ServerPlayer shido) {
                if (payload.affectionChange() > 0) {
                    if (spirit.level() instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.HEART, spirit.getX(), spirit.getY() + 2.0, spirit.getZ(), 3, 0.5, 0.5, 0.5, 0);
                    }
                    shido.displayClientMessage(Component.literal("§dShe liked your message! Affection increased: " + currentAffection + "/100"), true);
                    spirit.displayClientMessage(Component.literal("§dYou reacted positively. Affection: " + currentAffection + "/100"), true);
                } else {
                    shido.displayClientMessage(Component.literal("§cShe didn't like your message... Affection dropped to: " + currentAffection + "/100"), true);
                    spirit.displayClientMessage(Component.literal("§cYou reacted negatively. Affection: " + currentAffection + "/100"), true);
                    shido.level().playSound(null, spirit.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 1.0F, 1.0F);
                }
            }
        });
    }
}