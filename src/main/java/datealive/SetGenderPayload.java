package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server: her choice (docs/43, docs/44): the gender ("male", "female", "other"), the body ("feminine", "masculine"),
 * the chest size (0 to 100) and the other seven sliders ("30,50,50,35,50,50,50"). From the gender screen, or from the Female
 * Gender Mod's menu (GenderClient). The server checks it all (GenderService.choose). Only game data, short strings.
 */
public record SetGenderPayload(String gender, String body, int chest, String shape) implements CustomPacketPayload {
    public static final Type<SetGenderPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "set_gender"));
    static final int MAX = 16, MAX_SHAPE = 48;

    public static final StreamCodec<FriendlyByteBuf, SetGenderPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, SetGenderPayload>() {
        @Override
        public SetGenderPayload decode(FriendlyByteBuf buf) {
            return new SetGenderPayload(buf.readUtf(MAX), buf.readUtf(MAX), buf.readVarInt(), buf.readUtf(MAX_SHAPE));
        }

        @Override
        public void encode(FriendlyByteBuf buf, SetGenderPayload p) {
            buf.writeUtf(p.gender().length() > MAX ? "" : p.gender(), MAX);
            buf.writeUtf(p.body().length() > MAX ? "" : p.body(), MAX);
            buf.writeVarInt(p.chest());
            buf.writeUtf(p.shape() == null || p.shape().length() > MAX_SHAPE ? "" : p.shape(), MAX_SHAPE);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(SetGenderPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer p) GenderService.choose(p, payload.gender(), payload.body(), payload.chest(), payload.shape());
        });
    }
}
