package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to client: player {@code entityId} started attack {@code combo} of their combo (flowing on from
 * {@code chainedFrom}), so draw their swing in third person. A {@code combo} of {@link #CHARGED} means their charged slash
 * went off (sent to you about yourself: swing into your next attack), {@link #SHOT} that they fired one of Zafkiel's guns.
 */
public record SpiritWeaponSwingSyncPayload(int entityId, int combo, float chainedFrom) implements CustomPacketPayload {
    public static final Type<SpiritWeaponSwingSyncPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "spirit_weapon_swing_sync"));
    public static final StreamCodec<FriendlyByteBuf, SpiritWeaponSwingSyncPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SpiritWeaponSwingSyncPayload decode(FriendlyByteBuf buf) {
            return new SpiritWeaponSwingSyncPayload(buf.readVarInt(), buf.readVarInt(), buf.readFloat());
        }

        @Override
        public void encode(FriendlyByteBuf buf, SpiritWeaponSwingSyncPayload p) {
            buf.writeVarInt(p.entityId);
            buf.writeVarInt(p.combo);
            buf.writeFloat(p.chainedFrom);
        }
    };

    /** The combo number that means "their charged slash went off" (about you: yours did, swing into your next attack). */
    public static final int CHARGED = -1;
    /** The combo number that means "they fired one of Zafkiel's guns" (for their arms' kick in third person). */
    public static final int SHOT = -2;

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(SpiritWeaponSwingSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> SpiritWeaponRemote.onSync(payload));
    }
}
