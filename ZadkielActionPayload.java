package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * From the saddle of Zadkiel: left-click (the claw) or right-click (the breath). The server only does it for the rabbit's own
 * spirit riding it, when it's ready and she can pay ({@link ZadkielEntity#command}).
 */
public record ZadkielActionPayload(int action) implements CustomPacketPayload {
    public static final Type<ZadkielActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "zadkiel_action"));
    public static final StreamCodec<FriendlyByteBuf, ZadkielActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, ZadkielActionPayload::action,
            ZadkielActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(ZadkielActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            ZadkielRide.Action[] all = ZadkielRide.Action.values();
            if (payload.action() < 0 || payload.action() >= all.length) return;
            if (player.getVehicle() instanceof ZadkielEntity z) z.command(player, all[payload.action()]);
        });
    }
}
