package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SendPlayerChatPayload(int targetEntityId, String message) implements CustomPacketPayload {
    public static final Type<SendPlayerChatPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "send_player_chat"));
    public static final StreamCodec<FriendlyByteBuf, SendPlayerChatPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, SendPlayerChatPayload::targetEntityId,
            ByteBufCodecs.STRING_UTF8, SendPlayerChatPayload::message,
            SendPlayerChatPayload::new
    );

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(SendPlayerChatPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer shido = (ServerPlayer) context.player();
            Entity target = shido.level().getEntity(payload.targetEntityId());

            // FIX: only a spirit player you may date and stand next to; the text is cleaned and limited, there is a short delay
            // between messages, and the spirit's answer is only accepted for a message that was really sent.
            if (target instanceof ServerPlayer targetPlayer && PayloadChecks.canDate(shido, targetPlayer)) {
                String message = payload.message().replace("§", "").trim();
                if (message.isEmpty() || message.length() > 100) return;   // the chat box allows 100 characters

                long now = shido.level().getGameTime();
                if (now - shido.getPersistentData().getLong("last_player_chat_sent") < 60L) {
                    shido.displayClientMessage(Component.literal("§cNot so fast!"), true);
                    return;
                }
                shido.getPersistentData().putLong("last_player_chat_sent", now);
                targetPlayer.getPersistentData().putInt("pending_chat_from", shido.getId());
                targetPlayer.getPersistentData().putLong("pending_chat_time", now);

                // Forward the message to the Spirit player!
                PacketDistributor.sendToPlayer(targetPlayer, new ReceivePlayerChatPayload(shido.getId(), shido.getName().getString(), message));
                shido.displayClientMessage(Component.literal("§dMessage sent to " + targetPlayer.getName().getString() + "! Waiting for reaction..."), true);
            }
        });
    }
}