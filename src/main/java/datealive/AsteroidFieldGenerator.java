package datealive;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The orbit's asteroid field (docs/31): empty space with asteroids in it, each wholly in its own cell of the field (Orbit says
 * where and what). Rocky ones of asteroid rock with iron and copper; icy ones of packed and blue ice; dense metallic ones with
 * Exospheric Realizite in their cores; crystalline ones, hollow, lined with Zero-G Monocrystal; now and then a Spacequake Fissure
 * on top of one. Its seed is the world's (through the RandomState), so each world has its own field.
 */
public class AsteroidFieldGenerator extends ChunkGenerator {
    public static final MapCodec<AsteroidFieldGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource)).apply(i, AsteroidFieldGenerator::new));
    static final ResourceLocation SEED = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "asteroid_field");

    public AsteroidFieldGenerator(BiomeSource biomes) {
        super(biomes);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    /** The field's seed for this world. */
    static long seed(RandomState random) {
        return random.getOrCreateRandomFactory(SEED).at(0, 0, 0).nextLong();
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        long seed = seed(random);
        Orbit.FieldRules f = DateALiveConfig.orbitFieldRules();
        Orbit.OreRules o = DateALiveConfig.orbitOreRules();
        fill(chunk, seed, f, o);
        Salvage.ShipRules ships = DateALiveConfig.shipRules();
        derelicts(chunk, seed, f, o, DateALiveConfig.derelictRules(), ships.minLength(), ships.maxLength(), ships.crates());
        return CompletableFuture.completedFuture(chunk);
    }

    /** Puts the asteroids touching this chunk into it. */
    public static int fill(ChunkAccess chunk, long seed, Orbit.FieldRules f, Orbit.OreRules o) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ(), x1 = x0 + 15, z1 = z0 + 15;
        Heightmap ocean = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG), surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int placed = 0;
        int minY = chunk.getMinBuildHeight(), maxY = chunk.getMaxBuildHeight() - 1;
        for (Orbit.Asteroid a : Orbit.near(seed, x0, x1, z0, z1, f, o)) {
            int reach = (int) Math.ceil(Math.max(a.rx(), Math.max(a.ry(), a.rz())) * (1 + f.roughnessPercent() / 100.0)) + 1;
            for (int x = Math.max(x0, a.x() - reach); x <= Math.min(x1, a.x() + reach); x++) {
                for (int z = Math.max(z0, a.z() - reach); z <= Math.min(z1, a.z() + reach); z++) {
                    for (int y = Math.max(minY, a.y() - reach); y <= Math.min(maxY, a.y() + reach); y++) {
                        Orbit.Mat m = Orbit.at(a, x, y, z, f, o);
                        BlockState s = state(m, a, x, y, z);
                        if (s == null) continue;
                        at.set(x, y, z);
                        chunk.setBlockState(at, s, false);
                        ocean.update(x & 15, y, z & 15, s);
                        surface.update(x & 15, y, z & 15, s);
                        placed++;
                    }
                }
            }
            int[] fis = Orbit.fissureAt(a, f, o);
            if (fis != null && fis[0] >= x0 && fis[0] <= x1 && fis[2] >= z0 && fis[2] <= z1 && fis[1] >= minY && fis[1] <= maxY) {
                BlockState s = DateALiveMod.SPACEQUAKE_FISSURE.get().defaultBlockState();
                at.set(fis[0], fis[1], fis[2]);
                chunk.setBlockState(at, s, false);
                surface.update(fis[0] & 15, fis[1], fis[2] & 15, s);
                placed++;
            }
        }
        return placed;
    }

    /**
     * Puts the derelicts touching this chunk into it (docs/32): satellites (a hull bus with its DEM core and a crate, solar panel
     * wings, an antenna) and wrecked cruisers (a crashed DEM ship's hull, its core and crates, without the ground it dug into).
     * The cores and crates set themselves up when they first tick, as on Earth.
     */
    public static int derelicts(ChunkAccess chunk, long seed, Orbit.FieldRules f, Orbit.OreRules o, OrbitLife.DerelictRules d, int minLength, int maxLength, int crates) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ(), x1 = x0 + 15, z1 = z0 + 15;
        int minY = chunk.getMinBuildHeight(), maxY = chunk.getMaxBuildHeight() - 1;
        Heightmap ocean = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG), surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int placed = 0;
        for (OrbitLife.Derelict de : OrbitLife.near(seed, x0, x1, z0, z1, f, o, d)) {
            if (de.kind() == OrbitLife.DerelictKind.SATELLITE) {
                for (OrbitLife.Voxel v : OrbitLife.satellite(de.seed())) {
                    int[] t = OrbitLife.turn(v.x(), v.z(), de.quarters());
                    int x = de.x() + t[0], y = de.y() + v.y(), z = de.z() + t[1];
                    if (x < x0 || x > x1 || z < z0 || z > z1 || y < minY || y > maxY) continue;
                    BlockState s = part(v.part());
                    at.set(x, y, z);
                    chunk.setBlockState(at, s, false);
                    ocean.update(x & 15, y, z & 15, s);
                    surface.update(x & 15, y, z & 15, s);
                    placed++;
                }
            } else {
                ShipLayout.Ship ship = ShipLayout.build(de.seed(), OrbitLife.cruiserLength(de.seed(), minLength, maxLength), crates);
                for (ShipLayout.Voxel v : ship.voxels()) {
                    if (v.kind() == ShipLayout.Kind.SCORCH || v.kind() == ShipLayout.Kind.AIR) continue;
                    int[] t = ShipLayout.turn(v.x(), v.z(), de.quarters());
                    int x = de.x() + t[0], y = de.y() + v.y(), z = de.z() + t[1];
                    if (x < x0 || x > x1 || z < z0 || z > z1 || y < minY || y > maxY) continue;
                    BlockState s = v.kind() == ShipLayout.Kind.DEBRIS ? DateALiveMod.DEM_HULL_DARK.get().defaultBlockState() : DemShipFeature.state(v.kind());
                    at.set(x, y, z);
                    chunk.setBlockState(at, s, false);
                    ocean.update(x & 15, y, z & 15, s);
                    surface.update(x & 15, y, z & 15, s);
                    placed++;
                }
            }
        }
        return placed;
    }

    /** The block for a satellite's part. */
    static BlockState part(OrbitLife.Part p) {
        return switch (p) {
            case HULL -> DateALiveMod.DEM_HULL.get().defaultBlockState();
            case HULL_DARK -> DateALiveMod.DEM_HULL_DARK.get().defaultBlockState();
            case LIGHT -> DateALiveMod.DEM_HULL_LIGHT.get().defaultBlockState();
            case PANEL -> DateALiveMod.SOLAR_PANEL.get().defaultBlockState();
            case STRUT -> Blocks.IRON_BARS.defaultBlockState();
            case CORE -> DateALiveMod.SHIP_CORE.get().defaultBlockState();
            case CRATE -> DateALiveMod.CARGO_CRATE.get().defaultBlockState();
            case ANTENNA -> Blocks.LIGHTNING_ROD.defaultBlockState();
        };
    }

    /** The block for a material (null: leave it empty). */
    static BlockState state(Orbit.Mat m, Orbit.Asteroid a, int x, int y, int z) {
        return switch (m) {
            case AIR -> null;
            case ROCK -> DateALiveMod.ASTEROID_ROCK.get().defaultBlockState();
            case DENSE -> DateALiveMod.DENSE_ASTEROID_ROCK.get().defaultBlockState();
            case PACKED_ICE -> Blocks.PACKED_ICE.defaultBlockState();
            case BLUE_ICE -> Blocks.BLUE_ICE.defaultBlockState();
            case REALIZITE -> DateALiveMod.REALIZITE_ORE.get().defaultBlockState();
            case IRON -> Blocks.IRON_ORE.defaultBlockState();
            case COPPER -> Blocks.COPPER_ORE.defaultBlockState();
            case CLUSTER -> {
                int[] d = Orbit.clusterFacing(a, x, y, z);
                yield DateALiveMod.MONOCRYSTAL.get().defaultBlockState().setValue(MonocrystalClusterBlock.FACING, Direction.fromDelta(d[0], d[1], d[2]));
            }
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
        return level.getMinBuildHeight();
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        BlockState[] column = new BlockState[level.getHeight()];
        java.util.Arrays.fill(column, Blocks.AIR.defaultBlockState());
        return new NoiseColumn(level.getMinBuildHeight(), column);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
        info.add("Asteroid field (Date A Live)");
    }
}
