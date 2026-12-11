package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: the player pressed "Communicate" in the dating menu. The server decides AI or scripted. */
public record StartConversationPayload(int targetEntityId) implements CustomPacketPayload {
    public static final Type<StartConversationPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "start_conversation"));

    public static final StreamCodec<FriendlyByteBuf, StartConversationPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, StartConversationPayload::targetEntityId,
            StartConversationPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(StartConversationPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            Entity target = player.level().getEntity(payload.targetEntityId());
            // only an NPC spirit you are standing next to (a sealed one only talks to her owner)
            if (PayloadChecks.canDateNpc(player, target) && target instanceof LivingEntity spirit) {
                TalkService.start(player, spirit);
            }
        });
    }
}
