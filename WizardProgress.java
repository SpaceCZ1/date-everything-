package datealive;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Wizards in the game (the rules and the arithmetic are in {@link Wizards} and {@link WizardTree}):
 *  - who is one (a Realizer License makes you one; never alongside spirit powers), and giving it up;
 *  - her level, points, upgrades and techniques, the experience she earns, and the Wizard Tree screen's requests;
 *  - the rules in force (the config's numbers with the world's gamerules), and what each player's game is told of them;
 *  - the /wizard command for operators.
 * The CR-Unit itself (bandwidth, modules, heat, flight, Territory, scanner) is WizardSuit's; the techniques WizardTechniques'.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class WizardProgress {
    private WizardProgress() {}

    // =================================================================================================================
    // THE RULES IN FORCE
    // =================================================================================================================

    /** The rules as the server last told this game. */
    static volatile Wizards.Rules clientRules = Wizards.Rules.DEFAULT;

    public static Wizards.Rules rules(Player player) {
        Level level = player.level();
        if (level.isClientSide() || !(level instanceof ServerLevel server)) return clientRules;
        return serverRules(server.getServer());
    }

    private static MinecraftServer cachedFor;
    private static int cachedTick = -1;
    private static Wizards.Rules cached;

    /** The config's numbers with this world's gamerules (read once a tick). */
    public static Wizards.Rules serverRules(MinecraftServer server) {
        if (server == cachedFor && server.getTickCount() == cachedTick && cached != null) return cached;
        GameRules g = server.getGameRules();
        Wizards.Rules r = DateALiveConfig.wizardRules(g.getBoolean(DateALiveMod.WIZARD_PROGRESSION_RULE), g.getInt(DateALiveMod.WIZARD_XP_RULE),
                g.getBoolean(DateALiveMod.REALIZER_HEAT_RULE), g.getBoolean(DateALiveMod.WIZARD_FLIGHT_RULE), g.getBoolean(DateALiveMod.REALIZER_LICENSE_RULE));
        cachedFor = server;
        cachedTick = server.getTickCount();
        cached = r;
        return r;
    }

    private static String lastSent = "";

    /** The server stopped (in single player: you left the world): the cache lets go of it, or the whole world would stay in
     *  memory until the next one opened (docs/38). */
    @SubscribeEvent
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        cachedFor = null;
        cached = null;
        cachedTick = -1;
        lastSent = "";
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && p.getServer() != null) {
            PacketDistributor.sendToPlayer(p, new WizardRulesPayload(serverRules(p.getServer()).encode()));
        }
    }

    /** Every 5 seconds: if a gamerule or the config changed, every player's game is told. */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 100 != 50) return;
        String now = serverRules(server).encode();
        if (!now.equals(lastSent)) {
            lastSent = now;
            PacketDistributor.sendToAllPlayers(new WizardRulesPayload(now));
        }
    }

    // =================================================================================================================
    // WHO IS ONE
    // =================================================================================================================

    public static boolean isWizard(Player p) {
        return p != null && Boolean.TRUE.equals(p.getData(DateALiveMod.WIZARD));
    }

    /** Whether the player has spirit powers of any kind (her own crystal, a Resonance partner, or spirits she sealed). */
    public static boolean hasSpiritPowers(Player p) {
        String spirit = p.getData(DateALiveMod.SPIRIT_TYPE), second = p.getData(DateALiveMod.SECONDARY_SPIRIT_TYPE), third = p.getData(DateALiveMod.TERTIARY_SPIRIT_TYPE);
        return (spirit != null && !spirit.equals("none") && !spirit.isEmpty()) || (second != null && !second.equals("none") && !second.isEmpty())
                || (third != null && !third.equals("none") && !third.isEmpty())
                || !p.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
    }

    public static final String SPIRIT_REFUSAL = "A Sephira crystal's power and a Realizer can't share one body. Give up your crystal first (a Purification Seal).";
    public static final String SEALER_REFUSAL = "The spirits sealed inside you would tear a Realizer apart. A Sealer can't be a Wizard.";
    public static final String WIZARD_REFUSAL = "You're a licensed Wizard: a Realizer and spirit power can't share one body. Resign first (Wizard Tree: Resign).";

    /** Why this player can't become a Wizard (null: she can). */
    public static String licenseRefusal(Player p, Wizards.Rules r) {
        if (!r.licenses()) return "Realizer Licenses aren't honoured in this world.";
        if (isWizard(p)) return "You're already a licensed Wizard.";
        if (!p.getData(DateALiveMod.SEALED_SPIRITS).isEmpty()) return SEALER_REFUSAL;
        if (hasSpiritPowers(p)) return SPIRIT_REFUSAL;
        return null;
    }

    /** She becomes a Wizard (after licenseRefusal said yes). Her tree is kept from before if she resigned once (config). */
    public static void become(ServerPlayer p) {
        p.setData(DateALiveMod.WIZARD, true);
        if (!DateALiveConfig.resignKeepsProgress()) p.setData(DateALiveMod.WIZARD_TREE, "");
        p.setData(DateALiveMod.SUIT_HEAT, 0);
        p.setData(DateALiveMod.SUIT_LOCKED, false);
        p.setData(DateALiveMod.TERRITORY, -1);
        p.sendSystemMessage(Component.literal("§b✦ You're a licensed Wizard. §7Put on a CR-Unit, slot modules into its Wiring Suit (quick wheel: Loadout), "
                + "and grow your Realizer Bandwidth by fighting (quick wheel: Wizard Tree)."));
        p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.3F);
        if (p.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.0, p.getZ(), 40, 0.4, 0.8, 0.4, 0.1);
        ModAdvancements.award(p, "realizer_license");
    }

    /** She gives her License up: no longer a Wizard (her tree is kept if the config says so). */
    public static void resign(ServerPlayer p) {
        if (!isWizard(p)) return;
        p.setData(DateALiveMod.WIZARD, false);
        if (!DateALiveConfig.resignKeepsProgress()) p.setData(DateALiveMod.WIZARD_TREE, "");
        p.setData(DateALiveMod.ABILITY_SLOT_1, "none");
        p.setData(DateALiveMod.ABILITY_SLOT_2, "none");
        WizardSuit.shutDown(p);
        p.sendSystemMessage(Component.literal("§7You hand in your Realizer License. You're no longer a Wizard"
                + (DateALiveConfig.resignKeepsProgress() ? " (your level is kept, should you take a License again)." : ".")));
        p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    // =================================================================================================================
    // HER TREE
    // =================================================================================================================

    public static WizardTree tree(Player p) {
        return WizardTree.parse(p.getData(DateALiveMod.WIZARD_TREE));
    }

    static void save(Player p, WizardTree t) {
        p.setData(DateALiveMod.WIZARD_TREE, t.format());
    }

    /** Her level (the top one when progression is off). */
    public static int level(Player p) {
        Wizards.Rules r = rules(p);
        return r.enabled() ? tree(p).level() : r.leveling().maxLevel();
    }

    /** Her ranks in an upgrade (all or none of them when progression is off). */
    public static int rank(Player p, Wizards.Branch b) {
        Wizards.Rules r = rules(p);
        if (!r.enabled()) return r.offMaxesUpgrades() ? r.tree().maxRank() : 0;
        return tree(p).rank(b);
    }

    /** Whether she knows a technique (every one, when progression is off). */
    public static boolean knows(Player p, Wizards.Technique t) {
        Wizards.Rules r = rules(p);
        return t != null && (!r.enabled() || tree(p).knows(t, r.tree()));
    }

    public static List<Wizards.Technique> known(Player p) {
        List<Wizards.Technique> out = new ArrayList<>();
        if (!isWizard(p)) return out;
        for (Wizards.Technique t : Wizards.Technique.values()) if (knows(p, t)) out.add(t);
        return out;
    }

    /** What she can handle: her level and her Realizer Capacity ranks. */
    public static int capacity(Player p) {
        return Wizards.capacity(level(p), rank(p, Wizards.Branch.CAPACITY), rules(p));
    }

    // =================================================================================================================
    // EXPERIENCE
    // =================================================================================================================

    /** Experience (before the world's multiplier); tells her about a new level. */
    public static void giveXp(Player p, double base) {
        if (p.level().isClientSide() || base <= 0 || !isWizard(p)) return;
        Wizards.Rules r = rules(p);
        if (!r.enabled() || (p.isCreative() && !r.leveling().xpInCreative())) return;
        int xp = Wizards.xp(base * DifficultyService.factor(Difficulty.Category.EXPERIENCE), r.leveling());
        if (xp > 0) addXp(p, xp, r);
    }

    static void addXp(Player p, int xp, Wizards.Rules r) {
        WizardTree t = tree(p);
        int capacityBefore = Wizards.capacity(t.level(), t.rank(Wizards.Branch.CAPACITY), r), pointsBefore = t.points();
        int gained = t.addXp(xp, r.leveling());
        save(p, t);
        if (gained <= 0) return;
        int points = t.points() - pointsBefore, capacityNow = Wizards.capacity(t.level(), t.rank(Wizards.Branch.CAPACITY), r);
        p.sendSystemMessage(Component.literal("§b✦ Wizard level " + t.level() + "! §e+" + points + (points == 1 ? " point" : " points")
                + (capacityNow > capacityBefore ? " §b· you can handle " + capacityNow + " bandwidth" : "") + " §7(quick wheel: Wizard Tree)"));
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.5F);
        if (p.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.0, p.getZ(), 25, 0.4, 0.8, 0.4, 0.06);
        int suit = WizardSuit.suitBandwidth(p);
        if (suit > 0 && capacityNow > suit && capacityBefore <= suit) {
            p.sendSystemMessage(Component.literal("§7Your CR-Unit can only run " + suit + " bandwidth: better pieces (or Bandwidth Coils) would let you use more."));
        }
    }

    // =================================================================================================================
    // THE TREE SCREEN'S REQUESTS (WizardActionPayload)
    // =================================================================================================================

    public static final int LEARN = 0, UPGRADE = 1, OPEN_LOADOUT = 2, RESIGN = 3;

    static void act(ServerPlayer p, int action, String what) {
        if (action == OPEN_LOADOUT) {
            WizardSuit.openLoadout(p);
            return;
        }
        if (!isWizard(p)) return;
        if (action == RESIGN) {
            resign(p);
            return;
        }
        Wizards.Rules r = rules(p);
        WizardTree t = tree(p);
        WizardTree.Result res;
        String done;
        if (action == LEARN) {
            Wizards.Technique tech = Wizards.Technique.of(what);
            res = t.learn(tech, r);
            done = tech == null ? "" : "Learned " + tech.title + "! §7(quick wheel: bind it to a cast key)";
        } else if (action == UPGRADE) {
            Wizards.Branch b = Wizards.Branch.of(what);
            res = t.upgrade(b, r);
            done = b == null ? "" : b.title + " rank " + t.rank(b) + "!";
        } else {
            return;
        }
        if (res != WizardTree.Result.OK) {
            p.displayClientMessage(Component.literal("§c" + res.message), true);
            return;
        }
        save(p, t);
        p.displayClientMessage(Component.literal("§b" + done), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.6F);
    }

    // =================================================================================================================
    // /wizard (operators)
    // =================================================================================================================

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("wizard").requires(s -> s.hasPermission(2))
                .then(Commands.literal("info").executes(c -> info(c.getSource())))
                .then(Commands.literal("license").executes(c -> license(c.getSource())))
                .then(Commands.literal("resign").executes(c -> resignCommand(c.getSource())))
                .then(Commands.literal("level").then(Commands.argument("level", IntegerArgumentType.integer(1, 1000)).executes(WizardProgress::setLevel)))
                .then(Commands.literal("xp").then(Commands.argument("amount", IntegerArgumentType.integer(1, 1000000)).executes(WizardProgress::xpCommand)))
                .then(Commands.literal("points").then(Commands.argument("amount", IntegerArgumentType.integer(1, 1000)).executes(WizardProgress::points)))
                .then(Commands.literal("reset").executes(c -> reset(c.getSource())))
                .then(Commands.literal("cool").executes(c -> cool(c.getSource()))));
    }

    private static ServerPlayer wizard(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        if (!isWizard(p)) {
            src.sendFailure(Component.literal("You aren't a Wizard (/wizard license makes you one)."));
            return null;
        }
        return p;
    }

    private static int info(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = wizard(src);
        if (p == null) return 0;
        Wizards.Rules r = rules(p);
        WizardTree t = tree(p);
        String text = "Wizard progression " + (r.enabled() ? "on" : "off") + ". Level " + level(p) + ", " + t.xp() + "/"
                + Wizards.xpToNext(t.level(), r.leveling()) + " XP, " + t.points() + " points.\nBandwidth: you " + capacity(p) + ", suit "
                + WizardSuit.suitBandwidth(p) + ", running " + WizardSuit.used(p) + ". Heat " + Heat.percent(p.getData(DateALiveMod.SUIT_HEAT),
                WizardSuit.maxHeat(p)) + "%" + (p.getData(DateALiveMod.SUIT_LOCKED) ? " (locked out)" : "") + ".";
        src.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int license(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        if (isWizard(p)) {
            src.sendFailure(Component.literal("You're already a Wizard."));
            return 0;
        }
        if (hasSpiritPowers(p)) {
            src.sendFailure(Component.literal(!p.getData(DateALiveMod.SEALED_SPIRITS).isEmpty() ? SEALER_REFUSAL : SPIRIT_REFUSAL));
            return 0;
        }
        become(p);
        return 1;
    }

    private static int resignCommand(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = wizard(src);
        if (p == null) return 0;
        resign(p);
        return 1;
    }

    private static int setLevel(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = wizard(c.getSource());
        if (p == null) return 0;
        WizardTree t = tree(p);
        t.setLevel(IntegerArgumentType.getInteger(c, "level"), rules(p));
        save(p, t);
        int lv = t.level();
        c.getSource().sendSuccess(() -> Component.literal("Wizard level " + lv + "."), true);
        return 1;
    }

    private static int xpCommand(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = wizard(c.getSource());
        if (p == null) return 0;
        addXp(p, IntegerArgumentType.getInteger(c, "amount"), rules(p));
        c.getSource().sendSuccess(() -> Component.literal("Gave Wizard experience."), true);
        return 1;
    }

    private static int points(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = wizard(c.getSource());
        if (p == null) return 0;
        WizardTree t = tree(p);
        t.addPoints(IntegerArgumentType.getInteger(c, "amount"));
        save(p, t);
        c.getSource().sendSuccess(() -> Component.literal("Gave Wizard points."), true);
        return 1;
    }

    private static int reset(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = wizard(src);
        if (p == null) return 0;
        p.setData(DateALiveMod.WIZARD_TREE, "");
        src.sendSuccess(() -> Component.literal("Wizard Tree back to level 1."), true);
        return 1;
    }

    private static int cool(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = wizard(src);
        if (p == null) return 0;
        p.setData(DateALiveMod.SUIT_HEAT, 0);
        p.setData(DateALiveMod.SUIT_LOCKED, false);
        p.setData(DateALiveMod.SUIT_OFFLINE, 0);
        p.setData(DateALiveMod.TERRITORY, -1);
        src.sendSuccess(() -> Component.literal("CR-Unit cooled, Territory restored."), true);
        return 1;
    }
}
