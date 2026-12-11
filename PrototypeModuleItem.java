package datealive;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A Prototype module: a player's own Flight, Territory, Overclock or Scanner module (core, regulator, conduit), built in a
 * Prototype Workshop. It goes into a Wiring Suit's socket of its kind like a standard module (Loadout): it counts as its
 * core's tier, its bandwidth and what it does are its parts'. The design is on the stack (PrototypeWeaponItem.DESIGN_KEY).
 */
public class PrototypeModuleItem extends Item {
    public PrototypeModuleItem(Properties properties) {
        super(properties);
    }

    /** The kind of socket it goes in (null: a stack with no design). */
    public static Wizards.Kind kind(ItemStack s) {
        Prototypes.Design d = PrototypeWeaponItem.design(s);
        return d == null ? null : d.gear().kind;
    }

    @Override
    public Component getName(ItemStack stack) {
        Prototypes.Design d = PrototypeWeaponItem.design(stack);
        return Component.literal(d == null || d.gear().kind == null ? "Prototype Module" : d.gear().title).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        PrototypeWeaponItem.describe(PrototypeWeaponItem.design(stack), tooltip);
    }
}
