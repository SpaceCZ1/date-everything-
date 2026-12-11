package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.Container;

import java.util.List;

public class CrystalRadarItem extends Item {

    public CrystalRadarItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }

        BlockPos playerPos = player.blockPosition();
        double closestDist = Double.MAX_VALUE;
        BlockPos closestCrystal = null;

        // 1. Scan for Dropped Crystals (ItemEntities) in a 96-block radius
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(96.0D));
        for (ItemEntity entity : items) {
            if (entity.getItem().getItem() instanceof SephiraCrystalItem) {
                double dist = entity.distanceToSqr(player);
                if (dist < closestDist) {
                    closestDist = dist;
                    closestCrystal = entity.blockPosition();
                }
            }
        }

        // 2. Ultra-Fast Chunk Scan for Crystals hidden inside Chests/Barrels
        int chunkX = player.chunkPosition().x;
        int chunkZ = player.chunkPosition().z;

        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX + x, chunkZ + z);
                if (chunk != null) {
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        if (be instanceof Container container) {
                            for (int i = 0; i < container.getContainerSize(); i++) {
                                if (container.getItem(i).getItem() instanceof SephiraCrystalItem) {
                                    double dist = be.getBlockPos().distSqr(playerPos);
                                    if (dist < closestDist) {
                                        closestDist = dist;
                                        closestCrystal = be.getBlockPos();
                                    }
                                    break;
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. The nearest spacequake fissure (the loaded ones are indexed: no block search)
        List<BlockPos> fissures = FissureIndex.near(level, playerPos, Reiryoku.RADAR_RANGE);
        BlockPos fissure = fissures.isEmpty() ? null : fissures.get(0);
        int fissureCharge = fissure != null && level.getBlockEntity(fissure) instanceof SpacequakeFissureBlockEntity f ? f.charge() : 0;

        // 4. Output the result to the player
        boolean found = closestCrystal != null || fissure != null;
        String text = Reiryoku.radarText(closestCrystal == null ? -1 : (int) Math.sqrt(closestDist), closestCrystal == null ? "" : getDirection(playerPos, closestCrystal),
                fissure == null ? -1 : (int) Math.sqrt(fissure.distSqr(playerPos)), fissure == null ? "" : getDirection(playerPos, fissure), fissureCharge);
        player.displayClientMessage(Component.literal((found ? "§b" : "§c") + "[AST Radar] " + text), true);
        if (found) level.playSound(null, playerPos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0F, 2.0F);
        else level.playSound(null, playerPos, SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 1.0F, 1.0F);

        // Add a tiny 1-second cooldown so they can't spam it and lag the server
        player.getCooldowns().addCooldown(this, 20);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    private String getDirection(BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX();
        int dz = to.getZ() - from.getZ();

        if (Math.abs(dx) > Math.abs(dz) * 2) return dx > 0 ? "[EAST]" : "[WEST]";
        if (Math.abs(dz) > Math.abs(dx) * 2) return dz > 0 ? "[SOUTH]" : "[NORTH]";

        if (dx > 0 && dz > 0) return "[SOUTH-EAST]";
        if (dx < 0 && dz > 0) return "[SOUTH-WEST]";
        if (dx > 0 && dz < 0) return "[NORTH-EAST]";
        return "[NORTH-WEST]";
    }
}