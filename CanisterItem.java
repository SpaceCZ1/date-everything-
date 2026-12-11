package datealive;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A Pressurized Fuel Canister, empty or filled: Hydrogen and Hydrazine burn in fuel cell stacks, Deuterium and Tritium (and
 * Hydrogen, with Reiryoku) in the fusion reactor. Spent ones come back empty.
 */
public class CanisterItem extends Item {
    public enum Content { EMPTY, HYDROGEN, HYDRAZINE, DEUTERIUM, TRITIUM }

    public final Content content;

    public CanisterItem(Properties properties, Content content) {
        super(properties);
        this.content = content;
    }

    public static Content content(ItemStack s) {
        return s.getItem() instanceof CanisterItem c ? c.content : null;
    }

    public static boolean is(ItemStack s, Content c) {
        return content(s) == c;
    }

    public static ItemStack empty(int count) {
        return new ItemStack(DateALiveMod.EMPTY_CANISTER.get(), count);
    }

    /** Its tooltip's lines. */
    public static List<String> lines(Content c, Power.FuelCellRules cells, Power.FusionRules fusion) {
        return switch (c) {
            case EMPTY -> List.of("Fill it in an Electrolyzer or a Chemical Processor.");
            case HYDROGEN -> List.of("Fuel cells: " + Power.fe(cells.energy(Power.Fuel.HYDROGEN)) + " at " + cells.perCell(Power.Fuel.HYDROGEN) + " FE/t a cell.",
                    fusion.reiryoku() ? "Fusion: with a full Reiryoku Container." : "Two make Hydrazine in a Chemical Processor.");
            case HYDRAZINE -> List.of("Fuel cells: " + Power.fe(cells.energy(Power.Fuel.HYDRAZINE)) + " at " + cells.perCell(Power.Fuel.HYDRAZINE) + " FE/t a cell.",
                    "It runs hot: each Pressure Regulator handles " + cells.perRegulator(Power.Fuel.HYDRAZINE) + " cells.");
            case DEUTERIUM -> List.of(fusion.dt() ? "Fusion fuel, with a Tritium Canister." : "Fusion fuel (not in this world's reactors).");
            case TRITIUM -> List.of(fusion.dt() ? "Fusion fuel, with a Deuterium Canister." : "Fusion fuel (not in this world's reactors).");
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        for (String l : lines(content, DateALiveConfig.fuelCellRules(), DateALiveConfig.fusionRules())) tooltip.add(Component.literal("§7" + l));
    }
}
