package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class ResonanceCoreBlock extends Block {

    public ResonanceCoreBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (level.isClientSide()) return ItemInteractionResult.SUCCESS;

        if (stack.getItem() instanceof SephiraCrystalItem crystalItem) {
            String currentSpirit = player.getData(DateALiveMod.SPIRIT_TYPE);
            String secondarySpirit = player.getData(DateALiveMod.SECONDARY_SPIRIT_TYPE);
            boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
            boolean isInverse = player.getData(DateALiveMod.IS_INVERSE);

            // 1. Validate the Player (Blocks Shido, Vanilla Humans, and Inverse Spirits!). With the Omnipotent Sephira Catalyst bound,
            // a second ritual fills a third slot (Westcott.resonance, docs/37).
            Object slot = Westcott.resonance(currentSpirit, secondarySpirit, player.getData(DateALiveMod.TERTIARY_SPIRIT_TYPE), crystalItem.getSpiritIdentity(),
                    isShido, isInverse, WestcottService.gifts(player));
            if (slot instanceof String refusal) {
                player.displayClientMessage(Component.literal("§c" + refusal), true);
                return ItemInteractionResult.FAIL;
            }

            // 2. Scan the Multiblock Structure
            if (isValidAltar(level, pos, player)) {
                player.displayClientMessage(Component.literal("§d[System] Altar accepted. Resonance Trial starting!"), true);
                level.playSound(null, pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.0F, 0.5F);

                // Trigger the 3-minute AST survival wave!
                ResonanceRitualEvents.startRitual((ServerLevel) level, pos, player, crystalItem.getSpiritIdentity());

                if (!player.isCreative()) stack.shrink(1);
                return ItemInteractionResult.SUCCESS;
            } else {
                player.displayClientMessage(Component.literal("§cThe Resonance Altar is incomplete or misaligned!"), true);
                player.displayClientMessage(Component.literal("§7Try the Cross (+) shape: 4 blocks straight North, South, East, West."), false);
                level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0F, 1.0F);
                return ItemInteractionResult.FAIL;
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private boolean isValidAltar(Level level, BlockPos center, Player player) {
        // Accept the Cross Shape (Exactly like the screenshot: 4 blocks out in cardinal directions)
        int[][] crossCorners = { {4, 0}, {-4, 0}, {0, 4}, {0, -4} };

        // Also accept the Diagonal Shape (3 blocks out diagonally)
        int[][] diagonalCorners = { {3, 3}, {3, -3}, {-3, 3}, {-3, -3} };

        if (checkPillars(level, center, crossCorners)) return true;
        if (checkPillars(level, center, diagonalCorners)) return true;

        // Visual Feedback: Spawns angry particles where the pillars SHOULD be!
        if (level instanceof ServerLevel serverLevel) {
            for (int[] offset : crossCorners) {
                serverLevel.sendParticles(ParticleTypes.ANGRY_VILLAGER, center.getX() + offset[0] + 0.5, center.getY() + 1.5, center.getZ() + offset[1] + 0.5, 3, 0.2, 0.2, 0.2, 0);
            }
        }
        return false;
    }

    private boolean checkPillars(Level level, BlockPos center, int[][] corners) {
        for (int[] offset : corners) {
            int dx = offset[0];
            int dz = offset[1];
            boolean pillarFound = false;

            // Highly Forgiving: Allows pillars to be 1 block lower, exactly level, or 1 block higher than the core
            for (int yOffset = -1; yOffset <= 1; yOffset++) {
                if (level.getBlockState(center.offset(dx, yOffset, dz)).getBlock() == DateALiveMod.SPIRIT_ORE.get() &&
                        level.getBlockState(center.offset(dx, yOffset + 1, dz)).getBlock() == DateALiveMod.SPIRIT_ORE.get() &&
                        level.getBlockState(center.offset(dx, yOffset + 2, dz)).getBlock() == Blocks.CRYING_OBSIDIAN) {
                    pillarFound = true;
                    break;
                }
            }
            if (!pillarFound) return false;
        }
        return true;
    }
}