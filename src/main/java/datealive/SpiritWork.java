package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * The Minecraft side of spirit jobs: scanning her area, and the chest next to her bed where her work goes.
 */
public final class SpiritWork {
    private SpiritWork() {}

    private static final int BELOW = 4, ABOVE = 6, MAX_SPOTS = 12;

    /** What the scan found, and where (a few spots of each kind for her to walk to). */
    public record Scan(SpiritJobs.Census census, List<BlockPos> matureCrops, List<BlockPos> water, List<BlockPos> logs,
                       List<BlockPos> stone, List<BlockPos> cookers, List<BlockPos> flowers, String logItem, String flowerItem) {
        public static final Scan EMPTY = new Scan(SpiritJobs.Census.EMPTY, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), null, null);
    }

    /** Looks at every block in her area (a circle around the bed, a few blocks up and down). */
    public static Scan scan(ServerLevel level, BlockPos bed, int radius) {
        int crops = 0, water = 0, logs = 0, stone = 0, cookers = 0, flowers = 0, berries = 0, grass = 0;
        List<BlockPos> mature = new ArrayList<>(), waterSpots = new ArrayList<>(), logSpots = new ArrayList<>(), stoneSpots = new ArrayList<>(),
                cookerSpots = new ArrayList<>(), flowerSpots = new ArrayList<>();
        String logItem = null, flowerItem = null;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius || !level.isLoaded(bed.offset(dx, 0, dz))) continue;   // never loads chunks
                for (int dy = -BELOW; dy <= ABOVE; dy++) {
                    BlockPos pos = bed.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) continue;
                    if (state.getBlock() instanceof CropBlock crop) {
                        crops++;
                        if (crop.isMaxAge(state) && mature.size() < MAX_SPOTS) mature.add(pos);
                    } else if (state.getFluidState().is(FluidTags.WATER)) {
                        water++;
                        if (waterSpots.size() < MAX_SPOTS && level.getBlockState(pos.above()).isAir()) waterSpots.add(pos);
                    } else if (state.is(BlockTags.LOGS)) {
                        logs++;
                        if (logSpots.size() < MAX_SPOTS) logSpots.add(pos);
                        if (logItem == null) logItem = idOf(state.getBlock().asItem());
                    } else if (state.is(BlockTags.BASE_STONE_OVERWORLD)) {
                        if (level.getBlockState(pos.above()).isAir()) {
                            stone++;
                            if (stoneSpots.size() < MAX_SPOTS) stoneSpots.add(pos);
                        }
                    } else if (state.is(Blocks.FURNACE) || state.is(Blocks.SMOKER) || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)) {
                        cookers++;
                        if (cookerSpots.size() < MAX_SPOTS) cookerSpots.add(pos);
                    } else if (state.is(BlockTags.FLOWERS)) {
                        flowers++;
                        if (flowerSpots.size() < MAX_SPOTS) flowerSpots.add(pos);
                        if (flowerItem == null) flowerItem = idOf(state.getBlock().asItem());
                    } else if (state.is(Blocks.SWEET_BERRY_BUSH)) {
                        berries++;
                        if (flowerSpots.size() < MAX_SPOTS) flowerSpots.add(pos);
                    } else if (state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN)) {
                        grass++;
                        if (flowerSpots.size() < MAX_SPOTS) flowerSpots.add(pos);
                    }
                }
            }
        }
        AABB box = new AABB(bed).inflate(radius, ABOVE, radius);
        List<Animal> animals = level.getEntitiesOfClass(Animal.class, box, a -> a.isAlive());
        int chickens = 0, sheep = 0;
        for (Animal a : animals) {
            if (a instanceof Chicken) chickens++;
            if (a instanceof Sheep) sheep++;
        }
        SpiritJobs.Census census = new SpiritJobs.Census(crops, mature.size(), water, logs, stone, cookers, animals.size(), chickens, sheep,
                flowers, berries, grass, chest(level, bed) != null);
        return new Scan(census, mature, waterSpots, logSpots, stoneSpots, cookerSpots, flowerSpots, logItem, flowerItem);
    }

    /** The chest (or any container) touching the bed, or null. */
    public static IItemHandler chest(ServerLevel level, BlockPos bed) {
        for (Direction d : Direction.values()) {
            IItemHandler h = level.getCapability(Capabilities.ItemHandler.BLOCK, bed.relative(d), d.getOpposite());
            if (h != null) return h;
        }
        return null;
    }

    /** Puts it in the chest. False if there is no chest or no room (nothing is lost: the leftover stays out). */
    public static boolean store(ServerLevel level, BlockPos bed, ItemStack stack) {
        IItemHandler h = chest(level, bed);
        if (h == null || stack.isEmpty()) return false;
        if (!ItemHandlerHelper.insertItemStacked(h, stack.copy(), true).isEmpty()) return false;
        ItemHandlerHelper.insertItemStacked(h, stack, false);
        return true;
    }

    /** Takes one raw food item that cooking can turn into something, or EMPTY. */
    public static ItemStack takeRawFood(ServerLevel level, BlockPos bed) {
        IItemHandler h = chest(level, bed);
        if (h == null) return ItemStack.EMPTY;
        for (int i = 0; i < h.getSlots(); i++) {
            ItemStack s = h.getStackInSlot(i);
            if (!s.isEmpty() && SpiritJobs.COOKED.containsKey(idOf(s.getItem()))) return h.extractItem(i, 1, false);
        }
        return ItemStack.EMPTY;
    }

    public static ItemStack stack(String id, int count) {
        ResourceLocation rl = ResourceLocation.tryParse(id == null ? "" : id);
        if (rl == null) return ItemStack.EMPTY;
        Item item = BuiltInRegistries.ITEM.get(rl);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item, Math.max(1, count));
    }

    public static String idOf(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }
}
