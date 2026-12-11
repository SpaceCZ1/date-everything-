package datealive;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: "Ask Fraxinus" in an AI talk with this spirit. */
public record AskFraxinusPayload(int targetEntityId) implements CustomPacketPayload {
    public static final Type<AskFraxinusPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "ask_fraxinus"));
    public static final StreamCodec<ByteBuf, AskFraxinusPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.INT, AskFraxinusPayload::targetEntityId, AskFraxinusPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(final AskFraxinusPayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) FraxinusService.ask(player, payload.targetEntityId());
        });
    }
}
