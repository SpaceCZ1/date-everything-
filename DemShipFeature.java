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
 * World generation: now and then a chunk gets a crashed DEM ship (config [ships] generate and rarity; gamerule demShips).
 * The ship (ShipLayout, from a seed: its length, turned one of four ways) comes down in the chunk's middle, so it never reaches
 * past the chunks next to it, on dry, fairly level ground. Its core and crates set themselves up when they first tick.
 * Placed by data/datealive/neoforge/biome_modifier/dem_ships.json, after the trees (step top_layer_modification).
 */
public class DemShipFeature extends Feature<NoneFeatureConfiguration> {
    /** The most the ground may rise or fall under a ship. */
    static final int MAX_SLOPE = 5;

    public DemShipFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        Salvage.ShipRules r = DateALiveConfig.shipRules();
        RandomSource random = ctx.random();
        if (!r.generate() || r.rarity() <= 0 || random.nextInt(r.rarity()) != 0) return false;
        WorldGenLevel level = ctx.level();
        if (!level.getLevel().getGameRules().getBoolean(DateALiveMod.DEM_SHIPS_RULE)) return false;
        int cx = (ctx.origin().getX() & ~15) + 8, cz = (ctx.origin().getZ() & ~15) + 8;
        int length = r.length(random.nextInt()), quarters = random.nextInt(4);
        ShipLayout.Ship ship = ShipLayout.build(random.nextLong(), length, r.crates());
        int y = ground(level, cx, cz, ship.length() / 2 + 1, quarters);
        if (y == Integer.MIN_VALUE) return false;
        BlockPos origin = new BlockPos(cx, y, cz);
        for (ShipLayout.Voxel v : ship.voxels()) {
            int[] t = ShipLayout.turn(v.x(), v.z(), quarters);
            BlockPos at = origin.offset(t[0], v.y(), t[1]);
            switch (v.kind()) {
                case DEBRIS -> {
                    int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, at.getX(), at.getZ());
                    BlockPos on = new BlockPos(at.getX(), top, at.getZ());
                    if (Math.abs(top - y) <= 3 && level.getBlockState(on.below()).isSolid() && level.getFluidState(on).isEmpty()) {
                        level.setBlock(on, (random.nextBoolean() ? DateALiveMod.DEM_HULL : DateALiveMod.DEM_HULL_DARK).get().defaultBlockState(), 2);
                    }
                }
                case SCORCH -> {
                    int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, at.getX(), at.getZ()) - 1;
                    BlockPos on = new BlockPos(at.getX(), top, at.getZ());
                    if (Math.abs(top - (y - 1)) <= 3 && SpacequakeFissureFeature.scorchable(level.getBlockState(on))) {
                        level.setBlock(on, random.nextInt(3) == 0 ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState(), 2);
                        if (level.getBlockState(on.above()).is(BlockTags.REPLACEABLE)) level.setBlock(on.above(), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
                default -> level.setBlock(at, state(v.kind()), 2);
            }
        }
        return true;
    }

    /** The block for a part of the hull. */
    static BlockState state(ShipLayout.Kind k) {
        return switch (k) {
            case HULL -> DateALiveMod.DEM_HULL.get().defaultBlockState();
            case HULL_DARK -> DateALiveMod.DEM_HULL_DARK.get().defaultBlockState();
            case LIGHT -> DateALiveMod.DEM_HULL_LIGHT.get().defaultBlockState();
            case GLASS -> Blocks.TINTED_GLASS.defaultBlockState();
            case FLOOR -> DateALiveMod.DEM_DECK.get().defaultBlockState();
            case CORE -> DateALiveMod.SHIP_CORE.get().defaultBlockState();
            case CRATE -> DateALiveMod.CARGO_CRATE.get().defaultBlockState();
            default -> Blocks.AIR.defaultBlockState();
        };
    }

    /**
     * Where the ship comes down: the height of the first air above the ground at the chunk's middle, if the ground under its
     * whole length is dry, natural and within MAX_SLOPE; MIN_VALUE if it isn't.
     */
    static int ground(WorldGenLevel level, int cx, int cz, int half, int quarters) {
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE, mid = Integer.MIN_VALUE;
        for (int x = -half; x <= half; x += Math.max(1, half / 3)) {
            for (int z = -4; z <= 4; z += 4) {
                int[] t = ShipLayout.turn(x, z, quarters);
                int h = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, cx + t[0], cz + t[1]);
                BlockPos top = new BlockPos(cx + t[0], h, cz + t[1]);
                if (!level.getFluidState(top).isEmpty() || !level.getFluidState(top.below()).isEmpty()) return Integer.MIN_VALUE;
                BlockState g = level.getBlockState(top.below());
                if (g.is(BlockTags.LEAVES) || g.is(BlockTags.LOGS) || g.is(BlockTags.ICE)) return Integer.MIN_VALUE;
                lo = Math.min(lo, h);
                hi = Math.max(hi, h);
                if (x == 0 && z == 0) mid = h;
            }
        }
        if (hi - lo > MAX_SLOPE) return Integer.MIN_VALUE;
        return mid == Integer.MIN_VALUE ? (lo + hi) / 2 : mid;
    }
}
