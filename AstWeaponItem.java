package datealive;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The Realizer guns: the laser rifle and the missile launcher (which the AST carry too), the sniper rifle and the heavy
 * blaster. Anyone can fire them. Each shot heats the gun; at the top it locks out until it has cooled (the bar under it shows
 * its heat). A Wizard's Weapon Overclock makes them hit harder and fire faster but heat more; her Firepower and Overdrive add
 * damage (Wizards.damage). The numbers are the config's [wizard.weapons]. One made from a better blueprint (QualityItems) hits
 * harder still.
 */
public class AstWeaponItem extends Item {
    private final Wizards.Weapon weapon;

    public AstWeaponItem(Properties properties, boolean isMissile) {
        this(properties, isMissile ? Wizards.Weapon.MISSILE : Wizards.Weapon.RIFLE);
    }

    public AstWeaponItem(Properties properties, Wizards.Weapon weapon) {
        super(properties);
        this.weapon = weapon;
    }

    public Wizards.Weapon weapon() {
        return weapon;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (WizardSuit.gunLocked(stack, weapon, player) || !WizardSuit.fire(stack, weapon, player)) {
            if (!level.isClientSide()) {
                Wizards.Rules r = WizardProgress.rules(player);
                int pct = Math.round(100 * WizardSuit.gunShown(stack, weapon, level.getGameTime(), r));
                player.displayClientMessage(Component.literal("§cOverheated (" + pct + "%): §7it fires again at " + r.heat().weaponResumePercent() + "%."), true);
                level.playSound(null, player.blockPosition(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.7F, 1.6F);
            }
            return InteractionResultHolder.fail(stack);
        }
        Wizards.Rules r = WizardProgress.rules(player);
        boolean wizard = WizardProgress.isWizard(player);
        int overclock = wizard ? WizardSuit.online(player, Wizards.Kind.OVERCLOCK) : 0;
        float damage = wizard ? WizardSuit.weaponDamage(player, weapon, r) : Wizards.damage(weapon, 0, 0, false, r);
        damage = Salvage.withBonus(damage, QualityItems.bonus(stack));               // made from a better blueprint
        fireWeapon(level, player, player.getViewVector(1.0F), damage);
        int cooldown = Wizards.cooldown(weapon, overclock, r);
        if (cooldown > 0) player.getCooldowns().addCooldown(this, cooldown);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** The AST's soldiers fire at a target (their weapons don't heat: their AI paces them). */
    public void fireAtTarget(Level level, LivingEntity shooter, LivingEntity target) {
        Vec3 direction = target.position().add(0, target.getEyeHeight() / 2.0, 0).subtract(shooter.position().add(0, shooter.getEyeHeight(), 0)).normalize();
        fireWeapon(level, shooter, direction, Wizards.damage(weapon, 0, 0, false, Wizards.Rules.DEFAULT));
    }

    private void fireWeapon(Level level, LivingEntity shooter, Vec3 direction, float damage) {
        if (level.isClientSide()) return;
        if (weapon == Wizards.Weapon.MISSILE) {
            AstMissileEntity missile = new AstMissileEntity(level, shooter);
            missile.power = damage;
            missile.setPos(shooter.getX(), shooter.getEyeY() - 0.2, shooter.getZ());
            missile.shoot(direction.x, direction.y, direction.z, 1.5F, 1.0F); // Slower, heavier
            level.addFreshEntity(missile);
            level.playSound(null, shooter.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 2.0F, 0.5F);
            return;
        }
        AstLaserEntity laser = new AstLaserEntity(level, shooter);
        laser.damage = damage;
        float speed = 4.0F;
        if (weapon == Wizards.Weapon.SNIPER) speed = 6.0F;
        if (weapon == Wizards.Weapon.BLASTER) {
            speed = 3.0F;
            laser.blast = 1.5F;
        }
        laser.setPos(shooter.getX(), shooter.getEyeY() - 0.2, shooter.getZ());
        laser.shoot(direction.x, direction.y, direction.z, speed, 0.0F); // Extremely fast, perfectly accurate
        level.addFreshEntity(laser);
        level.playSound(null, shooter.blockPosition(), weapon == Wizards.Weapon.BLASTER ? SoundEvents.WARDEN_SONIC_BOOM : SoundEvents.BEACON_ACTIVATE,
                SoundSource.PLAYERS, weapon == Wizards.Weapon.BLASTER ? 1.0F : 2.0F, weapon == Wizards.Weapon.SNIPER ? 2.6F : 2.0F);
    }

    // ================================================================================================================ heat bar
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return WizardSuit.gunShown(stack, weapon, WizardSuit.clientClock.getAsLong(), WizardProgress.clientRules) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * WizardSuit.gunShown(stack, weapon, WizardSuit.clientClock.getAsLong(), WizardProgress.clientRules));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return heatColor(stack, WizardProgress.clientRules);
    }

    /** Red when it's locked out; from yellow to orange as it heats. */
    static int heatColor(ItemStack stack, Wizards.Rules r) {
        Heat.Gun g = WizardSuit.gun(stack);
        if (g.locked() && g.heat() > 0) {
            Wizards.Weapon w = WizardTechniques.weapon(stack);
            if (w != null && g.lockedAt(WizardSuit.clientClock.getAsLong(), WizardSuit.gunCool(stack, w, r), Wizards.weaponMax(), r.heat().weaponResumePercent())) {
                return 0xFF3030;
            }
        }
        return 0xFFC830;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();          // its heat changing isn't a new item
    }

    @Override
    public Component getName(ItemStack stack) {
        // FIX: the colour code was damaged into " b", which showed up as a space and a stray "b" in the name.
        return Component.literal(weapon.title).withStyle(net.minecraft.ChatFormatting.AQUA);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Wizards.Rules r = WizardProgress.clientRules;
        int i = weapon.ordinal();
        String dmg = weapon == Wizards.Weapon.MISSILE ? "Blast " + r.weapons().damage()[i] / 10.0 : "Damage " + r.weapons().damage()[i] / 10.0;
        tooltip.add(Component.literal("§7" + dmg + " · every " + r.weapons().cooldown()[i] / 20.0 + "s · " + r.weapons().heat()[i] + " heat a shot"));
        QualityItems.tooltip(stack, tooltip, "damage");
        int heat = Mth.clamp(Math.round(100 * WizardSuit.gunShown(stack, weapon, WizardSuit.clientClock.getAsLong(), r)), 0, 100);
        if (heat > 0) tooltip.add(Component.literal("§6Heat " + heat + "%"));
    }
}
