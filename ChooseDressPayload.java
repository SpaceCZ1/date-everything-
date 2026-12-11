package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server: the player picked astral dress design {@code style} for the spirit they are. It's kept (per spirit), and
 * if they're transformed their dress changes at once (SpiritFormEvents keeps the worn pieces showing the picked design).
 */
public record ChooseDressPayload(int style) implements CustomPacketPayload {
    public static final Type<ChooseDressPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "choose_dress"));

    public static final StreamCodec<FriendlyByteBuf, ChooseDressPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, ChooseDressPayload>() {
        @Override
        public ChooseDressPayload decode(FriendlyByteBuf buf) {
            return new ChooseDressPayload(buf.readVarInt());
        }

        @Override
        public void encode(FriendlyByteBuf buf, ChooseDressPayload p) {
            buf.writeVarInt(p.style());
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(ChooseDressPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            String spirit = player.getData(DateALiveMod.SPIRIT_TYPE);
            int style = payload.style();
            if (!AstralDresses.designed(spirit) || style < 0 || style >= AstralDresses.STYLES) return;
            player.setData(DateALiveMod.DRESS_STYLES, AstralDresses.choose(player.getData(DateALiveMod.DRESS_STYLES), spirit, style));
            if (player.getData(DateALiveMod.IS_TRANSFORMED)) {
                SpiritFormEvents.dressUp(player, spirit);
                player.serverLevel().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.4, 0.8, 0.4, 0.04);
                player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.3F);
            }
            player.displayClientMessage(Component.literal((AstralDresses.kind(spirit).equals("Demon Dress") ? "§5" : "§d") + AstralDresses.kind(spirit) + ": " + AstralDresses.name(spirit, style)), true);
        });
    }
}
