package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.items.ItemStackHandler;

public class CoalGeneratorBlockEntity extends BlockEntity {

    // FIXED: I/O limits opened to 50,000 so it can insert its own power and load saves!
    public final EnergyStorage energyStorage = new EnergyStorage(50000, 50000, 50000);

    public final ItemStackHandler inventory = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }
    };

    private int burnTime = 0;
    private int maxBurnTime = 0;

    // FIX: container data reaches the client as 16-bit numbers (max 32767), but energy goes up to 50000.
    // So each energy value is split into a low half and a high half (the menu puts them back together).
    public final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            int energy = energyStorage.getEnergyStored();
            int maxEnergy = energyStorage.getMaxEnergyStored();
            return switch (index) {
                case 0 -> energy & 0xFFFF;
                case 1 -> energy >>> 16;
                case 2 -> maxEnergy & 0xFFFF;
                case 3 -> maxEnergy >>> 16;
                case 4 -> burnTime;
                case 5 -> maxBurnTime;
                default -> 0;
            };
        }
        @Override
        public void set(int index, int value) { }
        @Override
        public int getCount() { return 6; }
    };

    public CoalGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.COAL_GENERATOR_BE.get(), pos, state);
    }

    // FIX: spill everything out when the machine is broken (called from onRemove in the block class).
    public void dropContents(net.minecraft.world.level.Level level, BlockPos pos) {
        for (int i = 0; i < this.inventory.getSlots(); i++) {
            ItemStack stack = this.inventory.getStackInSlot(i);
            if (!stack.isEmpty()) {
                net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack.copy());
                this.inventory.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        boolean isGenerating = false;

        // 1. Generate Energy
        if (this.burnTime > 0) {
            this.burnTime--;
            this.energyStorage.receiveEnergy(40, false);
            isGenerating = true;
        }

        // 2. Consume Fuel
        if (this.burnTime <= 0 && this.energyStorage.getEnergyStored() < this.energyStorage.getMaxEnergyStored()) {
            ItemStack fuelStack = this.inventory.getStackInSlot(0);
            if (!fuelStack.isEmpty()) {
                int newBurnTime = fuelStack.getBurnTime(RecipeType.SMELTING);
                if (newBurnTime > 0) {
                    this.burnTime = newBurnTime;
                    this.maxBurnTime = newBurnTime;
                    this.inventory.extractItem(0, 1, false);
                    isGenerating = true;
                }
            }
        }

        // ==========================================
        // 3. PUSH ENERGY TO SURROUNDING BLOCKS
        // ==========================================
        boolean energyPushed = false;
        if (this.energyStorage.getEnergyStored() > 0) {
            for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
                BlockPos neighborPos = this.worldPosition.relative(dir);
                net.neoforged.neoforge.energy.IEnergyStorage neighbor = this.level.getCapability(
                        net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,
                        neighborPos,
                        dir.getOpposite()
                );
                if (neighbor != null && neighbor.canReceive()) {
                    int extractable = this.energyStorage.extractEnergy(1000, true);
                    int accepted = neighbor.receiveEnergy(extractable, false);
                    this.energyStorage.extractEnergy(accepted, false);
                    if (accepted > 0) energyPushed = true;
                    if (this.energyStorage.getEnergyStored() <= 0) break;
                }
            }
        }

        if (isGenerating || energyPushed) this.setChanged();
    }
    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", this.inventory.serializeNBT(registries));
        tag.putInt("energy", this.energyStorage.getEnergyStored());
        tag.putInt("burnTime", this.burnTime);
        tag.putInt("maxBurnTime", this.maxBurnTime);
    }

    @Override
    public void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        this.energyStorage.receiveEnergy(tag.getInt("energy"), false);
        this.burnTime = tag.getInt("burnTime");
        this.maxBurnTime = tag.getInt("maxBurnTime");
    }
}