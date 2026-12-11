package datealive;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The Moon's land (docs/36), from Moon's numbers: pale regolith over rock, dark maria, impact craters, bedrock at the bottom; no
 * ores and no metals. On it, crashed DEM ships (their cores and crates set themselves up when they first tick, as on Earth), and
 * in one giant crater, DEM's Hidden Lunar Ark. Its seed is the world's (through the RandomState), so each world has its own Moon.
 */
public class LunarSurfaceGenerator extends ChunkGenerator {
    public static final MapCodec<LunarSurfaceGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource)).apply(i, LunarSurfaceGenerator::new));
    static final ResourceLocation SEED = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "lunar_surface");

    public LunarSurfaceGenerator(BiomeSource biomes) {
        super(biomes);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    /** The Moon's seed for this world. */
    public static long seed(RandomState random) {
        return random.getOrCreateRandomFactory(SEED).at(0, 0, 0).nextLong();
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        fill(chunk, seed(random), DateALiveConfig.moonTerrain(), DateALiveConfig.moonArk(), DateALiveConfig.moonWrecks());
        return CompletableFuture.completedFuture(chunk);
    }

    /** The land, the Ark and the wrecks of this chunk; how many blocks it set. */
    public static int fill(ChunkAccess chunk, long seed, Moon.TerrainRules t, Moon.ArkRules a, Moon.WreckRules w) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        int minY = chunk.getMinBuildHeight(), maxY = chunk.getMaxBuildHeight() - 1;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int placed = 0;
        int[][] top = new int[16][16];
        for (int i = 0; i < 16; i++) {
            for (int k = 0; k < 16; k++) {
                int x = x0 + i, z = z0 + k;
                int h = Math.min(maxY, Moon.height(seed, x, z, t, a));
                top[i][k] = h;
                boolean mare = Moon.mare(seed, x, z, t);
                for (int y = minY; y <= h; y++) {
                    BlockState s = land(Moon.column(y, h, mare, minY));
                    if (s == null) continue;
                    at.set(x, y, z);
                    chunk.setBlockState(at, s, false);
                    placed++;
                }
            }
        }
        placed += ark(chunk, seed, t, a);
        placed += wrecks(chunk, seed, t, a, w, top);
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return placed;
    }

    /** The Ark's blocks in this chunk. */
    static int ark(ChunkAccess chunk, long seed, Moon.TerrainRules t, Moon.ArkRules a) {
        Moon.Spot ark = Moon.ark(seed, a);
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ(), r = Moon.Ark.REACH;
        if (x0 + 15 < ark.x() - r || x0 > ark.x() + r || z0 + 15 < ark.z() - r || z0 > ark.z() + r) return 0;
        int floor = Moon.arkFloor(t, a), minY = chunk.getMinBuildHeight(), maxY = chunk.getMaxBuildHeight() - 1;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int placed = 0;
        for (int x = x0; x <= x0 + 15; x++) {
            for (int z = z0; z <= z0 + 15; z++) {
                int[] l = Moon.Ark.local(x - ark.x(), z - ark.z(), ark.quarters());
                for (int y = Math.max(minY, floor + Moon.Ark.LOW); y <= Math.min(maxY, floor + Moon.Ark.HIGH); y++) {
                    Moon.Ark.Part p = Moon.Ark.at(l[0], y - floor, l[1]);
                    if (p == Moon.Ark.Part.NONE) continue;
                    at.set(x, y, z);
                    if (p == Moon.Ark.Part.AIR && chunk.getBlockState(at).isAir()) continue;
                    chunk.setBlockState(at, part(p), false);
                    placed++;
                }
            }
        }
        return placed;
    }

    /** The crashed ships' blocks in this chunk (top: the land's height in it, column by column). */
    static int wrecks(ChunkAccess chunk, long seed, Moon.TerrainRules t, Moon.ArkRules a, Moon.WreckRules w, int[][] top) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ(), x1 = x0 + 15, z1 = z0 + 15;
        int minY = chunk.getMinBuildHeight(), maxY = chunk.getMaxBuildHeight() - 1;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int placed = 0;
        for (Moon.Wreck k : Moon.wrecks(seed, x0, x1, z0, z1, w, a)) {
            int y0 = Moon.height(seed, k.x(), k.z(), t, a) + 1;
            ShipLayout.Ship ship = ShipLayout.build(k.seed(), k.length(), w.crates());
            for (ShipLayout.Voxel v : ship.voxels()) {
                int[] o = ShipLayout.turn(v.x(), v.z(), k.quarters());
                int x = k.x() + o[0], z = k.z() + o[1];
                if (x < x0 || x > x1 || z < z0 || z > z1) continue;
                int ground = top[x - x0][z - z0];
                int y;
                BlockState s;
                switch (v.kind()) {
                    case DEBRIS -> {                                      // bits of hull thrown onto the regolith nearby
                        if (Math.abs(ground + 1 - y0) > 3) continue;
                        y = ground + 1;
                        s = ((x + z) & 1) == 0 ? DateALiveMod.DEM_HULL.get().defaultBlockState() : DateALiveMod.DEM_HULL_DARK.get().defaultBlockState();
                    }
                    case SCORCH -> {                                      // where it scraped along: dark, scorched ground
                        if (Math.abs(ground - (y0 - 1)) > 3) continue;
                        y = ground;
                        s = ((x * 31 + z) & 3) == 0 ? Blocks.BLACKSTONE.defaultBlockState() : DateALiveMod.LUNAR_MARE.get().defaultBlockState();
                    }
                    default -> {
                        y = y0 + v.y();
                        s = DemShipFeature.state(v.kind());
                    }
                }
                if (y < minY + 1 || y > maxY) continue;
                at.set(x, y, z);
                chunk.setBlockState(at, s, false);
                placed++;
            }
        }
        return placed;
    }

    static BlockState land(Moon.Mat m) {
        return switch (m) {
            case AIR -> null;
            case REGOLITH -> DateALiveMod.LUNAR_REGOLITH.get().defaultBlockState();
            case MARE -> DateALiveMod.LUNAR_MARE.get().defaultBlockState();
            case ROCK -> DateALiveMod.LUNAR_ROCK.get().defaultBlockState();
            case BEDROCK -> Blocks.BEDROCK.defaultBlockState();
        };
    }

    static BlockState part(Moon.Ark.Part p) {
        return switch (p) {
            case HULL -> DateALiveMod.DEM_HULL.get().defaultBlockState();
            case HULL_DARK -> DateALiveMod.DEM_HULL_DARK.get().defaultBlockState();
            case LIGHT -> DateALiveMod.DEM_HULL_LIGHT.get().defaultBlockState();
            case DECK -> DateALiveMod.DEM_DECK.get().defaultBlockState();
            case CRATE -> DateALiveMod.CARGO_CRATE.get().defaultBlockState();
            case CORE -> DateALiveMod.SHIP_CORE.get().defaultBlockState();
            case AIR, NONE -> Blocks.AIR.defaultBlockState();
        };
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {}

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structures, RandomState random, ChunkAccess chunk) {}

    @Override
    public void spawnOriginalMobs(WorldGenRegion level) {}

    @Override
    public int getGenDepth() {
        return 320;
    }

    @Override
    public int getSeaLevel() {
        return -64;
    }

    @Override
    public int getMinY() {
        return 0;
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        return Moon.height(seed(random), x, z, DateALiveConfig.moonTerrain(), DateALiveConfig.moonArk()) + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        long seed = seed(random);
        Moon.TerrainRules t = DateALiveConfig.moonTerrain();
        int h = Moon.height(seed, x, z, t, DateALiveConfig.moonArk());
        boolean mare = Moon.mare(seed, x, z, t);
        BlockState[] column = new BlockState[level.getHeight()];
        for (int i = 0; i < column.length; i++) {
            BlockState s = land(Moon.column(level.getMinBuildHeight() + i, h, mare, level.getMinBuildHeight()));
            column[i] = s == null ? Blocks.AIR.defaultBlockState() : s;
        }
        return new NoiseColumn(level.getMinBuildHeight(), column);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
        info.add("The Moon (Date A Live)");
    }
}
