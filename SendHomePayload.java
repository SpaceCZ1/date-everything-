package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** Client -> server (Spirit Journal): send her back to her Spirit Bed. */
public record SendHomePayload(String spirit) implements CustomPacketPayload {
    public static final Type<SendHomePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "send_home"));
    public static final StreamCodec<FriendlyByteBuf, SendHomePayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SendHomePayload decode(FriendlyByteBuf buf) {
            return new SendHomePayload(buf.readUtf(64));
        }

        @Override
        public void encode(FriendlyByteBuf buf, SendHomePayload p) {
            buf.writeUtf(Fraxinus.clip(p.spirit(), 64), 64);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(final SendHomePayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            try {
                SpiritHome.sendHome(player, UUID.fromString(payload.spirit()));
            } catch (IllegalArgumentException ignored) {
                // not a UUID: ignore
            }
        });
    }
}
