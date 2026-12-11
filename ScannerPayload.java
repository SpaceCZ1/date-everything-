package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server -> client, every second while a Wizard's Reiryoku Scanner runs: what it picks up, nearest first, as four numbers
 * each (Wizards.Signal, then where it is from her: dx, dy, dz in blocks). Empty once when it stops. Never more than MAX.
 */
public record ScannerPayload(int[] data) implements CustomPacketPayload {
    public static final int MAX = 16;
    public static final Type<ScannerPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "scanner"));

    public static final StreamCodec<FriendlyByteBuf, ScannerPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, ScannerPayload>() {
        @Override
        public ScannerPayload decode(FriendlyByteBuf buf) {
            return new ScannerPayload(buf.readVarIntArray(MAX * 4));
        }

        @Override
        public void encode(FriendlyByteBuf buf, ScannerPayload p) {
            int n = Math.min(p.data().length, MAX * 4) / 4 * 4;
            int[] out = new int[n];
            System.arraycopy(p.data(), 0, out, 0, n);
            buf.writeVarIntArray(out);
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(ScannerPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> WizardHud.scanned(payload.data()));
    }
}
