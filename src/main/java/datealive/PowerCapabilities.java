package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * What each power block offers the blocks around it (DateALiveMod registers these for them): power, fluids, and slots for
 * hoppers. Cables and pipes are their networks; a machine is its own; a Geothermal Casing is its plant's turbine; a Battery
 * Port is its bank; a reactor's Power and Coolant Ports are its controller.
 */
public final class PowerCapabilities {
    private PowerCapabilities() {}

    public static IEnergyStorage energy(Level level, BlockPos pos, BlockState state, BlockEntity be, Direction side) {
        Block b = state.getBlock();
        if (b instanceof CableBlock c) return c.line.fluid ? null : PowerGrid.energy(level, pos, side);
        if (be instanceof PowerBlockEntity p) return p.energyFor(side);
        if (b == DateALiveMod.GEOTHERMAL_CASING.get()) return GeothermalTurbineBlockEntity.forCasing(level, pos);
        if (b == DateALiveMod.BATTERY_PORT.get()) return BatteryControllerBlockEntity.forPort(level, pos);
        if (b == DateALiveMod.REACTOR_POWER_PORT.get()) return FusionControllerBlockEntity.powerPort(level, pos);
        return null;
    }

    public static IFluidHandler fluid(Level level, BlockPos pos, BlockState state, BlockEntity be, Direction side) {
        Block b = state.getBlock();
        if (b instanceof CableBlock c) return c.line.fluid ? PowerGrid.fluid(level, pos, side) : null;
        if (be instanceof PowerBlockEntity p) return p.fluidFor(side);
        if (be instanceof FluidTankBlockEntity tank) return tank.tank;
        if (b == DateALiveMod.REACTOR_COOLANT_PORT.get()) return FusionControllerBlockEntity.coolantPort(level, pos);
        return null;
    }

    /** Registers them (DateALiveMod's capability event). */
    public static void register(RegisterCapabilitiesEvent event) {
        Block[] energy = {DateALiveMod.SOLAR_PANEL.get(), DateALiveMod.ADVANCED_SOLAR_PANEL.get(), DateALiveMod.GEOTHERMAL_TURBINE.get(), DateALiveMod.GEOTHERMAL_CASING.get(),
                DateALiveMod.BATTERY_CONTROLLER.get(), DateALiveMod.BATTERY_PORT.get(), DateALiveMod.COPPER_CABLE.get(), DateALiveMod.GOLD_CABLE.get(),
                DateALiveMod.SUPERCONDUCTING_CABLE.get(), DateALiveMod.ELECTRIC_PUMP.get(), DateALiveMod.ELECTROLYZER.get(), DateALiveMod.CHEMICAL_PROCESSOR.get(),
                DateALiveMod.FUEL_CELL_CONTROLLER.get(), DateALiveMod.MILITARY_RTG.get(), DateALiveMod.PERIMETER_PYLON.get(), DateALiveMod.ORBITAL_RELAY.get(),
                DateALiveMod.FUSION_CONTROLLER.get(), DateALiveMod.REACTOR_POWER_PORT.get(), DateALiveMod.TERRITORY_SHIELD.get(),
                DateALiveMod.SPACEQUAKE_SHELTER.get(), DateALiveMod.NEURAL_SURGERY_STATION.get(),
                DateALiveMod.LAUNCH_CONTROL.get(), DateALiveMod.REIRYOKU_CONDENSER.get(),
                DateALiveMod.ATMOSPHERE_GENERATOR.get(),
                DateALiveMod.ZERO_G_FOUNDRY.get(), DateALiveMod.UPLINK_DISH.get()};
        Block[] fluids = {DateALiveMod.FLUID_PIPE.get(), DateALiveMod.REINFORCED_FLUID_PIPE.get(), DateALiveMod.FLUID_TANK.get(), DateALiveMod.ELECTRIC_PUMP.get(),
                DateALiveMod.ELECTROLYZER.get(), DateALiveMod.CHEMICAL_PROCESSOR.get(), DateALiveMod.FUSION_CONTROLLER.get(), DateALiveMod.REACTOR_COOLANT_PORT.get()};
        Block[] items = {DateALiveMod.ELECTROLYZER.get(), DateALiveMod.CHEMICAL_PROCESSOR.get(), DateALiveMod.FUEL_CELL_CONTROLLER.get(), DateALiveMod.FUSION_CONTROLLER.get(),
                DateALiveMod.TERRITORY_SHIELD.get(), DateALiveMod.REIRYOKU_BEAM_TURRET.get(), DateALiveMod.REIRYOKU_PULSE_TURRET.get(),
                DateALiveMod.SPACEQUAKE_SHELTER.get(), DateALiveMod.UPLINK_DISH.get()};
        event.registerBlock(Capabilities.EnergyStorage.BLOCK, PowerCapabilities::energy, energy);
        event.registerBlock(Capabilities.FluidHandler.BLOCK, PowerCapabilities::fluid, fluids);
        event.registerBlock(Capabilities.ItemHandler.BLOCK, PowerCapabilities::items, items);
    }

    public static IItemHandler items(Level level, BlockPos pos, BlockState state, BlockEntity be, Direction side) {
        return be instanceof PowerBlockEntity p && p.inventory.getSlots() > 0 ? p.automation : null;
    }
}
