package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client -> server: a Prototype Workshop button. TEST: a research test of {@code part} (a Prototypes.Part's number) with the
 * guess in {@code text} (its elements' numbers, "0123"); BUILD: build the design in {@code text} (Prototypes.Design.format).
 * Only from that Workshop's own open window; the server checks everything again.
 */
public record WorkshopActionPayload(BlockPos pos, int action, int part, String text) implements CustomPacketPayload {
    public static final int TEST = 0, BUILD = 1;
    public static final Type<WorkshopActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "workshop_action"));

    public static final StreamCodec<io.netty.buffer.ByteBuf, WorkshopActionPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, WorkshopActionPayload::pos,
            ByteBufCodecs.INT, WorkshopActionPayload::action,
            ByteBufCodecs.INT, WorkshopActionPayload::part,
            ByteBufCodecs.stringUtf8(256), WorkshopActionPayload::text,
            WorkshopActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** A guess as text ("0123"), or null when it isn't one. */
    public static int[] guess(String text) {
        if (text == null || text.isEmpty() || text.length() > 6) return null;
        int[] g = new int[text.length()];
        for (int i = 0; i < g.length; i++) {
            int e = text.charAt(i) - '0';
            if (e < 0 || e >= Prototypes.ELEMENTS.length) return null;
            g[i] = e;
        }
        return g;
    }

    public static String text(int[] guess) {
        StringBuilder sb = new StringBuilder();
        for (int e : guess) sb.append(e);
        return sb.toString();
    }

    public static void handle(WorkshopActionPayload payload, net.neoforged.neoforge.network.handling.IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!(player.containerMenu instanceof WorkshopMenu menu) || !menu.getBlockEntity().getBlockPos().equals(payload.pos())) return;
            if (!(player.level().getBlockEntity(payload.pos()) instanceof WorkshopControllerBlockEntity be)) return;
            switch (payload.action()) {
                case TEST -> {
                    Prototypes.Part[] parts = Prototypes.Part.values();
                    int[] g = guess(payload.text());
                    if (payload.part() >= 0 && payload.part() < parts.length && g != null) be.test(player, parts[payload.part()], g);
                }
                case BUILD -> {
                    Prototypes.Design d = Prototypes.Design.parse(payload.text());
                    if (d != null) be.build(player, d);
                }
                default -> { }
            }
        });
    }
}
