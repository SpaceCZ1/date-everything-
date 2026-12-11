package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** Client -> server (Spirit Journal): switch one of her jobs on or off. */
public record JobTogglePayload(String spirit, String job) implements CustomPacketPayload {
    public static final Type<JobTogglePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "job_toggle"));
    public static final StreamCodec<FriendlyByteBuf, JobTogglePayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public JobTogglePayload decode(FriendlyByteBuf buf) {
            return new JobTogglePayload(buf.readUtf(64), buf.readUtf(32));
        }

        @Override
        public void encode(FriendlyByteBuf buf, JobTogglePayload p) {
            buf.writeUtf(Fraxinus.clip(p.spirit(), 64), 64);
            buf.writeUtf(Fraxinus.clip(p.job(), 32), 32);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(final JobTogglePayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            try {
                SpiritHome.toggleJob(player, UUID.fromString(payload.spirit()), payload.job());
            } catch (IllegalArgumentException ignored) {
                // not a UUID: ignore
            }
        });
    }
}
