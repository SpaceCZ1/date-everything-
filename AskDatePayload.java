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

/** Client -> server: "Ask on a Date" was pressed in the dating menu. */
public record AskDatePayload(int targetEntityId) implements CustomPacketPayload {
    public static final Type<AskDatePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "ask_date"));

    public static final StreamCodec<FriendlyByteBuf, AskDatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, AskDatePayload::targetEntityId,
            AskDatePayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(AskDatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            Entity target = player.level().getEntity(payload.targetEntityId());
            if (PayloadChecks.canDateNpc(player, target) && target instanceof LivingEntity spirit) DateService.ask(player, spirit);
        });
    }
}
