package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server -> client: the first time you transform into a spirit whose dresses have designs, the dress picker opens. */
public record OpenDressPickerPayload(String spirit) implements CustomPacketPayload {
    public static final Type<OpenDressPickerPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "open_dress_picker"));

    public static final StreamCodec<FriendlyByteBuf, OpenDressPickerPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, OpenDressPickerPayload>() {
        @Override
        public OpenDressPickerPayload decode(FriendlyByteBuf buf) {
            return new OpenDressPickerPayload(buf.readUtf(64));
        }

        @Override
        public void encode(FriendlyByteBuf buf, OpenDressPickerPayload p) {
            buf.writeUtf(p.spirit(), 64);
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(OpenDressPickerPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> AstralDressScreen.open(payload.spirit(), true));
    }
}
