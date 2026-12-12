package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server: from the Spirit Tree screen, learn a skill ({@code learn}: {@code what} is the skill) or buy a rank of an
 * upgrade ({@code what} is a Progression.Branch name) in the tree of {@code spirit}. The server checks everything again: that
 * it's one of her powers, her level, her points.
 */
public record SpiritTreeActionPayload(String spirit, boolean learn, String what) implements CustomPacketPayload {
    public static final Type<SpiritTreeActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "spirit_tree_action"));

    public static final StreamCodec<FriendlyByteBuf, SpiritTreeActionPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, SpiritTreeActionPayload>() {
        @Override
        public SpiritTreeActionPayload decode(FriendlyByteBuf buf) {
            return new SpiritTreeActionPayload(buf.readUtf(32), buf.readBoolean(), buf.readUtf(64));
        }

        @Override
        public void encode(FriendlyByteBuf buf, SpiritTreeActionPayload p) {
            buf.writeUtf(p.spirit(), 32);
            buf.writeBoolean(p.learn());
            buf.writeUtf(p.what(), 64);
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(SpiritTreeActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) SpiritProgress.act(player, payload.spirit(), payload.learn(), payload.what());
        });
    }
}
