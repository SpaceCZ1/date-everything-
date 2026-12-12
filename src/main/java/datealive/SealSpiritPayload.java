package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SealSpiritPayload(int targetEntityId) implements CustomPacketPayload {
    public static final Type<SealSpiritPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "seal_spirit"));
    public static final StreamCodec<FriendlyByteBuf, SealSpiritPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, SealSpiritPayload::targetEntityId,
            SealSpiritPayload::new
    );

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(SealSpiritPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player shido = context.player();
            Entity targetEntity = shido.level().getEntity(payload.targetEntityId());

            // FIX: the server used to seal whatever entity id the client sent (even a cow) without any check
            if (targetEntity instanceof LivingEntity targetMob && PayloadChecks.canDate(shido, targetMob)) {
                String problem = DatingAndSealingSystem.sealingProblem(shido, targetMob);
                if (problem != null) {
                    shido.displayClientMessage(net.minecraft.network.chat.Component.literal(problem), true);
                } else {
                    DatingAndSealingSystem.executeSealing(shido, targetMob);
                }
            }
        });
    }
}