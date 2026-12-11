package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server, from the Wizard Tree and the quick wheel: learn a technique ({@code what}: its name), buy an upgrade rank
 * ({@code what}: a Wizards.Branch), open the CR-Unit Loadout, or resign (WizardProgress.LEARN, UPGRADE, OPEN_LOADOUT, RESIGN).
 * The server checks everything again.
 */
public record WizardActionPayload(int action, String what) implements CustomPacketPayload {
    public static final Type<WizardActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "wizard_action"));

    public static final StreamCodec<FriendlyByteBuf, WizardActionPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, WizardActionPayload>() {
        @Override
        public WizardActionPayload decode(FriendlyByteBuf buf) {
            return new WizardActionPayload(buf.readVarInt(), buf.readUtf(64));
        }

        @Override
        public void encode(FriendlyByteBuf buf, WizardActionPayload p) {
            buf.writeVarInt(p.action());
            buf.writeUtf(p.what(), 64);
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(WizardActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) WizardProgress.act(player, payload.action(), payload.what());
        });
    }
}
