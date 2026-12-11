package datealive;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A Wizard's CR-Unit in the game: its bandwidth and loadout (Loadout, kept on the Wiring Suit), which modules are running,
 * its heat and lockout, Flight Thrusters, Territory Shielding, the Reiryoku Scanner, and the heat of the weapons she fires.
 *
 * A module runs when she's a Wizard wearing the Wiring Suit it's in, the loadout fits her bandwidth (the smaller of the
 * CR-Unit's and her own), and the suit isn't locked out by heat, venting, or recalibrating after a loadout change.
 * The suit is worked every 5 ticks on the server; what the player's game needs to show it is in synced attachments.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class WizardSuit {
    private WizardSuit() {}

    static final String LOADOUT = "datealive_loadout";
    static final String GUN_HEAT = "datealive_heat", GUN_AT = "datealive_heat_at", GUN_LOCK = "datealive_heat_lock", GUN_COOL = "datealive_heat_cool";
    static final String SPIKE = "datealive_heat_spike", HIT = "datealive_territory_hit", FLIGHT = "datealive_wizard_flight",
            SLOW_FALL = "datealive_wizard_slow_fall", SCANNED = "datealive_scanner_shown";
    static final int STEP = 5;

    // =================================================================================================================
    // THE CR-UNIT
    // =================================================================================================================

    /** Her Wiring Suit (the chest piece), or EMPTY if she isn't wearing one. */
    public static ItemStack suit(Player p) {
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        return CrUnitArmorItem.tier(chest) > 0 ? chest : ItemStack.EMPTY;
    }

    public static int suitTier(Player p) {
        return CrUnitArmorItem.tier(p.getItemBySlot(EquipmentSlot.CHEST));
    }

    /** Her Wiring Suit's model (Wizards.MODELS; 0: none). */
    public static int suitModel(Player p) {
        return CrUnitArmorItem.model(p.getItemBySlot(EquipmentSlot.CHEST));
    }

    /** Whether she's a Wizard in a DEM Wiring Suit (it hits harder and runs hot). */
    public static boolean dem(Player p) {
        return WizardProgress.isWizard(p) && Wizards.dem(suitModel(p));
    }

    /** The models of her other CR-Unit pieces (0 for none): headgear, leg guards, thruster boots. */
    public static int[] otherPieces(Player p) {
        return new int[]{CrUnitArmorItem.model(p.getItemBySlot(EquipmentSlot.HEAD)), CrUnitArmorItem.model(p.getItemBySlot(EquipmentSlot.LEGS)),
                CrUnitArmorItem.model(p.getItemBySlot(EquipmentSlot.FEET))};
    }

    public static Loadout loadout(ItemStack suit) {
        CustomData d = suit.isEmpty() ? null : suit.get(DataComponents.CUSTOM_DATA);
        return d == null ? new Loadout() : Loadout.parse(d.copyTag().getString(LOADOUT));
    }

    public static void setLoadout(ItemStack suit, Loadout l) {
        CustomData.update(DataComponents.CUSTOM_DATA, suit, tag -> tag.putString(LOADOUT, l.format()));
    }

    /** What her CR-Unit can run (0 without a Wiring Suit). */
    public static int suitBandwidth(Player p) {
        ItemStack suit = suit(p);
        if (suit.isEmpty()) return 0;
        Wizards.Bandwidth b = WizardProgress.rules(p).bandwidth();
        CustomSuit.Design custom = CustomCrUnitItem.suit(p);
        int bw;
        if (custom != null) {                                                 // a custom Wiring Suit: its reactor, its custom pieces (docs/33)
            int other = 0;
            for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack piece = p.getItemBySlot(s);
                int m = CrUnitArmorItem.model(piece);
                if (!CustomCrUnitItem.is(piece) && m >= 1 && m <= Wizards.MODELS) other += b.piece()[m - 1];
            }
            bw = CustomSuit.bandwidth(custom.reactor(), CustomCrUnitItem.others(p), other, loadout(suit).coils(), b.coil(), Wizards.maxCoils(suitModel(p), b),
                    DateALiveConfig.suitRules());
        } else {
            bw = Wizards.suitBandwidth(suitModel(p), otherPieces(p), loadout(suit).coils(), b);
        }
        return Salvage.withBonus(bw, QualityItems.bonus(suit));               // a suit made from a better blueprint runs more
    }

    /** What she runs: the smaller of what her CR-Unit can run and what she can handle. */
    public static int bandwidth(Player p) {
        int base = Math.min(suitBandwidth(p), WizardProgress.capacity(p));
        return base > 0 ? Math.max(0, base + NeuralService.effects(p).bandwidth()) : 0;   // her implants raise (or lower) it
    }

    public static int used(Player p) {
        return loadout(suit(p)).used(WizardProgress.rules(p).bandwidth());
    }

    public static boolean overloaded(Player p) {
        return loadout(suit(p)).overloaded(bandwidth(p), WizardProgress.rules(p).bandwidth());
    }

    public static boolean locked(Player p) {
        return WizardProgress.rules(p).heat().enabled() && Boolean.TRUE.equals(p.getData(DateALiveMod.SUIT_LOCKED));
    }

    /** Ticks the modules are still off for (venting, recalibrating). */
    public static int offline(Player p) {
        return Math.max(0, p.getData(DateALiveMod.SUIT_OFFLINE));
    }

    /** The tier of the module of this kind that's running now (0: none is). */
    public static int online(Player p, Wizards.Kind k) {
        if (!WizardProgress.isWizard(p)) return 0;
        ItemStack suit = suit(p);
        if (suit.isEmpty() || locked(p) || offline(p) > 0) return 0;
        Loadout l = loadout(suit);
        int tier = l.tier(k);
        if (tier == 0 || l.overloaded(bandwidth(p), WizardProgress.rules(p).bandwidth())) return 0;
        return tier;
    }

    /**
     * How strong the module of this kind is, in percent of its tier's numbers: 100 for a standard module; a Prototype's comes
     * from its parts (its regulator and conduit raise or lower it).
     */
    public static int effect(Player p, Wizards.Kind k) {
        Prototypes.Design d = loadout(suit(p)).prototype(k);
        return d == null ? 100 : Prototypes.module(d, PrototypeWeaponItem.statRules()).effect();
    }

    /** The heat the module of this kind makes, in percent of its tier's (a Prototype's comes from its parts). */
    public static int heatPercent(Player p, Wizards.Kind k) {
        Prototypes.Design d = loadout(suit(p)).prototype(k);
        return d == null ? 100 : Prototypes.module(d, PrototypeWeaponItem.statRules()).heat();
    }

    static int pct(int value, int percent) {
        return (int) Math.round(value * (double) percent / 100.0);
    }

    /** A shot's damage from her Realizer weapon of this kind: its own, with her overclock (scaled by a prototype's effect), Firepower, Overdrive and suit. */
    public static float weaponDamage(Player p, Wizards.Weapon w, Wizards.Rules r) {
        int oc = online(p, Wizards.Kind.OVERCLOCK), fp = WizardProgress.rank(p, Wizards.Branch.FIREPOWER);
        boolean od = overdrive(p), dem = dem(p);
        float with = Wizards.damage(w, oc, fp, od, dem, r);
        if (oc > 0) {
            float without = Wizards.damage(w, 0, fp, od, dem, r);
            with = without + (with - without) * effect(p, Wizards.Kind.OVERCLOCK) / 100.0F;
        }
        return with * NeuralService.effects(p).weaponDamagePercent() / 100.0F;    // Direct-Link Optics
    }

    public static boolean overdrive(Player p) {
        long until = p.getData(DateALiveMod.OVERDRIVE);
        return until > 0 && p.level().getGameTime() < until;
    }

    // =================================================================================================================
    // HEAT
    // =================================================================================================================

    public static int maxHeat(Player p) {
        int max = Wizards.maxHeat(WizardProgress.rank(p, Wizards.Branch.TOLERANCE), WizardProgress.rules(p));
        CustomSuit.Design custom = CustomCrUnitItem.suit(p);                 // a custom suit's reactor may hold more
        return custom == null ? max : max + CustomSuit.maxHeatBonus(custom.reactor(), DateALiveConfig.suitRules()) * Wizards.UNIT;
    }

    /** A custom suit's reactor's cooling, in percent (100 otherwise). */
    static int coolingPercent(Player p) {
        CustomSuit.Design custom = CustomCrUnitItem.suit(p);
        return custom == null ? 100 : CustomSuit.coolingPercent(custom.reactor(), DateALiveConfig.suitRules());
    }

    /** Custom boots' thrusters: flight speed and flight heat in percent (100 otherwise). */
    static int thrusterSpeedPercent(Player p) {
        CustomSuit.Thrusters t = CustomCrUnitItem.thrusters(p);
        return t == null ? 100 : CustomSuit.flightSpeedPercent(t, DateALiveConfig.suitRules());
    }

    static int thrusterHeatPercent(Player p) {
        CustomSuit.Thrusters t = CustomCrUnitItem.thrusters(p);
        return t == null ? 100 : CustomSuit.flightHeatPercent(t, DateALiveConfig.suitRules());
    }

    /** Adds heat to her suit (techniques, the Territory); at the top it locks out. Server side. */
    public static void addHeat(Player p, int units) {
        if (units <= 0 || p.level().isClientSide() || p.isCreative() || !WizardProgress.rules(p).heat().enabled()) return;
        int max = maxHeat(p), h = (int) Math.min(max, (long) p.getData(DateALiveMod.SUIT_HEAT) + units);
        p.setData(DateALiveMod.SUIT_HEAT, h);
        p.getPersistentData().putLong(SPIKE, p.level().getGameTime());
        NeuralService.heat(p, units);                                    // the heat strains her
        if (h >= max && !Boolean.TRUE.equals(p.getData(DateALiveMod.SUIT_LOCKED))) lockOut(p);
    }

    static void lockOut(Player p) {
        p.setData(DateALiveMod.SUIT_LOCKED, true);
        p.displayClientMessage(Component.literal("§c⚠ OVERHEAT! §7Your CR-Unit's modules shut down until it cools."), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 0.6F);
        if (p.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1.2, p.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
        applyFlight(p, 0, WizardProgress.rules(p));
    }

    /** Everything the suit gave, gone (she resigned). */
    public static void shutDown(Player p) {
        p.setData(DateALiveMod.SUIT_HEAT, 0);
        p.setData(DateALiveMod.SUIT_LOCKED, false);
        p.setData(DateALiveMod.SUIT_OFFLINE, 0);
        p.setData(DateALiveMod.OVERDRIVE, 0L);
        p.setData(DateALiveMod.TERRITORY, -1);
        applyFlight(p, 0, WizardProgress.rules(p));
        if (p instanceof ServerPlayer sp && p.getPersistentData().getBoolean(SCANNED)) {
            PacketDistributor.sendToPlayer(sp, new ScannerPayload(new int[0]));
            p.getPersistentData().putBoolean(SCANNED, false);
        }
    }

    /** The loadout changed: the modules are off while the Realizer recalibrates. */
    public static void changed(Player p) {
        if (p.level().isClientSide()) return;
        if (NeuralService.effects(p).instantRecalibrate()) return;     // a Direct Spinal Interface
        int ticks = WizardProgress.rules(p).bandwidth().recalibrateTicks();
        if (ticks > 0) p.setData(DateALiveMod.SUIT_OFFLINE, Math.max(offline(p), ticks));
    }

    // =================================================================================================================
    // EVERY 5 TICKS
    // =================================================================================================================

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % STEP != 0) return;
        step(p);
    }

    static void step(ServerPlayer p) {
        Wizards.Rules r = WizardProgress.rules(p);
        long now = p.level().getGameTime();
        if (!WizardProgress.isWizard(p)) {
            if (p.getPersistentData().getBoolean(FLIGHT)) applyFlight(p, 0, r);
            return;
        }
        int off = offline(p);
        if (off > 0) p.setData(DateALiveMod.SUIT_OFFLINE, Math.max(0, off - STEP));
        long od = p.getData(DateALiveMod.OVERDRIVE);
        if (od > 0 && now >= od) {
            p.setData(DateALiveMod.OVERDRIVE, 0L);
            p.displayClientMessage(Component.literal("§6Overdrive ends: your CR-Unit takes the heat."), true);
            addHeat(p, r.techniques().overdriveAfterHeat() * Wizards.UNIT);
        }

        // heat: what flying adds, less what the suit sheds (less while it's working hard)
        boolean wearing = !suit(p).isEmpty();
        int flight = online(p, Wizards.Kind.FLIGHT);
        int gain = flight > 0 && p.getAbilities().flying && p.getPersistentData().getBoolean(FLIGHT) && !p.isCreative()
                ? pct(pct(pct(Wizards.flightHeat(flight, r), heatPercent(p, Wizards.Kind.FLIGHT)), NeuralService.effects(p).flightHeatPercent()),
                thrusterHeatPercent(p)) * STEP : 0;
        if (gain > 0 && r.heat().enabled()) NeuralService.heat(p, gain);   // flying strains her
        if (r.heat().enabled()) {
            int heat = p.getData(DateALiveMod.SUIT_HEAT);
            boolean was = Boolean.TRUE.equals(p.getData(DateALiveMod.SUIT_LOCKED));
            if (gain > 0) p.getPersistentData().putLong(SPIKE, now);
            boolean working = gain > 0 || now - p.getPersistentData().getLong(SPIKE) < r.heat().recentTicks();
            int cool = pct(Wizards.suitCooling(WizardProgress.rank(p, Wizards.Branch.COOLING), working, dem(p), r), coolingPercent(p));
            int max = maxHeat(p);
            Heat.Suit s = Heat.step(heat, was, gain, STEP, cool, max, r.heat().resumePercent());
            if (s.heat() != heat) p.setData(DateALiveMod.SUIT_HEAT, s.heat());
            if (s.locked() && !was) lockOut(p);
            else if (!s.locked() && was) {
                p.setData(DateALiveMod.SUIT_LOCKED, false);
                if (wearing) {
                    p.displayClientMessage(Component.literal("§bYour CR-Unit has cooled: modules back online."), true);
                    p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.6F, 1.6F);
                }
            }
        } else if (p.getData(DateALiveMod.SUIT_HEAT) != 0 || Boolean.TRUE.equals(p.getData(DateALiveMod.SUIT_LOCKED))) {
            p.setData(DateALiveMod.SUIT_HEAT, 0);
            p.setData(DateALiveMod.SUIT_LOCKED, false);
        }

        applyFlight(p, online(p, Wizards.Kind.FLIGHT), r);
        if (p.getPersistentData().getBoolean(SLOW_FALL) && (p.onGround() || p.getAbilities().flying)) {
            p.removeEffect(MobEffects.SLOW_FALLING);
            p.getPersistentData().putBoolean(SLOW_FALL, false);
        }
        if (p.tickCount % 20 == 0) {
            if (CustomCrUnitItem.full(p)) ModAdvancements.award(p, "custom_full");   // a whole custom CR-Unit (docs/33)
            territorySecond(p, r, now);
            scan(p, online(p, Wizards.Kind.SCANNER), r);
        }
    }

    /** Flight Thrusters: she may fly while they run (and the world allows it); when they stop, so does the flight. */
    static void applyFlight(Player p, int tier, Wizards.Rules r) {
        if (p.isCreative() || p.isSpectator()) {
            p.getPersistentData().putBoolean(FLIGHT, false);
            return;
        }
        Abilities a = p.getAbilities();
        boolean granted = p.getPersistentData().getBoolean(FLIGHT);
        if (tier > 0 && r.flight()) {
            float speed = Wizards.flightSpeed(tier, WizardProgress.rank(p, Wizards.Branch.MOBILITY), r) * effect(p, Wizards.Kind.FLIGHT) / 100.0F
                    * NeuralService.effects(p).flightSpeedPercent() / 100.0F    // Kinetic Legs' drawback
                    * thrusterSpeedPercent(p) / 100.0F;                          // custom boots' thrusters
            boolean change = !a.mayfly || Math.abs(a.getFlyingSpeed() - speed) > 1.0E-4F;
            if (!a.mayfly) p.getPersistentData().putBoolean(FLIGHT, true);
            if (change && p.getPersistentData().getBoolean(FLIGHT)) {
                a.mayfly = true;
                a.setFlyingSpeed(speed);
                p.onUpdateAbilities();
            }
        } else if (granted) {
            boolean wasFlying = a.flying;
            a.mayfly = false;
            a.flying = false;
            a.setFlyingSpeed(0.05F);
            p.getPersistentData().putBoolean(FLIGHT, false);
            p.onUpdateAbilities();
            if (wasFlying && !p.onGround() && r.heat().slowFall()) {
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 600, 0, false, false, true));
                p.getPersistentData().putBoolean(SLOW_FALL, true);
            }
        }
    }

    // =================================================================================================================
    // TERRITORY SHIELDING
    // =================================================================================================================

    /** Its strength now, in tenths of a point of damage (0 without the module running). */
    public static int territory(Player p) {
        int max = territoryMax(p), t = p.getData(DateALiveMod.TERRITORY);
        return t < 0 ? max : Math.min(t, max);
    }

    public static int territoryMax(Player p) {
        int max = pct(Wizards.shield(online(p, Wizards.Kind.TERRITORY), WizardProgress.rank(p, Wizards.Branch.TERRITORY), WizardProgress.rules(p)),
                effect(p, Wizards.Kind.TERRITORY));
        CustomSuit.Design custom = CustomCrUnitItem.suit(p);                 // a custom suit's frame: Light weaker, Heavy stronger
        return custom == null ? max : pct(max, CustomSuit.territoryPercent(custom.frame(), DateALiveConfig.suitRules()));
    }

    static void territorySecond(Player p, Wizards.Rules r, long now) {
        int tier = online(p, Wizards.Kind.TERRITORY), stored = p.getData(DateALiveMod.TERRITORY);
        if (tier == 0 || stored < 0) return;
        int max = territoryMax(p);
        if (now - p.getPersistentData().getLong(HIT) < r.modules().shieldDelay() * 20L) return;
        int next = Math.min(max, stored + pct(Wizards.regen(tier, r), effect(p, Wizards.Kind.TERRITORY)));
        p.setData(DateALiveMod.TERRITORY, next >= max ? -1 : next);
    }

    /** Damage the Territory never takes: the void, /kill, starving and drowning. */
    static boolean bypasses(DamageSource src) {
        return src.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || src.is(DamageTypes.STARVE) || src.is(DamageTypes.DROWN);
    }

    // =================================================================================================================
    // DAMAGE AND KILLS
    // =================================================================================================================

    /** Whether this damage came from a Realizer weapon of hers: a laser, a missile, a blast, or the laser blade in her hand. */
    static boolean realizer(DamageSource src, Player attacker, boolean blade) {
        Entity direct = src.getDirectEntity();
        if (direct instanceof AstLaserEntity || direct instanceof AstMissileEntity) return true;
        if (direct == attacker && src.is(DamageTypeTags.IS_EXPLOSION)) return true;      // the missile's and the blaster's blasts
        return blade;
    }

    static boolean bladeHit(DamageSource src, Player attacker) {
        return src.getDirectEntity() == attacker && src.is(DamageTypes.PLAYER_ATTACK) && attacker.getMainHandItem().getItem() instanceof LaserBladeItem;
    }

    /** What's worth experience to hit: hostile mobs, spirits, and players with spirit powers out. */
    static boolean worthXp(LivingEntity e) {
        if (e instanceof SpiritEntity || e instanceof Enemy) return !(e instanceof AstSoldierEntity);
        return e instanceof Player p && SpiritAbilities.isSpiritUser(p);
    }

    static boolean spirit(LivingEntity e) {
        return e instanceof SpiritEntity || (e instanceof Player p && SpiritAbilities.isSpiritUser(p));
    }

    /** The laser blade's hits; experience for Realizer weapons; the Territory taking damage for her. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        DamageSource src = event.getSource();
        float amount = event.getAmount();
        if (amount <= 0) return;

        if (src.getEntity() instanceof Player attacker && attacker != victim) {
            boolean blade = bladeHit(src, attacker);
            if (blade) {
                ItemStack b = attacker.getMainHandItem();
                if (LaserBladeItem.locked(b, attacker)) {
                    amount = Math.min(amount, 1.0F);                    // an overheated blade is just a handle
                } else if (WizardProgress.isWizard(attacker)) {
                    Wizards.Rules r = WizardProgress.rules(attacker);
                    float base = Wizards.damage(Wizards.Weapon.BLADE, 0, 0, false, r);
                    float now = weaponDamage(attacker, Wizards.Weapon.BLADE, r);
                    if (base > 0) amount *= now / base;
                }
                if (!LaserBladeItem.locked(b, attacker)) amount = Salvage.withBonus(amount, QualityItems.bonus(b));   // a better blueprint's blade
            }
            if (WizardProgress.isWizard(attacker) && realizer(src, attacker, blade) && worthXp(victim)) {
                WizardProgress.giveXp(attacker, amount * WizardProgress.rules(attacker).leveling().xpPerDamage());
            }
        }

        if (victim instanceof Player p && WizardProgress.isWizard(p) && !p.isCreative() && !bypasses(src)) {
            int tier = online(p, Wizards.Kind.TERRITORY);
            int left = tier > 0 ? territory(p) : 0;
            if (left > 0) {
                Wizards.Rules r = WizardProgress.rules(p);
                float absorbed = Math.min(amount, left / 10.0F);
                amount -= absorbed;
                int after = Math.max(0, left - Math.round(absorbed * 10));
                p.setData(DateALiveMod.TERRITORY, after);
                p.getPersistentData().putLong(HIT, p.level().getGameTime());
                if (p.level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.0, p.getZ(), 8 + (int) absorbed * 2, 0.5, 0.7, 0.5, 0.15);
                }
                p.level().playSound(null, p.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.6F, 1.6F);
                if (after == 0) p.displayClientMessage(Component.literal("§cYour Territory is down! §7It comes back after "
                        + r.modules().shieldDelay() + "s without a hit."), true);
                WizardProgress.giveXp(p, absorbed * r.leveling().xpPerAbsorbed());
                addHeat(p, pct(Wizards.territoryHeat(absorbed, r), heatPercent(p, Wizards.Kind.TERRITORY)));
                if (amount <= 0.001F) {
                    event.setCanceled(true);                             // the Territory took all of it
                    return;
                }
            }
        }
        event.setAmount(amount);
    }

    /** Experience for a kill with a Realizer weapon: a hostile mob, or (much more) a spirit. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource src = event.getSource();
        if (victim.level().isClientSide() || !(src.getEntity() instanceof Player killer) || killer == victim || !WizardProgress.isWizard(killer)) return;
        if (!realizer(src, killer, bladeHit(src, killer)) || !worthXp(victim)) return;
        Wizards.Leveling l = WizardProgress.rules(killer).leveling();
        WizardProgress.giveXp(killer, spirit(victim) ? l.xpPerSpiritKill() : l.xpPerKill());
    }

    // =================================================================================================================
    // WEAPON HEAT (kept on each weapon)
    // =================================================================================================================

    public static Heat.Gun gun(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        if (d == null) return Heat.Gun.COLD;
        var tag = d.copyTag();
        return new Heat.Gun(Math.max(0, tag.getInt(GUN_HEAT)), tag.getLong(GUN_AT), tag.getBoolean(GUN_LOCK));
    }

    /** The cooling (units a tick) it was last fired with; its weapon's own when it hasn't been. */
    public static int gunCool(ItemStack stack, Wizards.Weapon w, Wizards.Rules r) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        int c = d == null ? 0 : d.copyTag().getInt(GUN_COOL);
        return c > 0 ? c : Wizards.weaponCooling(w, 0, r);
    }

    /** The cooling it was last fired with, or {@code fallback} when it hasn't been (a Prototype Weapon's). */
    public static int gunCoolRaw(ItemStack stack, int fallback) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        int c = d == null ? 0 : d.copyTag().getInt(GUN_COOL);
        return c > 0 ? c : Math.max(1, fallback);
    }

    public static void setGun(ItemStack stack, Heat.Gun g, int cool) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putInt(GUN_HEAT, g.heat());
            tag.putLong(GUN_AT, g.at());
            tag.putBoolean(GUN_LOCK, g.locked());
            tag.putInt(GUN_COOL, cool);
        });
    }

    /** Whether a weapon is locked out by heat now, for its holder (never when the world has no heat). */
    public static boolean gunLocked(ItemStack stack, Wizards.Weapon w, Player holder) {
        Wizards.Rules r = WizardProgress.rules(holder);
        if (!r.heat().enabled()) return false;
        return gun(stack).lockedAt(holder.level().getGameTime(), gunCool(stack, w, r), Wizards.weaponMax(), r.heat().weaponResumePercent());
    }

    /**
     * A shot (or a blade's hit) from this weapon: its heat goes up. Returns false, and changes nothing, when it's locked out.
     * Server side; the player's game only asks gunLocked to know whether to try.
     */
    public static boolean fire(ItemStack stack, Wizards.Weapon w, Player shooter) {
        Wizards.Rules r = WizardProgress.rules(shooter);
        if (!r.heat().enabled() || shooter.isCreative()) return true;
        int cool = Wizards.weaponCooling(w, WizardProgress.isWizard(shooter) ? WizardProgress.rank(shooter, Wizards.Branch.COOLING) : 0, r);
        long now = shooter.level().getGameTime();
        int oc = online(shooter, Wizards.Kind.OVERCLOCK);
        int add = Wizards.shotHeat(w, oc, overdrive(shooter), r);
        if (oc > 0) {                                                    // a prototype overclock: its own share of the extra heat
            int plain = Wizards.shotHeat(w, 0, overdrive(shooter), r);
            add = plain + pct(add - plain, heatPercent(shooter, Wizards.Kind.OVERCLOCK));
        }
        add = pct(add, NeuralService.effects(shooter).shotHeatPercent());   // a Realizer Grip
        Heat.Gun next = gun(stack).fire(now, gunCool(stack, w, r), add, Wizards.weaponMax(), r.heat().weaponResumePercent());
        if (next == null) return false;
        if (shooter.level().isClientSide()) return true;
        setGun(stack, next, cool);
        NeuralService.heat(shooter, add);                                // the weapon's heat strains her
        if (next.locked()) {                                             // (a locked one couldn't have fired)
            shooter.displayClientMessage(Component.literal("§c⚠ " + w.title + " overheated! §7It fires again once it has cooled."), true);
            shooter.level().playSound(null, shooter.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.8F, 1.4F);
        }
        return true;
    }

    /** The heat bar on a weapon: how hot it is now (0..1), given the time. */
    public static float gunShown(ItemStack stack, Wizards.Weapon w, long time, Wizards.Rules r) {
        if (!r.heat().enabled()) return 0;
        return gun(stack).now(time, gunCool(stack, w, r)) / (float) Wizards.weaponMax();
    }

    /** The player's game's clock, for the heat bars (WizardHud sets it; the server never draws them). */
    public static volatile java.util.function.LongSupplier clientClock = () -> 0L;

    // =================================================================================================================
    // THE REIRYOKU SCANNER
    // =================================================================================================================

    /** Every second while it runs: what it picks up, nearest first, to her screen (WizardHud's compass). */
    static void scan(ServerPlayer p, int tier, Wizards.Rules r) {
        if (tier <= 0) {
            if (p.getPersistentData().getBoolean(SCANNED)) {
                PacketDistributor.sendToPlayer(p, new ScannerPayload(new int[0]));
                p.getPersistentData().putBoolean(SCANNED, false);
            }
            return;
        }
        int range = Math.max(1, pct(pct(Wizards.scannerRange(tier, r), effect(p, Wizards.Kind.SCANNER)), NeuralService.effects(p).scannerPercent()));
        double rangeSq = (double) range * range;
        AABB box = p.getBoundingBox().inflate(range);
        List<Blip> found = new ArrayList<>();
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, box, e -> e != p && e.isAlive())) {
            if (e.distanceToSqr(p) > rangeSq) continue;
            Wizards.Signal s = signal(e);
            if (s == null || !Wizards.scans(tier, s)) continue;
            found.add(new Blip(s, e.getX(), e.getY(), e.getZ()));
        }
        if (Wizards.scans(tier, Wizards.Signal.FISSURE)) {                  // raw Reiryoku in the ground
            for (net.minecraft.core.BlockPos f : FissureIndex.near(p.level(), p.blockPosition(), range)) {
                found.add(new Blip(Wizards.Signal.FISSURE, f.getX() + 0.5, f.getY() + 0.5, f.getZ() + 0.5));
            }
        }
        found.removeIf(b -> b.distanceSq(p) > rangeSq);
        found.sort(Comparator.comparingDouble(b -> b.distanceSq(p)));
        int n = Math.min(ScannerPayload.MAX, found.size());
        int[] data = new int[n * 4];
        for (int k = 0; k < n; k++) {
            Blip b = found.get(k);
            data[k * 4] = b.kind().ordinal();
            data[k * 4 + 1] = (int) Math.round(b.x() - p.getX());
            data[k * 4 + 2] = (int) Math.round(b.y() - p.getY());
            data[k * 4 + 3] = (int) Math.round(b.z() - p.getZ());
        }
        PacketDistributor.sendToPlayer(p, new ScannerPayload(data));
        p.getPersistentData().putBoolean(SCANNED, n > 0);
    }

    /** Something on the scanner: what it is and where. */
    record Blip(Wizards.Signal kind, double x, double y, double z) {
        double distanceSq(Player p) {
            double dx = x - p.getX(), dy = y - p.getY(), dz = z - p.getZ();
            return dx * dx + dy * dy + dz * dz;
        }
    }

    /** What a scanner sees in it: spirits (a spirit player only with her power out), the AST and other Wizards, other players, hostiles. */
    static Wizards.Signal signal(LivingEntity e) {
        if (e instanceof SpiritEntity) return Wizards.Signal.SPIRIT;
        if (e instanceof Player p) {
            if (SpiritAbilities.isSpiritUser(p)) return Wizards.Signal.SPIRIT;
            return WizardProgress.isWizard(p) ? Wizards.Signal.AST : Wizards.Signal.PLAYER;
        }
        if (e instanceof AstSoldierEntity) return Wizards.Signal.AST;
        if (e instanceof Enemy) return Wizards.Signal.HOSTILE;
        return null;
    }

    // =================================================================================================================
    // THE LOADOUT WINDOW
    // =================================================================================================================

    public static void openLoadout(ServerPlayer p) {
        if (!WizardProgress.isWizard(p)) {
            p.displayClientMessage(Component.literal("§7Only a licensed Wizard can configure a CR-Unit (a Realizer License makes you one)."), true);
            return;
        }
        if (suit(p).isEmpty()) {
            p.displayClientMessage(Component.literal("§7Put on a CR-Unit Wiring Suit first: the modules go into it."), true);
            return;
        }
        p.openMenu(new SimpleMenuProvider((id, inv, player) -> new WizardLoadoutMenu(id, inv), Component.literal("CR-Unit Loadout")), buf -> { });
    }
}
