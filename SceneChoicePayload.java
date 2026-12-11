package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server: your answer in a scene of her story (docs/45): which scene (the token it came with) and which answer (-1:
 * a scene without answers, read to the end). The server checks it's hers, yours, and the scene she's at (RouteService.choose).
 */
public record SceneChoicePayload(int entityId, int token, int option) implements CustomPacketPayload {
    public static final Type<SceneChoicePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "scene_choice"));

    public static final StreamCodec<FriendlyByteBuf, SceneChoicePayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, SceneChoicePayload>() {
        @Override
        public SceneChoicePayload decode(FriendlyByteBuf buf) {
            return new SceneChoicePayload(buf.readInt(), buf.readVarInt(), buf.readVarInt());
        }

        @Override
        public void encode(FriendlyByteBuf buf, SceneChoicePayload p) {
            buf.writeInt(p.entityId());
            buf.writeVarInt(p.token());
            buf.writeVarInt(p.option());
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(SceneChoicePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer p) RouteService.choose(p, payload.entityId(), payload.token(), payload.option());
        });
    }
}
