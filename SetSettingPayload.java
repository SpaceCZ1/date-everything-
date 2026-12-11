package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server: change a server setting from the settings screen (docs/40): its path and the value typed, or put it
 * back to its default. The server checks she may (SettingsService) and that the value is right. Only game data.
 */
public record SetSettingPayload(String path, String value, boolean reset) implements CustomPacketPayload {
    public static final Type<SetSettingPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "set_setting"));
    static final int PATH = 256, VALUE = 4096;

    public static final StreamCodec<FriendlyByteBuf, SetSettingPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, SetSettingPayload>() {
        @Override
        public SetSettingPayload decode(FriendlyByteBuf buf) {
            return new SetSettingPayload(buf.readUtf(PATH), buf.readUtf(VALUE), buf.readBoolean());
        }

        @Override
        public void encode(FriendlyByteBuf buf, SetSettingPayload p) {
            buf.writeUtf(p.path(), PATH);
            buf.writeUtf(p.value().length() > VALUE ? p.value().substring(0, VALUE) : p.value(), VALUE);
            buf.writeBoolean(p.reset());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(SetSettingPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer sp) SettingsService.request(sp, payload);
        });
    }
}
