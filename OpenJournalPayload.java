package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: the journal key was pressed. The server answers with JournalDataPayload. */
public record OpenJournalPayload() implements CustomPacketPayload {
    public static final Type<OpenJournalPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "open_journal"));

    public static final StreamCodec<FriendlyByteBuf, OpenJournalPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, OpenJournalPayload>() {
        @Override
        public OpenJournalPayload decode(FriendlyByteBuf buf) {
            return new OpenJournalPayload();
        }

        @Override
        public void encode(FriendlyByteBuf buf, OpenJournalPayload p) {
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(OpenJournalPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> JournalService.open((ServerPlayer) context.player()));
    }
}
