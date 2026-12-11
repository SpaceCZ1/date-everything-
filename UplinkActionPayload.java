package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client -> server: an Uplink Dish button (docs/35). SCAN: scan around the dish (the map comes back as UplinkScanPayload);
 * STRIKE: an orbital strike {@code dx}, {@code dz} blocks from the dish. Only from that dish's own open window; the server
 * checks everything again (reach, power, cooldown, the gamerule). It carries only those numbers.
 */
public record UplinkActionPayload(BlockPos pos, int action, int dx, int dz) implements CustomPacketPayload {
    public static final int SCAN = 0, STRIKE = 1;
    public static final Type<UplinkActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "uplink_action"));

    public static final StreamCodec<io.netty.buffer.ByteBuf, UplinkActionPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, UplinkActionPayload::pos,
            ByteBufCodecs.INT, UplinkActionPayload::action,
            ByteBufCodecs.INT, UplinkActionPayload::dx,
            ByteBufCodecs.INT, UplinkActionPayload::dz,
            UplinkActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** What the server does with it: its answer for her action bar (null: nothing to say). */
    public static String act(ServerPlayer player, UplinkDishBlockEntity be, int action, int dx, int dz) {
        switch (action) {
            case SCAN -> {
                String why = be.scan(player);
                return why != null ? "§c" + why : "§bScan complete.";
            }
            case STRIKE -> {
                String why = be.strike(player, dx, dz);
                return why != null ? "§c" + why : "§c⚠ §6Orbital strike away: it lands in " + Math.max(0, (UplinkDishBlockEntity.rules().strikeWarningTicks() + 19) / 20) + "s.";
            }
            default -> {
                return null;
            }
        }
    }

    public static void handle(UplinkActionPayload payload, net.neoforged.neoforge.network.handling.IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!(player.containerMenu instanceof UplinkMenu menu) || !menu.be.getBlockPos().equals(payload.pos())) return;
            if (!(player.level().getBlockEntity(payload.pos()) instanceof UplinkDishBlockEntity be) || be != menu.be) return;
            String said = act(player, be, payload.action(), payload.dx(), payload.dz());
            if (said != null) player.displayClientMessage(Component.literal(said), true);
        });
    }
}
