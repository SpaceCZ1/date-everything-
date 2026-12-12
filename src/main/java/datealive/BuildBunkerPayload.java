package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server: build this design here (the block clicked), turned and moved as the picker set it, from the kit in that
 * hand. The server checks everything again (BunkerService.build).
 */
public record BuildBunkerPayload(String design, BlockPos pos, int turns, int ox, int oy, int oz, int hand) implements CustomPacketPayload {
    public static final Type<BuildBunkerPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "build_bunker"));

    public static final StreamCodec<FriendlyByteBuf, BuildBunkerPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, BuildBunkerPayload>() {
        @Override
        public BuildBunkerPayload decode(FriendlyByteBuf buf) {
            return new BuildBunkerPayload(buf.readUtf(128), buf.readBlockPos(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        }

        @Override
        public void encode(FriendlyByteBuf buf, BuildBunkerPayload p) {
            buf.writeUtf(p.design(), 128);
            buf.writeBlockPos(p.pos());
            buf.writeVarInt(Math.floorMod(p.turns(), 4));
            buf.writeVarInt(p.ox());
            buf.writeVarInt(p.oy());
            buf.writeVarInt(p.oz());
            buf.writeVarInt(p.hand() == 1 ? 1 : 0);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(BuildBunkerPayload p, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sp)) return;
            String no = BunkerService.build(sp, p.design(), p.pos(), p.turns(), p.ox(), p.oy(), p.oz(), p.hand() == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
            if (no != null) sp.displayClientMessage(Component.literal(no), false);
        });
    }
}
