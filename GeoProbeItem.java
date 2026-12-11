package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The Geo Probe: a seismic sounder. Right-click to hear for the nearest geyser vent within 128 blocks (across the ground, in
 * loaded chunks): which way, how far, how deep, and how hot it is.
 */
public class GeoProbeItem extends Item {
    public static final int RANGE = 128;

    public GeoProbeItem(Properties properties) {
        super(properties);
    }

    /** "NORTH-EAST" and so on, from {@code from} toward {@code to}. */
    public static String direction(BlockPos from, BlockPos to) {
        double dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ();
        if (dx * dx + dz * dz < 4) return "RIGHT HERE";
        String[] names = {"SOUTH", "SOUTH-WEST", "WEST", "NORTH-WEST", "NORTH", "NORTH-EAST", "EAST", "SOUTH-EAST"};
        double angle = Math.toDegrees(Math.atan2(-dx, dz));
        return names[Math.floorMod(Math.round(angle / 45.0), 8)];
    }

    /** What it says about a vent. */
    public static String line(BlockPos from, BlockPos vent, int heat) {
        int dist = (int) Math.round(Math.sqrt(Math.pow(vent.getX() - from.getX(), 2) + Math.pow(vent.getZ() - from.getZ(), 2)));
        int depth = from.getY() - vent.getY();
        String up = depth > 0 ? depth + " blocks down" : depth < 0 ? -depth + " blocks up" : "level with you";
        return "§6[Geo Probe] §fGeyser vent " + dist + " m " + direction(from, vent) + ", " + up + " §7(heat " + heat + "%).";
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            List<BlockPos> near = PowerIndex.near(PowerIndex.GEYSERS, level, sp.blockPosition(), RANGE);
            BlockPos best = null;
            int heat = 0;
            for (BlockPos p : near) {
                if (level.getBlockEntity(p) instanceof GeyserVentBlockEntity v) {
                    best = p;
                    heat = v.heat();
                    break;
                }
            }
            sp.displayClientMessage(Component.literal(best == null ? "§6[Geo Probe] §7No geyser within " + RANGE + " blocks." : line(sp.blockPosition(), best, heat)), false);
            level.playSound(null, sp.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.4F, best == null ? 0.5F : 1.2F);
            sp.getCooldowns().addCooldown(this, 20);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
