package datealive;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

/**
 * A Fabricator Blueprint: how to make one family of CR-Unit Fabricator recipes (the Mk II CR-Unit, tier III modules...),
 * researched in a Formula Lab from a Blank Schematic. The Fabricator needs it in its blueprint slot to make that family, and
 * keeps it (unless the config's fabricator blueprintUses makes it wear out). Which family it is, is kept on the stack.
 *
 * One restored from a DEM wreck (or found whole) has a quality, Common to Legendary (QualityItems): what the Fabricator makes
 * with it takes that quality, and its bonus.
 */
public class FabricatorBlueprintItem extends Item {
    static final String FAMILY_KEY = "datealive_family";

    public FabricatorBlueprintItem(Properties properties) {
        super(properties);
    }

    /** A blueprint of this family. */
    public static ItemStack of(FabricatorRecipes.Family f) {
        ItemStack s = new ItemStack(DateALiveMod.FABRICATOR_BLUEPRINT.get());
        CustomData.update(DataComponents.CUSTOM_DATA, s, tag -> tag.putString(FAMILY_KEY, f.id));
        return s;
    }

    /** The family on it (null: a blank one, which does nothing). */
    public static FabricatorRecipes.Family family(ItemStack s) {
        if (!(s.getItem() instanceof FabricatorBlueprintItem)) return null;
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d == null ? null : FabricatorRecipes.Family.of(d.copyTag().getString(FAMILY_KEY));
    }

    @Override
    public Component getName(ItemStack stack) {
        FabricatorRecipes.Family f = family(stack);
        Salvage.Quality q = QualityItems.get(stack);
        String name = f == null ? "Fabricator Blueprint" : "Fabricator Blueprint: " + f.title;
        return q == null ? Component.literal(name) : Component.literal("§" + q.colour + name);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        FabricatorRecipes.Family f = family(stack);
        if (f == null) {
            tooltip.add(Component.literal("§7Research one in a Formula Lab."));
            return;
        }
        tooltip.add(Component.literal("§7Tier " + Wizards.roman(f.tier) + ". Put it in a CR-Unit"));
        tooltip.add(Component.literal("§7Fabricator's blueprint slot to make it."));
        Salvage.Quality q = QualityItems.get(stack);
        if (q != null) {
            boolean modules = f == FabricatorRecipes.Family.MODULES_1 || f == FabricatorRecipes.Family.MODULES_2 || f == FabricatorRecipes.Family.MODULES_3;
            int b = Salvage.bonus(q, QualityItems.rules());
            tooltip.add(Component.literal("§7Quality: " + q.coloured() + (b <= 0 ? "" : modules ? " §7(" + Math.min(100, b * 2) + "% chance of a second module)"
                    : " §7(+" + b + "% to what it makes)")));
        }
        int used = FormulaBlueprintItem.used(stack), uses = DateALiveConfig.fabricatorRules(true).blueprintUses();
        if (uses > 0) tooltip.add(Component.literal("§eCrafts left: " + Math.max(0, uses - used)));
    }
}
