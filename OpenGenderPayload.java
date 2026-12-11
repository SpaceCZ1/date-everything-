package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server -> client: open the gender and body screen (docs/43). first: her first join (she hasn't chosen yet). Only game data. */
public record OpenGenderPayload(boolean first) implements CustomPacketPayload {
    public static final Type<OpenGenderPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "open_gender"));

    public static final StreamCodec<FriendlyByteBuf, OpenGenderPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, OpenGenderPayload>() {
        @Override
        public OpenGenderPayload decode(FriendlyByteBuf buf) {
            return new OpenGenderPayload(buf.readBoolean());
        }

        @Override
        public void encode(FriendlyByteBuf buf, OpenGenderPayload p) {
            buf.writeBoolean(p.first());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(OpenGenderPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> GenderScreen.open(payload.first()));
    }
}
