package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import java.util.UUID;

public record DateResponsePayload(boolean accepted, String shidoUuid) implements CustomPacketPayload {
    public static final Type<DateResponsePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "date_response"));
    public static final StreamCodec<FriendlyByteBuf, DateResponsePayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, DateResponsePayload::accepted, ByteBufCodecs.STRING_UTF8, DateResponsePayload::shidoUuid, DateResponsePayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(DateResponsePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player spirit = context.player();

            // FIX: only answer a date request that was really made to you (ProcessGiftPayload records it), and only once.
            // Before, anybody could send "accepted" for any UUID at any time.
            long now = spirit.level().getGameTime();
            if (!payload.shidoUuid().equals(spirit.getPersistentData().getString("pending_date_from"))
                    || now - spirit.getPersistentData().getLong("pending_date_time") > 6000L) return;
            spirit.getPersistentData().remove("pending_date_from");

            // Log the timestamp to trigger the daily cooldown regardless of their answer
            spirit.setData(DateALiveMod.LAST_DATE_TIME, spirit.level().getGameTime());

            Player shido = spirit.level().getServer().getPlayerList().getPlayer(UUID.fromString(payload.shidoUuid()));
            if (shido != null) {
                if (payload.accepted()) {
                    spirit.getPersistentData().putInt("spirit_affection", 100);
                    shido.sendSystemMessage(Component.literal("§d" + spirit.getName().getString() + " accepted your gift! She is ready to be sealed. (Right-click empty handed)"));
                    spirit.sendSystemMessage(Component.literal("§dYou accepted the date! Your Reiryoku is unstable..."));

                    if (spirit.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                        serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, spirit.getX(), spirit.getY() + 2.0, spirit.getZ(), 10, 0.5, 0.5, 0.5, 0);
                    }
                } else {
                    shido.sendSystemMessage(Component.literal("§c" + spirit.getName().getString() + " declined your gift..."));
                    spirit.sendSystemMessage(Component.literal("§cYou declined the date."));
                }
            }
        });
    }
}