package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenGiftMenuPayload(int targetEntityId) implements CustomPacketPayload {
    public static final Type<OpenGiftMenuPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "open_gift_menu"));
    public static final StreamCodec<FriendlyByteBuf, OpenGiftMenuPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.INT, OpenGiftMenuPayload::targetEntityId, OpenGiftMenuPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(OpenGiftMenuPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            // FIX: only open the gift menu for a spirit you are allowed to date and are standing next to
            if (!PayloadChecks.canDate(player, player.level().getEntity(payload.targetEntityId()))) return;
            // Opens the container safely on the server
            player.openMenu(new SimpleMenuProvider(
                    (id, inv, p) -> new GiftMenu(id, inv, payload.targetEntityId()),
                    Component.literal("Offer a Gift")
            ), buf -> buf.writeInt(payload.targetEntityId()));
        });
    }
}