package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: she confirmed inverting (InvertScreen; docs/42). Nothing in it: the server checks she may (QliphaService.invert). */
public record InvertPayload() implements CustomPacketPayload {
    public static final Type<InvertPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "invert"));

    public static final StreamCodec<FriendlyByteBuf, InvertPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, InvertPayload>() {
        @Override
        public InvertPayload decode(FriendlyByteBuf buf) {
            return new InvertPayload();
        }

        @Override
        public void encode(FriendlyByteBuf buf, InvertPayload p) {
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(InvertPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer p) QliphaService.invert(p);
        });
    }
}
