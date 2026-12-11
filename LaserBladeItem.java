package datealive;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Unbreakable;

import java.util.List;

/**
 * The Laser Blade: a Realizer sword. Each hit heats it; at the top it shuts off (a hit with it is just a handle's) until it
 * has cooled. A Wizard's Weapon Overclock, Firepower and Overdrive make it hit harder (WizardSuit.onIncomingDamage). The bar
 * under it shows its heat.
 */
public class LaserBladeItem extends SwordItem {
    public LaserBladeItem(Properties properties) {
        super(Tiers.IRON, properties.attributes(SwordItem.createAttributes(Tiers.IRON, 6, -2.4F))
                .component(DataComponents.UNBREAKABLE, new Unbreakable(false)));
    }

    /** Whether it's shut off by heat for its holder. */
    public static boolean locked(ItemStack stack, Player holder) {
        return WizardSuit.gunLocked(stack, Wizards.Weapon.BLADE, holder);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player p && !p.level().isClientSide()) WizardSuit.fire(stack, Wizards.Weapon.BLADE, p);
        return true;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return WizardSuit.gunShown(stack, Wizards.Weapon.BLADE, WizardSuit.clientClock.getAsLong(), WizardProgress.clientRules) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * WizardSuit.gunShown(stack, Wizards.Weapon.BLADE, WizardSuit.clientClock.getAsLong(), WizardProgress.clientRules));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return AstWeaponItem.heatColor(stack, WizardProgress.clientRules);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();          // its heat changing isn't a new item
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Wizards.Rules r = WizardProgress.clientRules;
        tooltip.add(Component.literal("§7A Realizer sword. Each hit adds " + r.weapons().heat()[Wizards.Weapon.BLADE.ordinal()] + " heat;"));
        tooltip.add(Component.literal("§7at 100 it shuts off until it cools to " + r.heat().weaponResumePercent() + "."));
        QualityItems.tooltip(stack, tooltip, "damage");
        int heat = Mth.clamp(Math.round(100 * WizardSuit.gunShown(stack, Wizards.Weapon.BLADE, WizardSuit.clientClock.getAsLong(), r)), 0, 100);
        if (heat > 0) tooltip.add(Component.literal("§6Heat " + heat + "%"));
    }
}
