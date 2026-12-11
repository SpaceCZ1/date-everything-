package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

public class AstTentPiece extends StructurePiece {

    public AstTentPiece(int x, int z) {
        // Define the 3D bounding box that the tent will occupy
        super(DateALiveMod.AST_TENT_PIECE.get(), 0, new BoundingBox(x - 2, 0, z - 2, x + 2, 256, z + 2));
    }

    public AstTentPiece(CompoundTag tag) {
        super(DateALiveMod.AST_TENT_PIECE.get(), tag);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {}

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pos) {
        int xCenter = this.boundingBox.minX() + 2;
        int zCenter = this.boundingBox.minZ() + 2;
        int yCenter = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, xCenter, zCenter);
        BlockPos center = new BlockPos(xCenter, yCenter, zCenter);

        // === FIXED: STRICT GRASS CHECK ===
        // If the block underneath the center of the tent is NOT Grass, abort the generation!
        if (!level.getBlockState(center.below()).is(Blocks.GRASS_BLOCK)) {
            return;
        }

        // Build the Tent
        for (int x = -2; x <= 2; x++) {
            for (int dy = 0; dy < 4; dy++) {
                for (int z = -2; z <= 2; z++) {
                    BlockPos blockpos = center.offset(x, dy, z);
                    if (dy == 0) level.setBlock(blockpos, Blocks.BLUE_WOOL.defaultBlockState(), 3);
                    else if (x == -2 || x == 2 || z == -2 || z == 2) {
                        if (z == 2 && x == 0 && (dy == 1 || dy == 2)) continue;
                        level.setBlock(blockpos, Blocks.WHITE_WOOL.defaultBlockState(), 3);
                    } else if (dy == 3) level.setBlock(blockpos, Blocks.BLUE_WOOL.defaultBlockState(), 3);
                    else level.setBlock(blockpos, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }

        // Place the Radar and Lantern
        level.setBlock(center.offset(0, 1, 0), DateALiveMod.AST_RADAR_BLOCK.get().defaultBlockState(), 3);
        level.setBlock(center.offset(0, 2, 0), Blocks.LANTERN.defaultBlockState(), 3);

        // Spawn the AST Guards
        for (int i = 0; i < 2; i++) {
            AstSoldierEntity ast = DateALiveMod.AST_SOLDIER.get().create(level.getLevel());
            if (ast != null) {
                ast.setPos(center.getX() + (i == 0 ? 1 : -1) + 0.5, center.getY() + 1, center.getZ() - 1 + 0.5);
                // FIX: finalizeSpawn gives the soldier its gear, its class and its attack goals (without it they just floated around).
                ast.finalizeSpawn(level, level.getCurrentDifficultyAt(ast.blockPosition()), net.minecraft.world.entity.MobSpawnType.STRUCTURE, null);
                ast.setCustomName(Component.literal("§bAST Guard"));
                ast.setCustomNameVisible(true);
                ast.setPersistenceRequired();
                level.addFreshEntity(ast);
            }
        }
    }
}