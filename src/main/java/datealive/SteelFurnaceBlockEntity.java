package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Containers;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.List;

/**
 * The Steel Blast Furnace's inside: four slots (iron, coal, fuel, steel), the smelting rules (SteelFurnaceLogic) and a
 * check of the brick structure every second (SteelFurnaceShape).
 */
public class SteelFurnaceBlockEntity extends BlockEntity {
    public static final int INPUT = 0, CARBON = 1, FUEL = 2, OUTPUT = 3;

    public final ItemStackHandler inventory = new ItemStackHandler(4) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return SteelFurnaceBlockEntity.isValid(slot, stack);
        }
    };

    /** What hoppers and pipes see: they can fill the three input slots and only take steel out. */
    public final IItemHandler automation = new Automation();

    private final SteelFurnaceLogic logic = new SteelFurnaceLogic();
    private List<SteelFurnaceShape.Spot> wrong = SteelFurnaceShape.SPOTS;   // not checked yet: assume nothing is built
    private boolean checked;

    /** For the screen: 0 progress, 1 ticks per ingot, 2 burn left, 3 burn of the last fuel, 4 wrong spots (0 = built). */
    public final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> logic.progress();
                case 1 -> SteelFurnaceLogic.COOK_TICKS;
                case 2 -> logic.burn();
                case 3 -> logic.maxBurn();
                case 4 -> wrong.size();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) { }

        @Override
        public int getCount() { return 5; }
    };

    public SteelFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.STEEL_FURNACE_BE.get(), pos, state);
    }

    public static boolean isValid(int slot, ItemStack stack) {
        return switch (slot) {
            case INPUT -> stack.is(Items.IRON_INGOT);
            case CARBON -> stack.is(ItemTags.COALS);
            case FUEL -> stack.is(ItemTags.COALS) || stack.is(Items.COAL_BLOCK);
            default -> false;                                 // the output slot only takes what the furnace makes
        };
    }

    /** Checks the bricks now; returns the wrong spots (empty = complete). */
    public List<SteelFurnaceShape.Spot> refreshShape() {
        if (this.level == null) return wrong;
        Direction front = getBlockState().getValue(SteelFurnaceBlock.FACING);
        BlockPos here = this.worldPosition;
        Level lvl = this.level;
        wrong = SteelFurnaceShape.wrong(s -> {
            int[] o = SteelFurnaceShape.offset(s, front.getStepX(), front.getStepZ());
            BlockState st = lvl.getBlockState(here.offset(o[0], o[1], o[2]));
            if (st.is(Blocks.BRICKS)) return SteelFurnaceShape.Found.BRICKS;
            return st.isAir() ? SteelFurnaceShape.Found.AIR : SteelFurnaceShape.Found.OTHER;
        });
        checked = true;
        return wrong;
    }

    public boolean formed() {
        return wrong.isEmpty();
    }

    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        if (!checked || this.level.getGameTime() % 20 == 0) refreshShape();

        ItemStack in = inventory.getStackInSlot(INPUT);
        ItemStack carbon = inventory.getStackInSlot(CARBON);
        ItemStack out = inventory.getStackInSlot(OUTPUT);
        boolean room = out.isEmpty() || (out.is(DateALiveMod.STEEL_INGOT.get()) && out.getCount() < out.getMaxStackSize());
        boolean canCraft = !in.isEmpty() && !carbon.isEmpty() && room;
        ItemStack fuel = inventory.getStackInSlot(FUEL);
        int nextFuel = fuel.isEmpty() ? 0 : fuel.getBurnTime(RecipeType.SMELTING);

        boolean wasLit = logic.lit();
        if (!wasLit && canCraft && nextFuel > 0) refreshShape();          // about to light: never burn fuel in a broken furnace
        SteelFurnaceLogic.Step step = logic.tick(formed(), canCraft, nextFuel);
        if (step.takeFuel()) inventory.extractItem(FUEL, 1, false);
        if (step.craft()) {
            inventory.extractItem(INPUT, 1, false);
            inventory.extractItem(CARBON, 1, false);
            inventory.setStackInSlot(OUTPUT, out.isEmpty() ? new ItemStack(DateALiveMod.STEEL_INGOT.get()) : out.copyWithCount(out.getCount() + 1));
            this.level.playSound(null, this.worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.3F, 1.6F);
        }
        if (wasLit != logic.lit()) {
            this.level.setBlock(this.worldPosition, getBlockState().setValue(SteelFurnaceBlock.LIT, logic.lit()), 3);
        }
        if (logic.lit() && this.level.getGameTime() % 10 == 0 && this.level instanceof ServerLevel sl) glow(sl);
        if (step != SteelFurnaceLogic.Step.NOTHING || logic.lit()) setChanged();
    }

    /** Fire inside and smoke out of the chimney. */
    private void glow(ServerLevel sl) {
        Direction front = getBlockState().getValue(SteelFurnaceBlock.FACING);
        double cx = this.worldPosition.getX() + 0.5 - front.getStepX();
        double cz = this.worldPosition.getZ() + 0.5 - front.getStepZ();
        double y = this.worldPosition.getY();
        sl.sendParticles(ParticleTypes.FLAME, cx, y + 0.3, cz, 3, 0.25, 0.2, 0.25, 0.01);
        if (sl.random.nextInt(3) == 0) sl.sendParticles(ParticleTypes.LAVA, cx, y + 0.5, cz, 1, 0.2, 0.1, 0.2, 0);
        sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, cx, y + 2.1, cz, 1, 0.1, 0.05, 0.1, 0.01);
    }

    /** Spills everything out (called when the block is broken). */
    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack.copy());
                inventory.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", inventory.serializeNBT(registries));
        tag.putInt("progress", logic.progress());
        tag.putInt("burn", logic.burn());
        tag.putInt("maxBurn", logic.maxBurn());
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        logic.load(tag.getInt("progress"), tag.getInt("burn"), tag.getInt("maxBurn"));
    }

    private final class Automation implements IItemHandler {
        @Override
        public int getSlots() { return inventory.getSlots(); }

        @Override
        public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(slot); }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == OUTPUT ? stack : inventory.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == OUTPUT ? inventory.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) { return isValid(slot, stack); }
    }
}
