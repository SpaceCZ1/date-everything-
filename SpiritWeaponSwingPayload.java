package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: "I started attack {@code combo} of my combo with my heavy spirit weapon, flowing on from where the last
 * one was ({@code chainedFrom})". The server tells everyone who can see you ({@link SpiritWeaponSwingSyncPayload}), so they
 * see the swing in third person. Only the look of it: hits are the game's own attacks.
 */
public record SpiritWeaponSwingPayload(int combo, float chainedFrom) implements CustomPacketPayload {
    public static final Type<SpiritWeaponSwingPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "spirit_weapon_swing"));
    public static final StreamCodec<FriendlyByteBuf, SpiritWeaponSwingPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SpiritWeaponSwingPayload decode(FriendlyByteBuf buf) {
            return new SpiritWeaponSwingPayload(buf.readVarInt(), buf.readFloat());
        }

        @Override
        public void encode(FriendlyByteBuf buf, SpiritWeaponSwingPayload p) {
            buf.writeVarInt(p.combo);
            buf.writeFloat(p.chainedFrom);
        }
    };

    /** A player's swings are passed on at most this often (ticks): an attack takes far longer, so this only stops floods. */
    static final int MIN_GAP_TICKS = 4;
    static final String LAST_RELAY = "datealive_last_swing_relay";

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(SpiritWeaponSwingPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) relay(player, payload);
        });
    }

    /** Passes a swing on to everyone who can see the player, if they hold a heavy weapon and aren't sending too many. */
    static void relay(ServerPlayer player, SpiritWeaponSwingPayload payload) {
        if (SpiritWeapons.melee(player.getMainHandItem()) == null) return;
        long now = player.level().getGameTime(), last = player.getPersistentData().getLong(LAST_RELAY);
        if (now >= last && now - last < MIN_GAP_TICKS) return;
        player.getPersistentData().putLong(LAST_RELAY, now);
        int combo = Math.floorMod(payload.combo, SpiritWeaponStyle.COMBO);
        float chained = Float.isFinite(payload.chainedFrom) ? Math.max(0, Math.min(0.999F, payload.chainedFrom)) : 0;
        PacketDistributor.sendToPlayersTrackingEntity(player, new SpiritWeaponSwingSyncPayload(player.getId(), combo, chained));
        // Raphael's lance: this thrust's spiral of wind goes as the blow lands
        if (SpiritWeapons.melee(player.getMainHandItem()) == SpiritWeaponStyle.LANCE) RaphaelLance.thrust(player, combo);
    }
}
