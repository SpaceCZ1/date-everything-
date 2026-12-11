package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * An Electric Pump: on power, it draws water from a water source below it (or beside it) and pushes it into the pipes, tanks
 * and machines around it. With infiniteWater (the default) it never uses up the source; otherwise every bucket it draws takes
 * a source block.
 */
public class PumpBlockEntity extends PowerBlockEntity {
    public final FluidTank buffer;
    private int drawn;
    private boolean pumping;
    private long lastPumped = Long.MIN_VALUE / 2;

    public PumpBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.PUMP_BE.get(), pos, state, rules().pumpCapacity(), rules().pumpCapacity(), 0, 0);
        this.buffer = new FluidTank(Math.max(1, rules().pumpBuffer()), fs -> fs.is(Fluids.WATER)) {
            @Override
            protected void onContentsChanged() {
                setChanged();
            }
        };
    }

    static Power.FluidRules rules() {
        return DateALiveConfig.fluidRules();
    }

    public boolean pumping() {
        return pumping;
    }

    /** The water source it draws from: below first, then the four sides (null: none). */
    public BlockPos source() {
        for (Direction d : new Direction[]{Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            BlockPos p = this.worldPosition.relative(d);
            FluidState f = this.level.getFluidState(p);
            if (f.is(FluidTags.WATER) && f.isSource()) return p;
        }
        return null;
    }

    @Override
    protected void tick() {
        Power.FluidRules r = rules();
        pumping = false;
        BlockPos src = source();
        int per = Math.max(0, r.pumpPerTick());
        if (src != null && per > 0 && buffer.getSpace() >= per && energy.getEnergyStored() >= Math.max(0, r.pumpFePerTick())) {
            energy.use(Math.max(0, r.pumpFePerTick()));
            buffer.fill(new FluidStack(Fluids.WATER, per), IFluidHandler.FluidAction.EXECUTE);
            pumping = true;
            lastPumped = this.level.getGameTime();
            if (!r.infiniteWater()) {
                drawn += per;
                if (drawn >= 1000) {
                    drawn -= 1000;
                    BlockState s = this.level.getBlockState(src);
                    if (s.is(Blocks.WATER)) this.level.setBlock(src, Blocks.AIR.defaultBlockState(), 3);
                    else if (s.hasProperty(BlockStateProperties.WATERLOGGED)) this.level.setBlock(src, s.setValue(BlockStateProperties.WATERLOGGED, false), 3);
                }
            }
        }
        // push it out, to everything around but the water
        for (Direction d : Direction.values()) {
            if (buffer.isEmpty()) break;
            BlockPos at = this.worldPosition.relative(d);
            if (at.equals(src)) continue;
            IFluidHandler other = this.level.getCapability(Capabilities.FluidHandler.BLOCK, at, d.getOpposite());
            if (other == null) continue;
            int took = other.fill(buffer.getFluid().copy(), IFluidHandler.FluidAction.EXECUTE);
            if (took > 0) buffer.drain(took, IFluidHandler.FluidAction.EXECUTE);
        }
        // lit while it has pumped in the last second (so it doesn't flicker when what it feeds draws in fits and starts)
        boolean lit = this.level.getGameTime() - lastPumped < 20;
        if (getBlockState().getValue(PowerMachineBlock.ACTIVE) != lit) this.level.setBlock(this.worldPosition, getBlockState().setValue(PowerMachineBlock.ACTIVE, lit), 3);
    }

    /** Pipes and machines may draw what it holds too. */
    @Override
    public IFluidHandler fluidFor(Direction side) {
        return buffer;
    }

    @Override
    public String statusLine() {
        Power.FluidRules r = rules();
        String why = source() == null ? "§cno water beside it" : energy.getEnergyStored() < r.pumpFePerTick() ? "§cno power" : pumping ? "§apumping" : "§7full";
        return "§b[Electric Pump] §f" + why + "§7: " + String.format("%,d", buffer.getFluidAmount()) + " mB held, " + r.pumpPerTick() + " mB/t at " + r.pumpFePerTick() + " FE/t.";
    }

    @Override
    protected void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("buffer", buffer.writeToNBT(registries, new CompoundTag()));
        tag.putInt("drawn", drawn);
    }

    @Override
    protected void load(CompoundTag tag, HolderLookup.Provider registries) {
        buffer.readFromNBT(registries, tag.getCompound("buffer"));
        drawn = tag.getInt("drawn");
    }
}
