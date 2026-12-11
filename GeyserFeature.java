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

import java.util.List;

/**
 * Geysers, deep underground: a cluster of 2 to 5 vents (Power.cluster) a few blocks apart, each in a small steaming hollow with
 * basalt and magma around it, and lithium deposits in the walls. Placed by data/datealive/neoforge/biome_modifier/geysers.json
 * in the overworld, once per chunk at most (config [power.geysers] rarity), between minY and maxY, well under the surface; only
 * stone, deepslate, dirt and gravel are dug out. Gamerule geysers false: none in new chunks.
 */
public class GeyserFeature extends Feature<NoneFeatureConfiguration> {
    public GeyserFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        Power.GeyserRules r = DateALiveConfig.geyserRules();
        RandomSource random = ctx.random();
        if (!level.getLevel().getGameRules().getBoolean(DateALiveMod.GEYSERS_RULE)) return false;
        if (!r.generate() || r.rarity() <= 0 || random.nextInt(r.rarity()) != 0) return false;
        BlockPos o = ctx.origin();
        int lo = Math.min(r.minY(), r.maxY()), hi = Math.max(r.minY(), r.maxY());
        int y = lo + random.nextInt(Math.max(1, hi - lo + 1));
        List<int[]> offsets = Power.cluster(random.nextLong(), r);
        List<BlockPos> vents = new java.util.ArrayList<>();
        for (int[] v : offsets) {
            BlockPos at = new BlockPos(o.getX() + v[0], y + v[1], o.getZ() + v[2]);
            int surface = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, at.getX(), at.getZ());
            if (at.getY() > surface - 8 || at.getY() <= level.getMinBuildHeight() + 4 || !diggable(level.getBlockState(at.below()))) continue;
            vents.add(at);
        }
        if (vents.isEmpty()) return false;
        // all the hollows first, then the floors, the vents and the lithium (so one vent's floor or lithium never fills another's hollow)
        for (BlockPos at : vents) hollow(level, at);
        for (BlockPos at : vents) floor(level, at, random);
        for (BlockPos at : vents) {
            level.setBlock(at.below(), Blocks.MAGMA_BLOCK.defaultBlockState(), 2);
            level.setBlock(at, DateALiveMod.GEYSER_VENT.get().defaultBlockState(), 2);
        }
        for (BlockPos at : vents) lithium(level, at, random, r);
        return true;
    }

    /** Ground that may be dug out. */
    static boolean diggable(BlockState s) {
        return s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.DIRT) || s.is(Blocks.GRAVEL) || s.is(Blocks.TUFF);
    }

    /** A vent's hollow: 5 wide, 4 high above the vent, rounded. */
    static void hollow(WorldGenLevel level, BlockPos at) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 0; dy <= 3; dy++) {
                    if (dx * dx + dz * dz + (dy - 1) * (dy - 1) > 6) continue;
                    BlockPos p = at.offset(dx, dy, dz);
                    BlockState s = level.getBlockState(p);
                    if (diggable(s) && level.getFluidState(p).isEmpty()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    /** Its floor: basalt, magma here and there. */
    static void floor(WorldGenLevel level, BlockPos at, RandomSource random) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos p = at.offset(dx, -1, dz);
                if (!diggable(level.getBlockState(p))) continue;
                level.setBlock(p, random.nextInt(4) == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.BASALT.defaultBlockState(), 2);
            }
        }
    }

    /** Lithium in the walls round it. */
    static void lithium(WorldGenLevel level, BlockPos at, RandomSource random, Power.GeyserRules r) {
        int lithium = random.nextInt(Math.max(0, r.lithium()) + 1);
        for (int i = 0, tries = 0; i < lithium && tries < 40; tries++) {
            BlockPos p = at.offset(random.nextInt(7) - 3, random.nextInt(5) - 1, random.nextInt(7) - 3);
            if (!diggable(level.getBlockState(p))) continue;
            boolean wall = false;
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) if (level.getBlockState(p.relative(d)).isAir()) wall = true;
            if (!wall) continue;
            level.setBlock(p, DateALiveMod.LITHIUM_DEPOSIT.get().defaultBlockState(), 2);
            i++;
        }
    }
}
