package datealive;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

/**
 * A damaged Fabricator Blueprint from a DEM wreck: which family it is and how damaged (5 to 99%). A Blueprint Restorer mends
 * it into a Fabricator Blueprint of a random quality (better the better you do in its circuit puzzle); a failed restoration
 * damages it more, and at 100% it crumbles.
 */
public class DamagedBlueprintItem extends Item {
    static final String FAMILY_KEY = "datealive_family", DAMAGE_KEY = "datealive_damage";

    public DamagedBlueprintItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(FabricatorRecipes.Family f, int damage) {
        ItemStack s = new ItemStack(DateALiveMod.DAMAGED_BLUEPRINT.get());
        CustomData.update(DataComponents.CUSTOM_DATA, s, tag -> {
            tag.putString(FAMILY_KEY, f.id);
            tag.putInt(DAMAGE_KEY, Math.max(1, Math.min(99, damage)));
        });
        return s;
    }

    public static FabricatorRecipes.Family family(ItemStack s) {
        if (!(s.getItem() instanceof DamagedBlueprintItem)) return null;
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d == null ? null : FabricatorRecipes.Family.of(d.copyTag().getString(FAMILY_KEY));
    }

    /** Its damage, 1 to 99 (50 for one with none written on it). */
    public static int damage(ItemStack s) {
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        if (d == null || !d.copyTag().contains(DAMAGE_KEY)) return 50;
        return Math.max(1, Math.min(99, d.copyTag().getInt(DAMAGE_KEY)));
    }

    @Override
    public Component getName(ItemStack stack) {
        FabricatorRecipes.Family f = family(stack);
        return Component.literal(f == null ? "Damaged Blueprint" : "Damaged Blueprint: " + f.title);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * (100 - damage(stack)) / 100.0F);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        float left = (100 - damage(stack)) / 100.0F;
        return net.minecraft.util.Mth.hsvToRgb(left / 3.0F, 1.0F, 1.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int d = damage(stack);
        tooltip.add(Component.literal("§cDamage " + d + "%"));
        tooltip.add(Component.literal("§7Restore it in a Blueprint Restorer: the"));
        tooltip.add(Component.literal("§7better you mend its circuit, the better"));
        tooltip.add(Component.literal("§7the blueprint (Common to Legendary)."));
    }
}
