package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server -> client: a server setting changed (docs/40), so every player's copy and open screens follow at once ({@code by}:
 * who changed it). Or, to the one who asked, why it couldn't ({@code error} not empty; nothing changed). Only game data.
 */
public record SettingChangedPayload(String path, String value, String by, String error) implements CustomPacketPayload {
    public static final Type<SettingChangedPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "setting_changed"));
    static final int PATH = 256, VALUE = 4096, SHORT = 256;

    public static final StreamCodec<FriendlyByteBuf, SettingChangedPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, SettingChangedPayload>() {
        @Override
        public SettingChangedPayload decode(FriendlyByteBuf buf) {
            return new SettingChangedPayload(buf.readUtf(PATH), buf.readUtf(VALUE), buf.readUtf(SHORT), buf.readUtf(SHORT));
        }

        @Override
        public void encode(FriendlyByteBuf buf, SettingChangedPayload p) {
            buf.writeUtf(cut(p.path(), PATH), PATH);
            buf.writeUtf(cut(p.value(), VALUE), VALUE);
            buf.writeUtf(cut(p.by(), SHORT), SHORT);
            buf.writeUtf(cut(p.error(), SHORT), SHORT);
        }
    };

    static String cut(String s, int max) {
        return s == null ? "" : s.length() > max ? s.substring(0, max) : s;
    }

    public boolean failed() {
        return !error.isEmpty();
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(SettingChangedPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> SettingsClient.changed(payload));
    }
}
