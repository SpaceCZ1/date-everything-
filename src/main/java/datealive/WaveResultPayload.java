package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server -> client: how the research at {@code pos} ended, as the server played it. */
public record WaveResultPayload(BlockPos pos, boolean success, String message) implements CustomPacketPayload {
    public static final Type<WaveResultPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "wave_result"));
    public static final int MAX_MESSAGE = 300;
    public static final StreamCodec<FriendlyByteBuf, WaveResultPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public WaveResultPayload decode(FriendlyByteBuf buf) {
            return new WaveResultPayload(buf.readBlockPos(), buf.readBoolean(), buf.readUtf(MAX_MESSAGE));
        }

        @Override
        public void encode(FriendlyByteBuf buf, WaveResultPayload p) {
            buf.writeBlockPos(p.pos());
            buf.writeBoolean(p.success());
            buf.writeUtf(Fraxinus.clip(p.message(), MAX_MESSAGE), MAX_MESSAGE);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(final WaveResultPayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> FormulaLabClient.result(payload.pos(), payload.success(), payload.message()));
    }
}
