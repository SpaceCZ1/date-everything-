package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Client -> server: a Zero-G Foundry button (docs/33). MAKE: make part {@code index} (a CustomSuit.Part); BUILD: build piece
 * {@code index} (a CustomSuit.Piece) to the design in {@code text} (CustomSuit.Design.format); RESTYLE: put the look in
 * {@code text} (CustomSuit.Look.format) on the custom pieces she's wearing; IMPLANT: make implant {@code index} (of Implants.Implant.foundry(),
 * docs/34). Only from that Foundry's own open window; the
 * server checks everything again. It carries only the design: no settings, nothing secret.
 */
public record FoundryActionPayload(BlockPos pos, int action, int index, String text) implements CustomPacketPayload {
    public static final int MAKE = 0, BUILD = 1, RESTYLE = 2, IMPLANT = 3;
    public static final Type<FoundryActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "foundry_action"));

    public static final StreamCodec<io.netty.buffer.ByteBuf, FoundryActionPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, FoundryActionPayload::pos,
            ByteBufCodecs.INT, FoundryActionPayload::action,
            ByteBufCodecs.INT, FoundryActionPayload::index,
            ByteBufCodecs.stringUtf8(128), FoundryActionPayload::text,
            FoundryActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** What the server does with it: its answer for her action bar (null: nothing to say). */
    public static String act(ServerPlayer player, FoundryBlockEntity be, int action, int index, String text) {
        switch (action) {
            case MAKE -> {
                CustomSuit.Part part = CustomSuit.Part.of(index);
                if (part == null) return null;
                String why = be.make(player, part);
                return why != null ? "§c" + why : "§bMaking " + part.title + "...";
            }
            case BUILD -> {
                CustomSuit.Piece piece = CustomSuit.Piece.of(index);
                CustomSuit.Design d = CustomSuit.Design.parse(text);
                if (piece == null || d == null) return null;
                String why = be.build(player, piece, d);
                return why != null ? "§c" + why : "§6Building your " + piece.title + "...";
            }
            case RESTYLE -> {
                if (!be.allowed()) return "§c" + CustomSuit.Status.NOT_IN_ORBIT.text;
                int n = be.restyle(player, CustomSuit.Look.parse(text));
                return n == 0 ? "§7Nothing to restyle: wear your custom pieces first (or they already look like this)."
                        : "§bRestyled " + n + (n == 1 ? " piece." : " pieces.");
            }
            case IMPLANT -> {
                List<Implants.Implant> made = Implants.Implant.foundry();
                if (index < 0 || index >= made.size()) return null;
                Implants.Implant i = made.get(index);
                String why = be.makeImplant(player, i);
                return why != null ? "§c" + why : "§bMaking " + i.title + "...";
            }
            default -> {
                return null;
            }
        }
    }

    public static void handle(FoundryActionPayload payload, net.neoforged.neoforge.network.handling.IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!(player.containerMenu instanceof FoundryMenu menu) || !menu.be.getBlockPos().equals(payload.pos())) return;
            if (!(player.level().getBlockEntity(payload.pos()) instanceof FoundryBlockEntity be) || be != menu.be) return;
            String said = act(player, be, payload.action(), payload.index(), payload.text());
            if (said != null) player.displayClientMessage(Component.literal(said), true);
        });
    }
}
