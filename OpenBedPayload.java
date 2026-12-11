package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Server -> client: open (or refresh) the Spirit Bed window.
 *
 * @param spirit     who lives here ("" for nobody); spiritName: her name
 * @param candidates "uuid|name" of the owner's sealed spirits who could move in
 * @param jobs       her job lines ("JOB|Label|status|off")
 * @param canSendHome she lives here but is out with you
 */
public record OpenBedPayload(BlockPos pos, String spirit, String spiritName, int radius, List<String> candidates, List<String> jobs,
                             boolean canSendHome) implements CustomPacketPayload {
    public static final Type<OpenBedPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "open_bed"));
    public static final int MAX_CANDIDATES = 32;

    public static final StreamCodec<FriendlyByteBuf, OpenBedPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public OpenBedPayload decode(FriendlyByteBuf buf) {
            BlockPos pos = buf.readBlockPos();
            String spirit = buf.readUtf(64), name = buf.readUtf(64);
            int radius = buf.readInt();
            List<String> candidates = list(buf, MAX_CANDIDATES, 120);
            List<String> jobs = list(buf, SpiritJobs.JOBS_PER_SPIRIT, 200);
            return new OpenBedPayload(pos, spirit, name, radius, candidates, jobs, buf.readBoolean());
        }

        @Override
        public void encode(FriendlyByteBuf buf, OpenBedPayload p) {
            buf.writeBlockPos(p.pos());
            buf.writeUtf(Fraxinus.clip(p.spirit(), 64), 64);
            buf.writeUtf(Fraxinus.clip(p.spiritName(), 64), 64);
            buf.writeInt(p.radius());
            write(buf, p.candidates(), MAX_CANDIDATES, 120);
            write(buf, p.jobs(), SpiritJobs.JOBS_PER_SPIRIT, 200);
            buf.writeBoolean(p.canSendHome());
        }
    };

    static List<String> list(FriendlyByteBuf buf, int max, int len) {
        int n = buf.readInt();
        if (n < 0 || n > max) throw new IllegalStateException("bad list size " + n);
        List<String> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) out.add(buf.readUtf(len));
        return List.copyOf(out);
    }

    static void write(FriendlyByteBuf buf, List<String> list, int max, int len) {
        int n = Math.min(max, list.size());
        buf.writeInt(n);
        for (int i = 0; i < n; i++) buf.writeUtf(Fraxinus.clip(list.get(i), len), len);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(final OpenBedPayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> BedClient.open(payload));
    }
}
