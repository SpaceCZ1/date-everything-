package datealive;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A Realizer module (Flight Thrusters, Territory Shielding, Weapon Overclock or Reiryoku Scanner, tier I to III), or a
 * Bandwidth Coil ({@code kind} null). They go into a Wiring Suit from the CR-Unit Loadout window (quick wheel: Loadout); a
 * module uses bandwidth, a coil adds some to the suit for good.
 */
public class RealizerModuleItem extends Item {
    private final Wizards.Kind kind;
    private final int tier;

    public RealizerModuleItem(Properties properties, Wizards.Kind kind, int tier) {
        super(properties);
        this.kind = kind;
        this.tier = kind == null ? 0 : Math.max(1, Math.min(3, tier));
    }

    public Wizards.Kind kind() { return kind; }
    public int tier() { return tier; }
    public boolean coil() { return kind == null; }

    /** The item id of a module: module_flight_2. */
    public static String id(Wizards.Kind k, int tier) {
        return "module_" + k.id + "_" + tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Wizards.Rules r = WizardProgress.clientRules;
        if (kind == null) {
            tooltip.add(Component.literal("§7+" + r.bandwidth().coil() + " Realizer Bandwidth for a Wiring Suit,"));
            tooltip.add(Component.literal("§7for good (Mk I-III take " + r.bandwidth().maxCoils()[0] + "/" + r.bandwidth().maxCoils()[1] + "/"
                    + r.bandwidth().maxCoils()[2] + ")."));
            tooltip.add(Component.literal("§8Quick wheel: Loadout"));
            return;
        }
        tooltip.add(Component.literal("§bTier " + Wizards.roman(tier) + " · " + Wizards.moduleCost(kind, tier, r.bandwidth()) + " bandwidth"));
        tooltip.add(Component.literal("§7" + Wizards.describe(kind, tier, r)));
        tooltip.add(Component.literal("§8Goes into a Wiring Suit (quick wheel: Loadout)"));
    }
}
