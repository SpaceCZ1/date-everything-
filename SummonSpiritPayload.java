package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** Client -> server: "Summon" was pressed in the Spirit Journal. The server checks she is sealed to this player. */
public record SummonSpiritPayload(String spiritUuid) implements CustomPacketPayload {
    public static final Type<SummonSpiritPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "summon_spirit"));

    public static final StreamCodec<FriendlyByteBuf, SummonSpiritPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, SummonSpiritPayload>() {
        @Override
        public SummonSpiritPayload decode(FriendlyByteBuf buf) {
            return new SummonSpiritPayload(buf.readUtf(64));
        }

        @Override
        public void encode(FriendlyByteBuf buf, SummonSpiritPayload p) {
            buf.writeUtf(p.spiritUuid(), 64);
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(SummonSpiritPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            UUID id;
            try {
                id = UUID.fromString(payload.spiritUuid());
            } catch (IllegalArgumentException bad) {
                return;
            }
            SummonService.summon((ServerPlayer) context.player(), id);
        });
    }
}
