package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: the dating menu's "Her Story" button (docs/45): begin her next chapter, or carry on with this one. */
public record StoryPayload(int entityId) implements CustomPacketPayload {
    public static final Type<StoryPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "story"));

    public static final StreamCodec<FriendlyByteBuf, StoryPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, StoryPayload>() {
        @Override
        public StoryPayload decode(FriendlyByteBuf buf) {
            return new StoryPayload(buf.readInt());
        }

        @Override
        public void encode(FriendlyByteBuf buf, StoryPayload p) {
            buf.writeInt(p.entityId());
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(StoryPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer p) RouteService.press(p, payload.entityId());
        });
    }
}
