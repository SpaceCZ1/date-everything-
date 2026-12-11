package datealive;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * A CR-Unit Fabricator add-on: a Realizer Calibrator (Realizer gear: the License, modules, coils), a Precision Forge (tier
 * II), a Mana Reactor (tier III, with a forge) or an Assembly Arm (faster crafts). It works on the Fabricator's platform, in
 * one of the eight spots around the Fabricator (FabricatorShape).
 */
public class FabricatorAddonBlock extends Block {
    private final FabricatorRecipes.Addon kind;

    public FabricatorAddonBlock(Properties properties, FabricatorRecipes.Addon kind) {
        super(properties);
        this.kind = kind;
    }

    public FabricatorRecipes.Addon kind() {
        return kind;
    }

    /** What it lets the Fabricator do. */
    public static String about(FabricatorRecipes.Addon a) {
        return switch (a) {
            case CALIBRATOR -> "Realizer gear: the License, modules, coils.";
            case FORGE -> "Tier II gear: Mk II CR-Units, tier II modules.";
            case REACTOR -> "Tier III gear (with a Precision Forge).";
            case ARM -> "Crafts go faster (two arms at most).";
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7A CR-Unit Fabricator add-on. " + about(kind)));
        tooltip.add(Component.literal("§8Place it next to the Fabricator, on its platform."));
    }
}
