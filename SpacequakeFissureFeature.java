package datealive;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * World generation: now and then a chunk gets a spacequake fissure on its surface, set in a small scorched scar so it stands out
 * (config [fissures] generate and rarity: one in that many chunks). Placed in the overworld by the biome modifier
 * data/datealive/neoforge/biome_modifier/spacequake_fissures.json, once per chunk at a random spot on the ground (heightmap
 * OCEAN_FLOOR_WG: the top solid block, under any plants or snow), after the trees and plants (step top_layer_modification).
 */
public class SpacequakeFissureFeature extends Feature<NoneFeatureConfiguration> {
    public SpacequakeFissureFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        Reiryoku.FissureRules r = DateALiveConfig.reiryokuRules().fissures();
        RandomSource random = ctx.random();
        if (!r.generate() || r.rarity() <= 0 || random.nextInt(r.rarity()) != 0) return false;
        WorldGenLevel level = ctx.level();
        BlockPos top = ctx.origin(), ground = top.below();
        BlockState g = level.getBlockState(ground);
        if (!suitable(level, top, ground, g)) return false;
        level.setBlock(ground, DateALiveMod.SPACEQUAKE_FISSURE.get().defaultBlockState(), 2);
        if (level.getBlockState(top).is(BlockTags.REPLACEABLE)) level.setBlock(top, Blocks.AIR.defaultBlockState(), 2);    // grass, snow
        // the scar: scorched ground around it, thinning out
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) continue;
                double d = Math.sqrt(dx * dx + dz * dz);
                if (random.nextDouble() > (d < 1.5 ? 0.85 : 0.45)) continue;
                int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, ground.getX() + dx, ground.getZ() + dz) - 1;
                BlockPos at = new BlockPos(ground.getX() + dx, y, ground.getZ() + dz);
                if (Math.abs(y - ground.getY()) > 2 || !scorchable(level.getBlockState(at))) continue;
                int roll = random.nextInt(10);
                BlockState scorched = roll < 4 ? Blocks.COARSE_DIRT.defaultBlockState() : roll < 7 ? Blocks.BLACKSTONE.defaultBlockState()
                        : roll < 9 ? Blocks.TUFF.defaultBlockState() : Blocks.CRYING_OBSIDIAN.defaultBlockState();
                level.setBlock(at, scorched, 2);
                if (level.getBlockState(at.above()).is(BlockTags.REPLACEABLE)) level.setBlock(at.above(), Blocks.AIR.defaultBlockState(), 2);
            }
        }
        return true;
    }

    /** Dry, solid, natural ground: not water, ice, leaves or a tree. */
    static boolean suitable(WorldGenLevel level, BlockPos top, BlockPos ground, BlockState g) {
        if (!level.getFluidState(top).isEmpty() || !g.getFluidState().isEmpty()) return false;
        if (g.is(BlockTags.LEAVES) || g.is(BlockTags.LOGS) || g.is(BlockTags.ICE) || g.is(Blocks.BEDROCK)) return false;
        return scorchable(g);
    }

    static boolean scorchable(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(Blocks.GRAVEL) || s.is(BlockTags.TERRACOTTA)
                || s.is(Blocks.SNOW_BLOCK);
    }
}
