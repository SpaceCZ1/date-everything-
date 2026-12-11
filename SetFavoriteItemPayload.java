package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SetFavoriteItemPayload(String itemRegName) implements CustomPacketPayload {
    public static final Type<SetFavoriteItemPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "set_favorite"));
    public static final StreamCodec<FriendlyByteBuf, SetFavoriteItemPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, SetFavoriteItemPayload::itemRegName, SetFavoriteItemPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(SetFavoriteItemPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            // FIX: the server used to store any text the client sent. Now: only a True Spirit who has not chosen yet (the screen
            // only opens for her), and only a real item.
            if (!player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty()) return;
            if (player.getData(DateALiveMod.SPIRIT_TYPE).equals("none")) return;
            if (!player.getData(DateALiveMod.FAVORITE_ITEM).equals("none")) return;
            ResourceLocation itemId = ResourceLocation.tryParse(payload.itemRegName());
            if (itemId == null || net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(itemId).filter(i -> i != net.minecraft.world.item.Items.AIR).isEmpty()) return;
            player.setData(DateALiveMod.FAVORITE_ITEM, itemId.toString());

            // Immediately execute the transformation after they pick their item!
            TransformPayload.handleData(new TransformPayload(), context);
        });
    }
}