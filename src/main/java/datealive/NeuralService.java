package datealive;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Arrays;
import java.util.Map;

/**
 * DEM Neural Augmentation in the world: a Wizard's implants (an attachment, kept for good) and Neural Strain (an attachment,
 * in hundredths of a percent). Strain builds from the heat her CR-Unit and Realizer weapons take, from techniques, and from her
 * implants' drawbacks and overload; it drains when she rests, and sleeping clears it. Its stages bring migraines, blurred
 * vision, weakness, and at the top a blackout. Her implants' bonuses are attribute modifiers (worked out each second) and hooks
 * in WizardSuit and WizardTechniques. The rules are in Implants; the gamerules switch each part off.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class NeuralService {
    private NeuralService() {}

    static final String LAST_GAIN = "datealive_strain_at", ADRENAL = "datealive_adrenal_at", STAGE = "datealive_strain_stage";
    static final ResourceLocation ATTACK_DAMAGE = id("implant_attack_damage"), ATTACK_SPEED = id("implant_attack_speed"), SPEED = id("implant_speed"),
            ARMOR = id("implant_armor"), TOUGHNESS = id("implant_toughness"), HEALTH = id("implant_health"), FALL = id("implant_safe_fall"), AIR = id("implant_air");

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, path);
    }

    // ================================================================================================================ gamerules
    public static boolean implantsOn(Level l) { return l.getGameRules().getBoolean(DateALiveMod.NEURAL_IMPLANTS_RULE); }
    public static boolean strainOn(Level l) { return l.getGameRules().getBoolean(DateALiveMod.NEURAL_STRAIN_RULE); }
    public static boolean debuffsOn(Level l) { return l.getGameRules().getBoolean(DateALiveMod.STRAIN_DEBUFFS_RULE); }
    public static boolean blackoutsOn(Level l) { return l.getGameRules().getBoolean(DateALiveMod.STRAIN_BLACKOUTS_RULE); }
    public static boolean drawbacksOn(Level l) { return l.getGameRules().getBoolean(DateALiveMod.IMPLANT_DRAWBACKS_RULE); }

    static Implants.Rules rules() {
        return DateALiveConfig.implantRules();
    }

    // ================================================================================================================ her implants
    public static Map<Implants.Slot, Implants.Implant> installed(Player p) {
        return Implants.parse(p.getData(DateALiveMod.IMPLANTS));
    }

    public static void setInstalled(Player p, Map<Implants.Slot, Implants.Implant> m) {
        p.setData(DateALiveMod.IMPLANTS, Implants.format(m));
    }

    public static int tolerance(Player p) {
        return Implants.tolerance(WizardProgress.level(p), rules().tolerance());
    }

    /** Whether her body counts for implants and strain (a licensed Wizard, or anyone when wizardsOnly is off). */
    public static boolean eligible(Player p) {
        return p != null && (WizardProgress.isWizard(p) || !rules().station().wizardsOnly());
    }

    public static boolean blackedOut(Player p) {
        long until = p.getData(DateALiveMod.NEURAL_BLACKOUT);
        return until > 0 && p.level().getGameTime() < until;
    }

    /** Whether her implants work now (not in or just after a blackout, and the world allows them). */
    public static boolean online(Player p) {
        return implantsOn(p.level()) && !blackedOut(p) && p.level().getGameTime() >= p.getData(DateALiveMod.IMPLANTS_OFF);
    }

    /** What her implants do now. */
    public static Implants.Effects effects(Player p) {
        if (!eligible(p)) return Implants.Effects.NONE;
        Map<Implants.Slot, Implants.Implant> m = installed(p);
        if (m.isEmpty()) return Implants.Effects.NONE;
        return Implants.effects(m, tolerance(p), rules(), online(p), drawbacksOn(p.level()));
    }

    /** What her newer implants do beyond Effects (docs/34). */
    public static Implants.Extra extra(Player p) {
        if (!eligible(p)) return Implants.Extra.NONE;
        Map<Implants.Slot, Implants.Implant> m = installed(p);
        if (m.isEmpty()) return Implants.Extra.NONE;
        return Implants.extra(m, rules(), online(p), drawbacksOn(p.level()));
    }

    public static int strain(Player p) {
        return Math.max(0, Math.min(Implants.MAX_STRAIN, p.getData(DateALiveMod.NEURAL_STRAIN)));
    }

    // ================================================================================================================ strain
    /** Heat her suit or weapons took (in Wizards.UNIT a point): its strain. Server side. */
    public static void heat(Player p, long units) {
        if (!counts(p)) return;
        add(p, Implants.fromHeat(units, effects(p).buildupPercent(), rules().strain()));
    }

    /** She used a technique. */
    public static void technique(Player p) {
        if (!counts(p)) return;
        Implants.Effects e = effects(p);
        add(p, Implants.fromTechnique(e.buildupPercent(), e.techniqueStrainPercent(), rules().strain()));
    }

    /** Anything else (surgery, a melee hit with Myomer fibers), in hundredths, scaled by her buildup. */
    public static void raw(Player p, int hundredths) {
        if (!counts(p)) return;
        add(p, Implants.scaled(hundredths, effects(p).buildupPercent()));
    }

    static boolean counts(Player p) {
        return p != null && !p.level().isClientSide() && !p.isCreative() && !p.isSpectator() && strainOn(p.level()) && eligible(p);
    }

    static void add(Player p, int add) {
        add = Westcott.strainGain(add, WestcottService.gifts(p));          // the Zero-Strain Adeptus Core: strain never builds (docs/37)
        if (add <= 0 || blackedOut(p)) return;
        int s = Implants.add(strain(p), add, blackoutsOn(p.level()));
        p.setData(DateALiveMod.NEURAL_STRAIN, s);
        p.getPersistentData().putLong(LAST_GAIN, p.level().getGameTime());
        if (s >= Implants.MAX_STRAIN && p instanceof ServerPlayer sp) blackout(sp);
    }

    /** Sets her strain (the command; tests). */
    public static void setStrain(Player p, int hundredths) {
        p.setData(DateALiveMod.NEURAL_STRAIN, Math.max(0, Math.min(Implants.MAX_STRAIN, hundredths)));
    }

    // ================================================================================================================ the blackout
    static void blackout(ServerPlayer p) {
        if (!blackoutsOn(p.level()) || blackedOut(p)) return;
        Implants.Rules r = rules();
        int ticks = Implants.blackoutTicks(effects(p).blackoutPercent(), r.strain());
        long now = p.level().getGameTime();
        p.setData(DateALiveMod.NEURAL_BLACKOUT, now + ticks);
        p.setData(DateALiveMod.NEURAL_STRAIN, Implants.MAX_STRAIN);
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ticks + 20, 0, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 6, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 2, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, ticks + 60, 0, false, false));
        p.setData(DateALiveMod.SUIT_OFFLINE, Math.max(WizardSuit.offline(p), ticks));   // her CR-Unit's modules go with her
        p.displayClientMessage(Component.literal("§4⚠ NEURAL BLACKOUT §7Your Realizer link collapses."), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.2F, 0.6F);
        ModAdvancements.award(p, "neural_blackout");
        attributes(p, Implants.Effects.NONE);
    }

    /** She comes to: strain eases to blackoutAfterPercent, and her implants stay offline a while. */
    static void wake(ServerPlayer p, long now) {
        Implants.StrainRules r = rules().strain();
        p.setData(DateALiveMod.NEURAL_BLACKOUT, 0L);
        p.setData(DateALiveMod.NEURAL_STRAIN, Implants.afterBlackout(r));
        p.setData(DateALiveMod.IMPLANTS_OFF, now + Math.max(0, r.implantsOffSeconds()) * 20L);
        p.getPersistentData().putLong(LAST_GAIN, now);
        p.displayClientMessage(Component.literal("§7You come to. Your implants reboot in " + r.implantsOffSeconds() + "s."), true);
    }

    // ================================================================================================================ each second
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        second(p);
    }

    static void second(ServerPlayer p) {
        long now = p.level().getGameTime();
        Implants.Rules r = rules();
        long until = p.getData(DateALiveMod.NEURAL_BLACKOUT);
        if (until > 0 && now >= until) wake(p, now);
        // the Zero-Strain Adeptus Core: strain never builds in her, whatever her implants' load (docs/37)
        boolean on = strainOn(p.level()) && eligible(p) && !Westcott.has(WestcottService.gifts(p), Westcott.Gift.ZERO_STRAIN);
        if (!on) {
            if (strain(p) != 0) setStrain(p, 0);
        } else if (!blackedOut(p)) {
            if (r.strain().sleepClears() && p.isSleeping()) {
                if (strain(p) != 0) setStrain(p, 0);
            } else {
                Implants.Effects e = effects(p);
                long rested = (now - p.getPersistentData().getLong(LAST_GAIN)) / 20;
                int before = strain(p);
                int s = Implants.second(before, rested, e.drainPercent(), p.isCreative() ? 0 : e.overloadPerSecond(), blackoutsOn(p.level()), r.strain());
                if (s != before) setStrain(p, s);
                if (s >= Implants.MAX_STRAIN) blackout(p);
            }
        }
        stage(p, now, r.strain());
        attributes(p, blackedOut(p) ? Implants.Effects.NONE : effects(p));
        if (!blackedOut(p) && extra(p).nightVision()) {                      // the Monocrystal Optics: kept topped up, never flickering
            MobEffectInstance nv = p.getEffect(MobEffects.NIGHT_VISION);
            if (nv == null || nv.getDuration() < 220) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false));
        }
    }

    /** What her strain's stage does (gamerule strainDebuffs), and word when it rises. */
    static void stage(ServerPlayer p, long now, Implants.StrainRules r) {
        Implants.Stage st = Implants.stage(strain(p), r);
        int was = p.getPersistentData().getInt(STAGE);
        if (st.ordinal() != was) {
            p.getPersistentData().putInt(STAGE, st.ordinal());
            if (st.ordinal() > was && st != Implants.Stage.BLACKOUT && st != Implants.Stage.CLEAR) {
                p.displayClientMessage(Component.literal("§d⚠ Neural Strain " + Implants.percent(strain(p)) + ": " + st.title.toLowerCase(java.util.Locale.ROOT)
                        + ". §7Rest, or sleep it off."), true);
            }
        }
        if (!debuffsOn(p.level()) || blackedOut(p) || p.isCreative()) return;
        long sec = now / 20;
        if (st.ordinal() >= Implants.Stage.HEADACHE.ordinal() && sec % 30 == 0) effect(p, MobEffects.CONFUSION, 100, 0);
        if (st.ordinal() >= Implants.Stage.BLUR.ordinal()) {
            effect(p, MobEffects.MOVEMENT_SLOWDOWN, 40, 0);
            if (sec % 15 == 0) effect(p, MobEffects.DARKNESS, 60, 0);
        }
        if (st.ordinal() >= Implants.Stage.HEAVY.ordinal()) {
            effect(p, MobEffects.WEAKNESS, 40, 0);
            effect(p, MobEffects.DIG_SLOWDOWN, 40, 0);
        }
    }

    static void effect(Player p, Holder<MobEffect> e, int ticks, int amp) {
        p.addEffect(new MobEffectInstance(e, ticks, amp, true, false));
    }

    // ================================================================================================================ attributes
    static void attributes(Player p, Implants.Effects e) {
        modifier(p, Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE, e.attackDamagePercent() / 100.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        modifier(p, Attributes.ATTACK_SPEED, ATTACK_SPEED, e.attackSpeedPercent() / 100.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        modifier(p, Attributes.MOVEMENT_SPEED, SPEED, e.moveSpeedPercent() / 100.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        modifier(p, Attributes.ARMOR, ARMOR, e.armor(), AttributeModifier.Operation.ADD_VALUE);
        modifier(p, Attributes.ARMOR_TOUGHNESS, TOUGHNESS, e.toughness(), AttributeModifier.Operation.ADD_VALUE);
        modifier(p, Attributes.MAX_HEALTH, HEALTH, e.maxHealth(), AttributeModifier.Operation.ADD_VALUE);
        modifier(p, Attributes.SAFE_FALL_DISTANCE, FALL, e.safeFall(), AttributeModifier.Operation.ADD_VALUE);
        modifier(p, Attributes.OXYGEN_BONUS, AIR, e.air(), AttributeModifier.Operation.ADD_VALUE);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    static void modifier(Player p, Holder<Attribute> a, ResourceLocation id, double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(a);
        if (inst == null) return;
        AttributeModifier now = inst.getModifier(id);
        if (amount == 0) {
            if (now != null) inst.removeModifier(id);
            return;
        }
        if (now == null || now.amount() != amount || now.operation() != op) inst.addOrUpdateTransientModifier(new AttributeModifier(id, amount, op));
    }

    // ================================================================================================================ hits
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        // her Myomer fibers' drawback: each melee hit strains her
        if (event.getSource().getEntity() instanceof ServerPlayer attacker && event.getSource().getDirectEntity() == attacker) {
            int m = effects(attacker).meleeStrain();
            if (m > 0) raw(attacker, m);
        }
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Implants.Effects e = effects(p);
        Implants.Extra x = extra(p);
        Implants.ImplantRules r = rules().implants();
        if (e.opticsBlind() && x.explosionBlindSeconds() > 0 && event.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, x.explosionBlindSeconds() * 20, 0, false, true));
        }
        if (x.firePercent() != 100 && event.getSource().is(DamageTypeTags.IS_FIRE)) event.setAmount(event.getAmount() * x.firePercent() / 100F);       // the Crystal Heart
        if (x.projectilePercent() != 100 && event.getSource().is(DamageTypeTags.IS_PROJECTILE)) event.setAmount(event.getAmount() * x.projectilePercent() / 100F);   // the Crystal Skin
        if (e.adrenal()) {
            long now = p.level().getGameTime();
            float after = p.getHealth() - event.getAmount();
            if (after > 0 && after < p.getMaxHealth() * r.adrenalHealthPercent() / 100.0F && now >= p.getPersistentData().getLong(ADRENAL)) {
                p.getPersistentData().putLong(ADRENAL, now + r.adrenalCooldownSeconds() * 20L);
                int secs = Math.max(r.adrenalSeconds(), x.adrenalSeconds());     // a refined one lasts longer
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, secs * 20, 1, false, true));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, secs * 20, 0, false, true));
                p.displayClientMessage(Component.literal("§cAdrenal Stabilizer: §7adrenaline floods in."), true);
                p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 0.8F, 1.4F);
            }
        }
    }

    /** Implants are kept for good; strain is cleared on death unless resetOnDeath is off; a blackout ends. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        Player p = event.getEntity();
        if (rules().strain().resetOnDeath()) p.setData(DateALiveMod.NEURAL_STRAIN, 0);
        p.setData(DateALiveMod.NEURAL_BLACKOUT, 0L);
        p.setData(DateALiveMod.IMPLANTS_OFF, 0L);
    }

    // ================================================================================================================ surgery
    /**
     * The station's surgery on her: what it installs and takes out. Returns the implant items taken out (by slot ordinal, EMPTY
     * where none). Strain and damage follow.
     */
    public static ItemStack[] operate(ServerPlayer p, Implants.Plan plan) {
        Map<Implants.Slot, Implants.Implant> before = installed(p), after = Implants.after(before, plan);
        ItemStack[] out = new ItemStack[Implants.Slot.values().length];
        Arrays.fill(out, ItemStack.EMPTY);
        for (Implants.Slot s : Implants.Slot.values()) {
            Implants.Implant was = before.get(s), now = after.get(s);
            if (was != null && was != now) out[s.ordinal()] = new ItemStack(item(was));
        }
        setInstalled(p, after);
        Implants.StationRules r = rules().station();
        float dmg = Implants.surgeryDamage(plan.changes(), p.getHealth(), r);
        if (dmg > 0 && !p.isCreative()) p.hurt(p.damageSources().generic(), dmg);
        p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0, false, true));
        if (!plan.install().isEmpty()) raw(p, plan.install().size() * r.surgeryStrain() * 100);
        if (!plan.install().isEmpty()) ModAdvancements.award(p, "implant_installed");
        if (after.size() == Implants.Slot.values().length) ModAdvancements.award(p, "full_conversion");
        if (plan.install().values().stream().anyMatch(i -> i.tier != Implants.Tier.BASIC)) ModAdvancements.award(p, "crystal_implant");
        if (after.size() == Implants.Slot.values().length && after.values().stream().noneMatch(i -> i.tier == Implants.Tier.BASIC)) ModAdvancements.award(p, "crystal_body");
        if (p.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.2, p.getZ(), 20, 0.3, 0.5, 0.3, 0.1);
        attributes(p, effects(p));
        return out;
    }

    public static net.minecraft.world.item.Item item(Implants.Implant i) {
        return switch (i) {
            case CORTEX_OVERCLOCK -> DateALiveMod.CORTEX_OVERCLOCK.get();
            case SYNAPTIC_DAMPENER -> DateALiveMod.SYNAPTIC_DAMPENER.get();
            case DIRECT_LINK_OPTICS -> DateALiveMod.DIRECT_LINK_OPTICS.get();
            case ADRENAL_STABILIZER -> DateALiveMod.ADRENAL_STABILIZER.get();
            case REINFORCED_LUNGS -> DateALiveMod.REINFORCED_LUNGS.get();
            case SPINAL_INTERFACE -> DateALiveMod.SPINAL_INTERFACE.get();
            case NEURAL_SHUNT -> DateALiveMod.NEURAL_SHUNT.get();
            case MYOMER_FIBERS -> DateALiveMod.MYOMER_FIBERS.get();
            case REALIZER_GRIP -> DateALiveMod.REALIZER_GRIP.get();
            case KINETIC_LEGS -> DateALiveMod.KINETIC_LEGS.get();
            case SUBDERMAL_WEAVE -> DateALiveMod.SUBDERMAL_WEAVE.get();
            default -> DateALiveMod.MONO_IMPLANTS.get(i).get();                // the newer ones (docs/34)
        };
    }

    // ================================================================================================================ /implants
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("implants")
                .executes(c -> info(c.getSource(), c.getSource().getPlayerOrException()))
                .then(Commands.argument("player", EntityArgument.player()).requires(s -> s.hasPermission(2))
                        .executes(c -> info(c.getSource(), EntityArgument.getPlayer(c, "player")))
                        .then(Commands.literal("strain").then(Commands.argument("percent", IntegerArgumentType.integer(0, 100)).executes(NeuralService::setCommand)))
                        .then(Commands.literal("install").then(Commands.argument("implant", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Implants.Implant.values()).map(Implants.Implant::id), b))
                                .executes(NeuralService::installCommand)))
                        .then(Commands.literal("remove").then(Commands.argument("slot", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.stream.Stream.concat(Arrays.stream(Implants.Slot.values()).map(Implants.Slot::id),
                                        java.util.stream.Stream.of("all")), b))
                                .executes(NeuralService::removeCommand)))
                        .then(Commands.literal("clear").executes(c -> {
                            ServerPlayer p = EntityArgument.getPlayer(c, "player");
                            setStrain(p, 0);
                            p.setData(DateALiveMod.NEURAL_BLACKOUT, 0L);
                            p.setData(DateALiveMod.IMPLANTS_OFF, 0L);
                            c.getSource().sendSuccess(() -> Component.literal(p.getName().getString() + "'s Neural Strain is cleared."), true);
                            return 1;
                        }))));
    }

    static String summary(Player p) {
        Map<Implants.Slot, Implants.Implant> m = installed(p);
        StringBuilder sb = new StringBuilder(p.getName().getString()).append(": Neural Strain ").append(Implants.percent(strain(p)))
                .append(" (").append(Implants.stage(strain(p), rules().strain()).title).append("), load ").append(Implants.load(m, rules()))
                .append(" of ").append(tolerance(p)).append(". Implants: ");
        if (m.isEmpty()) sb.append("none");
        else {
            boolean first = true;
            for (Map.Entry<Implants.Slot, Implants.Implant> e : m.entrySet()) {
                sb.append(first ? "" : ", ").append(e.getKey().title).append(" ").append(e.getValue().title);
                first = false;
            }
        }
        if (!eligible(p)) sb.append(" (offline: not a licensed Wizard)");
        else if (!online(p)) sb.append(" (offline)");
        return sb.append('.').toString();
    }

    private static int info(CommandSourceStack src, ServerPlayer p) {
        String text = summary(p);
        src.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int setCommand(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(c, "player");
        int v = IntegerArgumentType.getInteger(c, "percent");
        setStrain(p, v * 100);
        p.getPersistentData().putLong(LAST_GAIN, p.level().getGameTime());
        if (v >= 100) blackout(p);
        c.getSource().sendSuccess(() -> Component.literal(p.getName().getString() + "'s Neural Strain is " + v + "%."), true);
        return 1;
    }

    private static int installCommand(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(c, "player");
        Implants.Implant i = Implants.Implant.of(StringArgumentType.getString(c, "implant"));
        if (i == null) {
            c.getSource().sendFailure(Component.literal("No such implant."));
            return 0;
        }
        Map<Implants.Slot, Implants.Implant> m = installed(p);
        m.put(i.slot, i);
        setInstalled(p, m);
        attributes(p, effects(p));
        c.getSource().sendSuccess(() -> Component.literal(p.getName().getString() + " has the " + i.title + " (" + i.slot.title + ")."), true);
        return 1;
    }

    private static int removeCommand(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(c, "player");
        String which = StringArgumentType.getString(c, "slot");
        Map<Implants.Slot, Implants.Implant> m = installed(p);
        if (which.equalsIgnoreCase("all")) m.clear();
        else {
            Implants.Slot s = Implants.Slot.of(which);
            if (s == null) {
                c.getSource().sendFailure(Component.literal("No such body slot."));
                return 0;
            }
            m.remove(s);
        }
        setInstalled(p, m);
        attributes(p, effects(p));
        c.getSource().sendSuccess(() -> Component.literal("Removed (" + which + "). The implants aren't given back."), true);
        return 1;
    }
}
