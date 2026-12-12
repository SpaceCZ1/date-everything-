package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server: what the player did in the research minigame from tick {@code from} to {@code to} (the ticks before which
 * the button went down or up), or that they gave it up ({@code quit}). The console plays it again (WaveSession) and checks it.
 */
public record WaveInputPayload(BlockPos pos, int from, int to, int[] toggles, boolean quit) implements CustomPacketPayload {
    public static final Type<WaveInputPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "wave_input"));
    public static final StreamCodec<FriendlyByteBuf, WaveInputPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public WaveInputPayload decode(FriendlyByteBuf buf) {
            return new WaveInputPayload(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt(), buf.readVarIntArray(WaveSession.MAX_CHUNK), buf.readBoolean());
        }

        @Override
        public void encode(FriendlyByteBuf buf, WaveInputPayload p) {
            buf.writeBlockPos(p.pos());
            buf.writeVarInt(p.from());
            buf.writeVarInt(p.to());
            buf.writeVarIntArray(p.toggles());
            buf.writeBoolean(p.quit());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(final WaveInputPayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            BlockPos pos = payload.pos();
            if (!player.level().isLoaded(pos)) return;
            if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 256) return;
            if (player.level().getBlockEntity(pos) instanceof FormulaLabConsoleBlockEntity console) {
                console.input(player, payload.from(), payload.to(), payload.toggles(), payload.quit());
            }
        });
    }
}
