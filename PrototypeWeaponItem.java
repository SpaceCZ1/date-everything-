package datealive;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * A Prototype Weapon: a player's own design (core, emitter, frame, cooling), built in a Prototype Workshop. Its numbers come
 * from its parts (Prototypes.weapon, scaled by the config's [prototypes] percents): a bolt, a fast beam, a scatter of five, or
 * a lance that goes through three. It heats like the Realizer guns, with its own heat and cooling; a Wizard's Firepower,
 * Overclock, Overdrive and DEM suit make it hit harder, as they do the others.
 */
public class PrototypeWeaponItem extends Item {
    static final String DESIGN_KEY = "datealive_design";

    public PrototypeWeaponItem(Properties properties) {
        super(properties);
    }

    // ================================================================================================================ the design on a stack
    /** The design a prototype (weapon or module) was built to (null: none, or one that doesn't read). */
    public static Prototypes.Design design(ItemStack s) {
        if (s == null || s.isEmpty()) return null;
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d == null ? null : Prototypes.Design.parse(d.copyTag().getString(DESIGN_KEY));
    }

    /** A prototype built to this design: a weapon, or a module of its kind. */
    public static ItemStack of(Prototypes.Design d) {
        ItemStack s = new ItemStack(d.gear() == Prototypes.Gear.WEAPON ? DateALiveMod.PROTOTYPE_WEAPON.get() : DateALiveMod.PROTOTYPE_MODULE.get());
        CustomData.update(DataComponents.CUSTOM_DATA, s, tag -> tag.putString(DESIGN_KEY, d.format()));
        return s;
    }

    public static Prototypes.StatRules statRules() {
        return DateALiveConfig.statRules();
    }

    public static Prototypes.WeaponStats stats(ItemStack s) {
        Prototypes.Design d = design(s);
        return d == null || d.gear() != Prototypes.Gear.WEAPON ? null : Prototypes.weapon(d, statRules());
    }

    // ================================================================================================================ firing
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Prototypes.WeaponStats st = stats(stack);
        if (st == null) return InteractionResultHolder.fail(stack);
        Wizards.Rules r = WizardProgress.rules(player);
        int cool = coolPerTick(player, st, r);
        long now = level.getGameTime();
        if (r.heat().enabled() && !player.isCreative()) {
            Heat.Gun next = WizardSuit.gun(stack).fire(now, WizardSuit.gunCoolRaw(stack, cool), st.heat() * Wizards.UNIT, Wizards.weaponMax(), r.heat().weaponResumePercent());
            if (next == null) {
                if (!level.isClientSide()) {
                    int pct = Math.round(100f * WizardSuit.gun(stack).now(now, WizardSuit.gunCoolRaw(stack, cool)) / Wizards.weaponMax());
                    player.displayClientMessage(Component.literal("§cOverheated (" + pct + "%): §7it fires again at " + r.heat().weaponResumePercent() + "%."), true);
                    level.playSound(null, player.blockPosition(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.7F, 1.6F);
                }
                return InteractionResultHolder.fail(stack);
            }
            if (!level.isClientSide()) {
                WizardSuit.setGun(stack, next, cool);
                if (next.locked()) {
                    player.displayClientMessage(Component.literal("§c⚠ Prototype overheated! §7It fires again once it has cooled."), true);
                    level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.8F, 1.4F);
                }
            }
        }
        if (!level.isClientSide()) fire(level, player, st, damage(player, st, r));
        player.getCooldowns().addCooldown(this, Math.max(1, st.cooldown()));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** A shot's damage for this shooter: the design's, times what her Wizard bonuses do to a laser rifle's. */
    static float damage(Player p, Prototypes.WeaponStats st, Wizards.Rules r) {
        float base = st.damage() / 10.0F;
        if (!WizardProgress.isWizard(p)) return base;
        float plain = Wizards.damage(Wizards.Weapon.RIFLE, 0, 0, false, r);
        return plain <= 0 ? base : base * WizardSuit.weaponDamage(p, Wizards.Weapon.RIFLE, r) / plain;
    }

    /** Heat it sheds a tick: its cooling, more with her Heat Sinks ranks. */
    static int coolPerTick(Player p, Prototypes.WeaponStats st, Wizards.Rules r) {
        int ranks = WizardProgress.isWizard(p) ? WizardProgress.rank(p, Wizards.Branch.COOLING) : 0;
        return (int) Math.max(1, Math.round(st.cooling() * Wizards.UNIT / 20.0 * Wizards.multiplier(Wizards.Branch.COOLING, ranks, r.tree())));
    }

    static void fire(Level level, Player shooter, Prototypes.WeaponStats st, float damage) {
        Vec3 dir = shooter.getViewVector(1.0F);
        for (int i = 0; i < Math.max(1, st.pellets()); i++) {
            AstLaserEntity laser = new AstLaserEntity(level, shooter);
            laser.damage = damage;
            laser.pierce = st.pierce();
            laser.setPos(shooter.getX(), shooter.getEyeY() - 0.2, shooter.getZ());
            laser.shoot(dir.x, dir.y, dir.z, st.speed(), st.pellets() > 1 ? 7.0F : 0.0F);
            level.addFreshEntity(laser);
        }
        float pitch = switch (st.fire()) {
            case BEAM -> 2.4F;
            case SCATTER -> 1.2F;
            case LANCE -> 0.7F;
            default -> 2.0F;
        };
        level.playSound(null, shooter.blockPosition(), st.fire() == Prototypes.Fire.LANCE ? SoundEvents.WARDEN_SONIC_BOOM : SoundEvents.BEACON_ACTIVATE,
                SoundSource.PLAYERS, st.fire() == Prototypes.Fire.LANCE ? 0.8F : 1.6F, pitch);
    }

    // ================================================================================================================ heat bar
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return shown(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * shown(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        Heat.Gun g = WizardSuit.gun(stack);
        Wizards.Rules r = WizardProgress.clientRules;
        boolean locked = g.locked() && g.lockedAt(WizardSuit.clientClock.getAsLong(), WizardSuit.gunCoolRaw(stack, 1), Wizards.weaponMax(), r.heat().weaponResumePercent());
        return locked ? 0xFF3030 : 0xFFC830;
    }

    static float shown(ItemStack stack) {
        Wizards.Rules r = WizardProgress.clientRules;
        if (!r.heat().enabled()) return 0;
        return WizardSuit.gun(stack).now(WizardSuit.clientClock.getAsLong(), WizardSuit.gunCoolRaw(stack, 1)) / (float) Wizards.weaponMax();
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public Component getName(ItemStack stack) {
        Prototypes.Design d = design(stack);
        if (d == null) return Component.literal("Prototype Weapon");
        return Component.literal(d.part(Prototypes.Slot.EMITTER).title.replace(" Emitter", "") + " Prototype").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        describe(design(stack), tooltip);
    }

    /** A design's parts and numbers, for tooltips and the Workshop. */
    static void describe(Prototypes.Design d, List<Component> tooltip) {
        if (d == null) {
            tooltip.add(Component.literal("§7Build one in a Prototype Workshop."));
            return;
        }
        for (int i = 0; i < d.parts().length; i++) tooltip.add(Component.literal("§8" + d.gear().slots[i].title + ": §7" + d.parts()[i].title));
        if (d.gear() == Prototypes.Gear.WEAPON) {
            Prototypes.WeaponStats st = Prototypes.weapon(d, statRules());
            tooltip.add(Component.literal("§bDamage " + st.damage() / 10.0 + (st.pellets() > 1 ? " ×" + st.pellets() : "") + " · every " + st.cooldown() / 20.0 + "s"));
            tooltip.add(Component.literal("§b" + st.heat() + " heat a shot · cools " + st.cooling() + "/s" + (st.pierce() > 0 ? " · pierces " + st.pierce() : "")));
        } else {
            Prototypes.ModuleStats m = Prototypes.module(d, statRules());
            Wizards.Rules r = WizardProgress.clientRules;
            tooltip.add(Component.literal("§bCounts as tier " + Wizards.roman(m.tier()) + " · " + m.cost(d.gear().kind, r.bandwidth()) + " bandwidth"));
            tooltip.add(Component.literal("§b" + m.effect() + "% effect · " + m.heat() + "% heat"));
            tooltip.add(Component.literal("§8Goes into a Wiring Suit (quick wheel: Loadout)"));
        }
    }
}
