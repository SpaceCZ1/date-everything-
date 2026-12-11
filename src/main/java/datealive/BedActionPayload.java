package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: a click in the Spirit Bed window (SpiritHome.ASSIGN, UNASSIGN, RADIUS_SET or SEND_HOME). */
public record BedActionPayload(BlockPos pos, int action, String value) implements CustomPacketPayload {
    public static final Type<BedActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "bed_action"));
    public static final StreamCodec<FriendlyByteBuf, BedActionPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public BedActionPayload decode(FriendlyByteBuf buf) {
            return new BedActionPayload(buf.readBlockPos(), buf.readInt(), buf.readUtf(64));
        }

        @Override
        public void encode(FriendlyByteBuf buf, BedActionPayload p) {
            buf.writeBlockPos(p.pos());
            buf.writeInt(p.action());
            buf.writeUtf(Fraxinus.clip(p.value(), 64), 64);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(final BedActionPayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) SpiritHome.bedAction(player, payload.pos(), payload.action(), payload.value());
        });
    }
}
