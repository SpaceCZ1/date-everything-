package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client -> server: a CR-Unit Fabricator button: CRAFT, one recipe back or on (PREV, NEXT), a family back or on (PREV_FAMILY,
 * NEXT_FAMILY), FILL the grid from her inventory, CLEAR it back. Only from that Fabricator's own open window.
 */
public record FabricatorCraftPayload(BlockPos pos, int action) implements CustomPacketPayload {
    public static final int CRAFT = 0, PREV = 1, NEXT = 2, FILL = 3, CLEAR = 4, PREV_FAMILY = 5, NEXT_FAMILY = 6;
    public static final Type<FabricatorCraftPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "fabricator_craft"));

    public static final StreamCodec<io.netty.buffer.ByteBuf, FabricatorCraftPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, FabricatorCraftPayload::pos,
            ByteBufCodecs.INT, FabricatorCraftPayload::action,
            FabricatorCraftPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FabricatorCraftPayload payload, net.neoforged.neoforge.network.handling.IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            // you can only press these buttons while that fabricator's own screen is open
            if (!(player.containerMenu instanceof AstFabricatorMenu menu) || !menu.getBlockEntity().getBlockPos().equals(payload.pos())) return;
            if (!(player.level().getBlockEntity(payload.pos()) instanceof AstFabricatorBlockEntity be)) return;
            switch (payload.action()) {
                case CRAFT -> be.startCrafting(player);
                case PREV -> be.cycle(-1);
                case NEXT -> be.cycle(1);
                case PREV_FAMILY -> be.cycle(-2);
                case NEXT_FAMILY -> be.cycle(2);
                case FILL -> be.fill(player);
                case CLEAR -> be.clear(player);
                default -> { }
            }
        });
    }
}
