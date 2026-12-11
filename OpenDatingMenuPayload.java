package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

// FIX: "sealed" lets the menu hide the seal button for a spirit who is already sealed.
// FIX: talkWaitTicks / giftWaitTicks (0 = ready) let the menu say "she needs a rest" BEFORE you try, instead of after.
// dateState / dateInfo: whether she can be asked on a date (DateService.MENU_*) and a line about it.
/** storyState (docs/45): a Route.Avail's ordinal; storyInfo what the "Her Story" button says; sealOpen: the server would seal her now. */
public record OpenDatingMenuPayload(int targetEntityId, int affection, boolean isPlayer, String targetName, String identity, String favoriteItem, boolean sealed, int talkWaitTicks, int giftWaitTicks, int dateState, String dateInfo,
                                    int storyState, String storyInfo, boolean sealOpen) implements CustomPacketPayload {
    public static final Type<OpenDatingMenuPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "open_dating_menu"));

    // 14 fields, so the codec is written out by hand (the order of reading and writing has to match)
    public static final StreamCodec<FriendlyByteBuf, OpenDatingMenuPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, OpenDatingMenuPayload>() {
        @Override
        public OpenDatingMenuPayload decode(FriendlyByteBuf buf) {
            return new OpenDatingMenuPayload(buf.readInt(), buf.readInt(), buf.readBoolean(), buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readBoolean(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readUtf(200),
                    buf.readVarInt(), buf.readUtf(200), buf.readBoolean());
        }

        @Override
        public void encode(FriendlyByteBuf buf, OpenDatingMenuPayload payload) {
            buf.writeInt(payload.targetEntityId());
            buf.writeInt(payload.affection());
            buf.writeBoolean(payload.isPlayer());
            buf.writeUtf(payload.targetName());
            buf.writeUtf(payload.identity());
            buf.writeUtf(payload.favoriteItem());
            buf.writeBoolean(payload.sealed());
            buf.writeInt(payload.talkWaitTicks());
            buf.writeInt(payload.giftWaitTicks());
            buf.writeInt(payload.dateState());
            buf.writeUtf(payload.dateInfo(), 200);
            buf.writeVarInt(payload.storyState());
            buf.writeUtf(payload.storyInfo().length() > 200 ? payload.storyInfo().substring(0, 200) : payload.storyInfo(), 200);
            buf.writeBoolean(payload.sealOpen());
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(OpenDatingMenuPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            KeybindHandler.openDatingMenu(payload.targetEntityId(), payload.affection(), payload.isPlayer(), payload.targetName(), payload.identity(), payload.favoriteItem(), payload.sealed(), payload.talkWaitTicks(), payload.giftWaitTicks(), payload.dateState(), payload.dateInfo(),
                    payload.storyState(), payload.storyInfo(), payload.sealOpen());
        });
    }
}
