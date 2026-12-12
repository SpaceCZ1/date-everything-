package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server -> client: a research minigame starts at the lab at {@code pos}. The seed and the game's numbers (FormulaWave.Rules,
 * never anything else from the config) let the player's game play exactly what the server will check.
 */
public record WaveStartPayload(BlockPos pos, long seed, int[] rules) implements CustomPacketPayload {
    public static final Type<WaveStartPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "wave_start"));
    public static final StreamCodec<FriendlyByteBuf, WaveStartPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public WaveStartPayload decode(FriendlyByteBuf buf) {
            return new WaveStartPayload(buf.readBlockPos(), buf.readLong(), buf.readVarIntArray(FormulaWave.Rules.COUNT));
        }

        @Override
        public void encode(FriendlyByteBuf buf, WaveStartPayload p) {
            buf.writeBlockPos(p.pos());
            buf.writeLong(p.seed());
            buf.writeVarIntArray(p.rules());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(final WaveStartPayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> FormulaLabClient.start(payload.pos(), payload.seed(), FormulaWave.Rules.decode(payload.rules())));
    }
}
