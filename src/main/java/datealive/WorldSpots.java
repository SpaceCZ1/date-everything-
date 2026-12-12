package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.biome.Biome;

/** Reads a WorldSpot (biome, height, time, weather, village) from the game. */
public final class WorldSpots {
    private WorldSpots() {}

    public static WorldSpot at(ServerLevel level, BlockPos pos) {
        Holder<Biome> biome = level.getBiome(pos);
        String biomeId = biome.unwrapKey().map(key -> key.location().toString()).orElse("minecraft:plains");
        boolean village = level.structureManager().getStructureWithPieceAt(pos, StructureTags.VILLAGE).isValid();
        BlockPos head = pos.above();
        return new WorldSpot(level.dimension().location().toString(), biomeId,
                biome.is(BiomeTags.IS_BEACH), biome.is(BiomeTags.IS_FOREST), biome.is(BiomeTags.IS_OCEAN), biome.is(BiomeTags.IS_RIVER),
                biome.is(BiomeTags.IS_JUNGLE), biome.is(BiomeTags.IS_BADLANDS), biome.value().coldEnoughToSnow(pos), village,
                pos.getY(), level.canSeeSky(head), level.getDayTime(), level.isRaining(), level.isThundering(), level.isRainingAt(head));
    }
}
