package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server -> client: what the DEM stars widget shows. Threat and stars are 0 when they're hidden; {@code display} is
 * DemThreat.Display's ordinal; {@code raid} 0 none, 1 a strike team inbound ({@code seconds} to go), 2 a raid on ({@code left}
 * units, the core at {@code core} percent, -1 for none); {@code flash} a star was just gained. Only game numbers.
 */
public record DemThreatPayload(int threat, int stars, int display, int raid, int seconds, int left, int core, boolean flash) implements CustomPacketPayload {
    public static final Type<DemThreatPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "dem_threat"));

    public static final StreamCodec<FriendlyByteBuf, DemThreatPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, DemThreatPayload>() {
        @Override
        public DemThreatPayload decode(FriendlyByteBuf buf) {
            return new DemThreatPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt() - 1, buf.readBoolean());
        }

        @Override
        public void encode(FriendlyByteBuf buf, DemThreatPayload p) {
            buf.writeVarInt(Math.max(0, p.threat()));
            buf.writeVarInt(Math.max(0, p.stars()));
            buf.writeVarInt(Math.max(0, p.display()));
            buf.writeVarInt(Math.max(0, p.raid()));
            buf.writeVarInt(Math.max(0, p.seconds()));
            buf.writeVarInt(Math.max(0, p.left()));
            buf.writeVarInt(Math.max(0, p.core() + 1));
            buf.writeBoolean(p.flash());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(DemThreatPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> DemThreatHud.shown = payload);
    }
}
