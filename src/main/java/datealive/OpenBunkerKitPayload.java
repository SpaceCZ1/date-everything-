package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server -> client: a Bunker Kit used on a block: open the design picker there ({@code turns}: facing the player; {@code tier}:
 * the kit's; {@code hand}: which hand holds it). With {@code sneak} and a preview showing, the client builds it instead.
 */
public record OpenBunkerKitPayload(BlockPos pos, int turns, int tier, int hand, boolean sneak) implements CustomPacketPayload {
    public static final Type<OpenBunkerKitPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "open_bunker_kit"));

    public static final StreamCodec<FriendlyByteBuf, OpenBunkerKitPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, OpenBunkerKitPayload>() {
        @Override
        public OpenBunkerKitPayload decode(FriendlyByteBuf buf) {
            return new OpenBunkerKitPayload(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean());
        }

        @Override
        public void encode(FriendlyByteBuf buf, OpenBunkerKitPayload p) {
            buf.writeBlockPos(p.pos());
            buf.writeVarInt(Math.floorMod(p.turns(), 4));
            buf.writeVarInt(Math.max(1, Math.min(3, p.tier())));
            buf.writeVarInt(p.hand() == 1 ? 1 : 0);
            buf.writeBoolean(p.sneak());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(OpenBunkerKitPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> BunkerClient.kitUsed(payload));
    }
}
