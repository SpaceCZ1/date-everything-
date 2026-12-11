package datealive;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Spirit progression in the game (the rules and the arithmetic are in {@link Progression} and {@link SpiritTree}):
 *  - which skills a player knows (SpiritAbilities asks), what a skill costs and how long it recharges (AbilityExecutor asks),
 *    paying for it, with an overdraw when she's short, and the experience she gets for it;
 *  - her max Reiryoku and how fast it comes back (SpiritStats and SpiritFormEvents ask);
 *  - the damage she deals and takes; her astral dress's tier, wearing out, tearing, mending, and its Reiryoku upkeep;
 *  - Spiritual Instability, its shockwaves, and how much the AST notice her;
 *  - the rules each player's game is told about, and the /spirit command for operators.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class SpiritProgress {
    private SpiritProgress() {}

    // =================================================================================================================
    // THE RULES IN FORCE
    // =================================================================================================================

    /** The rules as the server last told this game (a player's game doesn't have the server's config or gamerules). */
    static volatile Progression.Rules clientRules = Progression.Rules.DEFAULT;

    /** The rules in force where this player is: the server's own, or what it told the player's game. */
    public static Progression.Rules rules(Player player) {
        Level level = player.level();
        if (level.isClientSide() || !(level instanceof ServerLevel server)) return clientRules;
        return serverRules(server.getServer());
    }

    private static MinecraftServer cachedFor;
    private static int cachedTick = -1;
    private static Progression.Rules cached;

    /** The config's numbers with this world's gamerules (read once a tick: they're asked for many times in one). */
    public static Progression.Rules serverRules(MinecraftServer server) {
        if (server == cachedFor && server.getTickCount() == cachedTick && cached != null) return cached;
        GameRules g = server.getGameRules();
        Progression.Rules r = DateALiveConfig.progressionRules(g.getBoolean(DateALiveMod.PROGRESSION_RULE), g.getInt(DateALiveMod.XP_MULTIPLIER_RULE),
                g.getBoolean(DateALiveMod.OVERDRAW_RULE), g.getBoolean(DateALiveMod.DRESS_DAMAGE_RULE),
                g.getBoolean(DateALiveMod.SHOCKWAVE_RULE), g.getBoolean(DateALiveMod.CRATER_RULE));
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
            PacketDistributor.sendToPlayer(p, new ProgressRulesPayload(serverRules(p.getServer()).encode()));
        }
    }

    /** Every 5 seconds: if a gamerule or the config changed, every player's game is told. */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 100 != 0) return;
        String now = serverRules(server).encode();
        if (!now.equals(lastSent)) {
            lastSent = now;
            PacketDistributor.sendToAllPlayers(new ProgressRulesPayload(now));
        }
    }

    // =================================================================================================================
    // HER TREES
    // =================================================================================================================

    public static List<Progression.Power> powers(Player p) {
        return Progression.powers(p.getData(DateALiveMod.SPIRIT_TYPE), p.getData(DateALiveMod.SECONDARY_SPIRIT_TYPE), p.getData(DateALiveMod.TERTIARY_SPIRIT_TYPE),
                p.getData(DateALiveMod.SEALED_SPIRITS));
    }

    public static SpiritTree tree(Player p, String spirit) {
        return SpiritTree.of(p.getData(DateALiveMod.SPIRIT_TREES), spirit);
    }

    static void save(Player p, String spirit, SpiritTree tree) {
        p.setData(DateALiveMod.SPIRIT_TREES, SpiritTree.with(p.getData(DateALiveMod.SPIRIT_TREES), spirit, tree));
    }

    /** Her level in this spirit's tree (the top level when progression is off). */
    public static int level(Player p, String spirit) {
        Progression.Rules r = rules(p);
        return r.enabled() ? tree(p, spirit).level() : r.leveling().maxLevel();
    }

    /** Her ranks in an upgrade of this spirit's tree (all or none of them when progression is off). */
    public static int rank(Player p, String spirit, Progression.Branch b) {
        Progression.Rules r = rules(p);
        if (!r.enabled()) return r.offMaxesUpgrades() ? r.tree().maxRank() : 0;
        return tree(p, spirit).rank(b);
    }

    /** Her ranks in an upgrade over all her powers, each counted as much as it counts (her own fully, a partner's half...). */
    public static double bodyRank(Player p, Progression.Branch b) {
        double sum = 0, weights = 0;
        for (Progression.Power pw : powers(p)) {
            sum += pw.weight() * rank(p, pw.spirit(), b);
            weights += pw.weight();
        }
        return weights <= 0 ? 0 : sum / weights;
    }

    /** Whether she knows this skill of this spirit (always, when progression is off). */
    public static boolean knows(Player p, String spirit, String skill) {
        Progression.Rules r = rules(p);
        return !r.enabled() || tree(p, spirit).knows(spirit, skill, r.tree());
    }

    /** The share of this spirit's full Reiryoku she has (SpiritStats). */
    public static double reiryokuFactor(Player p, String spirit) {
        return Progression.reiryokuFactor(level(p, spirit), rank(p, spirit, Progression.Branch.CAPACITY), rules(p));
    }

    /** How often (ticks) she gets a Reiryoku back, with her recovery ranks (SpiritFormEvents). */
    public static int regenInterval(Player p, int baseTicks) {
        double m = Progression.multiplier(Progression.Branch.RECOVERY, bodyRank(p, Progression.Branch.RECOVERY), rules(p).tree());
        return Math.max(1, (int) Math.round(baseTicks / m));
    }

    // =================================================================================================================
    // PAYING FOR SKILLS
    // =================================================================================================================

    /** A skill's Reiryoku cost with the efficiency of the tree it belongs to, the difficulty (docs/40), and inverting (docs/42). */
    public static int cost(Player p, int cost, String skill) {
        String owner = Progression.owner(powers(p), skill);
        int c = owner == null ? cost : Progression.cost(cost, rank(p, owner, Progression.Branch.EFFICIENCY), rules(p).tree());
        return QliphaService.cost(p, Difficulty.cost(c, DifficultyService.factor(Difficulty.Category.SKILL_COST)));   // inverted: less (docs/42)
    }

    /**
     * Whether she can pay for this skill: with her Reiryoku, or with an overdraw when she's short (if the world allows it,
     * she isn't too unstable and it wouldn't leave her too hurt). Tells her why not. {@code cost} is the skill's own cost
     * (her efficiency is taken off here).
     */
    public static boolean canPay(Player p, int cost, String skill) {
        if (p.isCreative()) return true;
        int c = cost(p, cost, skill), have = ReiryokuPool.get(p);               // or Tensura's magicules (docs/41)
        if (have >= c) return true;
        int covered = Compat.coverable(p, c - have);                          // another mod's power pays what it can (docs/40)
        if (have + covered >= c) return true;
        String why = Progression.overdrawRefused(have + covered, c, p.getHealth(), p.getData(DateALiveMod.INSTABILITY), rules(p).overdraw());
        if (why == null) return true;
        p.displayClientMessage(Component.literal("§c" + why), true);
        return false;
    }

    /** Pays for a skill (after canPay said yes): her Reiryoku, and for what she's short, health and instability. Experience for
     *  the Reiryoku it used. Server side only. */
    public static void pay(Player p, int cost, String skill) {
        if (p.level().isClientSide()) return;
        int c = cost(p, cost, skill), have = ReiryokuPool.get(p);
        if (have >= c || p.isCreative()) {
            ReiryokuPool.spend(p, c);
        } else {
            int left = Compat.cover(p, c - have);                     // magicules first, with Tensura (docs/40)
            if (left > 0) overdraw(p, left);
            ReiryokuPool.set(p, 0);
        }
        giveXp(p, skill, Progression.xpForDrain(c, rules(p).leveling()));
    }

    /** Reiryoku a skill uses up as it goes (a song, an auto-dodge, the cannons, a ride; never overdrawn). False, and nothing
     *  taken, if she hasn't enough. */
    public static boolean drain(Player p, int amount, String skill) {
        int c = cost(p, amount, skill), have = ReiryokuPool.get(p);
        if (have < c) return false;
        if (!p.level().isClientSide()) {
            ReiryokuPool.spend(p, c);
            giveXp(p, skill, Progression.xpForDrain(c, rules(p).leveling()));
        }
        return true;
    }

    /** A skill was cast and starts recharging: experience for the use, and the recharge time with her casting speed. */
    public static int cast(Player p, String skill, int ticks) {
        Progression.Rules r = rules(p);
        giveXp(p, skill, Progression.xpForCast(0, r.leveling()));
        String owner = Progression.owner(powers(p), skill);
        int t = owner == null ? ticks : Progression.cooldown(ticks, rank(p, owner, Progression.Branch.CASTING), r.tree());
        return QliphaService.cooldown(p, Difficulty.ticks(t, DifficultyService.factor(Difficulty.Category.COOLDOWNS)));   // inverted: shorter (docs/42)
    }

    private static void overdraw(Player p, int shortBy) {
        Progression.OverdrawRules o = rules(p).overdraw();
        float hp = Progression.overdrawHealth(shortBy, o);
        p.setHealth(Math.max(1.0F, p.getHealth() - hp));
        // the Omnipotent Sephira Catalyst: overdraw builds no instability, it only costs health (docs/37)
        int gain = Westcott.instabilityGain(Progression.overdrawInstability(shortBy, o), WestcottService.gifts(p));
        int inst = Math.min(1000, p.getData(DateALiveMod.INSTABILITY) + gain);
        p.setData(DateALiveMod.INSTABILITY, inst);
        p.getPersistentData().putLong(OVERDRAW_AT, p.level().getGameTime());
        if (gain > 0) {
            p.addEffect(new MobEffectInstance(DateALiveMod.SPIRITUAL_INSTABILITY, 60, inst >= o.threshold() * 10 ? 1 : 0, false, false, true));
            p.displayClientMessage(Component.literal(String.format("§5Overdraw! §c-%.1f♥ §5Spiritual Instability %d%%", hp / 2.0F, inst / 10)), true);
        } else {
            p.displayClientMessage(Component.literal(String.format("§5Overdraw! §c-%.1f♥ §6(the Catalyst holds)", hp / 2.0F)), true);
        }
        if (p.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1.0, p.getZ(), 30, 0.4, 0.7, 0.4, 0.05);
            level.playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.8F, 1.4F);
        }
    }

    static final String OVERDRAW_AT = "datealive_overdraw_at";
    static final String HIT_AT = "datealive_dress_hit_at";
    static final String UPKEEP = "datealive_dress_upkeep";

    // =================================================================================================================
    // EXPERIENCE
    // =================================================================================================================

    /** Experience for the tree this skill belongs to; tells her about a new level (and a new dress tier). */
    public static void giveXp(Player p, String skill, int xp) {
        if (p.level().isClientSide() || xp <= 0) return;
        Progression.Rules r = rules(p);
        if (!r.enabled() || (p.isCreative() && !r.leveling().xpInCreative())) return;
        String owner = Progression.owner(powers(p), skill);
        if (owner == null) return;
        addXp(p, owner, Difficulty.gain(xp, DifficultyService.factor(Difficulty.Category.EXPERIENCE)), r);
    }

    static void addXp(Player p, String spirit, int xp, Progression.Rules r) {
        SpiritTree t = tree(p, spirit);
        int before = t.level(), pointsBefore = t.points();
        int gained = t.addXp(xp, r.leveling());
        save(p, spirit, t);
        if (gained > 0) leveledUp(p, spirit, before, t, t.points() - pointsBefore, r);
    }

    private static void leveledUp(Player p, String spirit, int before, SpiritTree t, int points, Progression.Rules r) {
        p.sendSystemMessage(Component.literal("§d✦ " + name(spirit) + " reached level " + t.level() + "! §e+" + points + (points == 1 ? " point" : " points")
                + " §7(quick wheel: Spirit Tree, to spend them)"));
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.2F);
        if (p.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.0, p.getZ(), 25, 0.4, 0.8, 0.4, 0.06);
        Progression.Tier was = Progression.tier(before, r.dress()), now = Progression.tier(t.level(), r.dress());
        if (now != was && spirit.equals(p.getData(DateALiveMod.SPIRIT_TYPE))) {
            p.sendSystemMessage(Component.literal("§d✦ Your " + AstralDresses.kind(spirit) + " grows: §f" + now.title + " tier§d. It protects more, "
                    + "but it's easier for the AST to notice and costs more Reiryoku to keep."));
            p.setData(DateALiveMod.DRESS_INTEGRITY, -1);          // the new tier's full integrity
        }
    }

    static String name(String spirit) {
        return spirit == null || spirit.isEmpty() ? "" : spirit.substring(0, 1).toUpperCase() + spirit.substring(1);
    }

    // =================================================================================================================
    // THE TREE SCREEN'S REQUESTS
    // =================================================================================================================

    /** Learn a skill or buy an upgrade rank in one of her trees (from SpiritTreeActionPayload). */
    static void act(ServerPlayer p, String spirit, boolean learn, String what) {
        if (powers(p).stream().noneMatch(pw -> pw.spirit().equals(spirit))) return;
        Progression.Rules r = rules(p);
        SpiritTree t = tree(p, spirit);
        SpiritTree.Result res;
        String done;
        if (learn) {
            res = t.learn(spirit, what, r);
            done = "Learned " + what + "!";
        } else {
            Progression.Branch b = Progression.Branch.of(what);
            res = t.upgrade(b, r);
            done = b == null ? "" : b.title + " rank " + t.rank(b) + "!";
        }
        if (res != SpiritTree.Result.OK) {
            p.displayClientMessage(Component.literal("§c" + res.message), true);
            return;
        }
        save(p, spirit, t);
        p.displayClientMessage(Component.literal("§d" + done), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.3F);
    }

    // =================================================================================================================
    // DAMAGE
    // =================================================================================================================

    /** Her attack and defense upgrades, and her dress wearing out (after the dodges, which cancel a hit first). */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        float amount = event.getAmount();
        if (event.getSource().getEntity() instanceof Player attacker && attacker != victim && SpiritAbilities.isSpiritUser(attacker)) {
            double rank = bodyRank(attacker, Progression.Branch.ATTACK);
            if (rank > 0) amount *= (float) Progression.multiplier(Progression.Branch.ATTACK, rank, rules(attacker).tree());
        }
        if (victim instanceof Player p && SpiritAbilities.isSpiritUser(p)) {
            double rank = bodyRank(p, Progression.Branch.DEFENSE);
            if (rank > 0) amount *= (float) Progression.multiplier(Progression.Branch.DEFENSE, rank, rules(p).tree());
            wearDress(p, amount);
        }
        event.setAmount(amount);
    }

    // =================================================================================================================
    // THE ASTRAL DRESS
    // =================================================================================================================

    /** Whether she's wearing her dress: a transformed True Spirit (a Shido has none). */
    public static boolean dressed(Player p) {
        return p.getData(DateALiveMod.IS_TRANSFORMED) && p.getData(DateALiveMod.SEALED_SPIRITS).isEmpty()
                && AstralDressItem.pieces(p.getData(DateALiveMod.SPIRIT_TYPE)) != null;
    }

    public static Progression.Tier tier(Player p) {
        Progression.Rules r = rules(p);
        return Progression.tier(level(p, p.getData(DateALiveMod.SPIRIT_TYPE)), r.dress());
    }

    public static boolean torn(Player p) {
        return p.getData(DateALiveMod.DRESS_REPAIR) > 0;
    }

    public static int maxIntegrity(Player p) {
        return rules(p).dress().integrity()[tier(p).ordinal()];
    }

    /** Her dress's integrity now (-1 stored means full). */
    public static int integrity(Player p) {
        int i = p.getData(DateALiveMod.DRESS_INTEGRITY), max = maxIntegrity(p);
        return i < 0 ? max : Math.min(i, max);
    }

    /** How the dress she's wearing looks and protects now (SpiritFormEvents.dressUp, every tick). */
    public static void dressLook(Player p, ItemStack piece) {
        if (!(piece.getItem() instanceof AstralDressItem dress)) return;
        Progression.Tier tier = tier(p);
        boolean torn = torn(p);
        dress.look(piece, tier, torn, Progression.armorPercent(tier, torn, rules(p).dress()));
    }

    static void wearDress(Player p, float damage) {
        Progression.DressRules d = rules(p).dress();
        if (!d.damage() || p.isCreative() || !dressed(p) || torn(p) || damage <= 0) return;
        p.getPersistentData().putLong(HIT_AT, p.level().getGameTime());
        int left = integrity(p) - Progression.wear(damage, d);
        if (left > 0) {
            p.setData(DateALiveMod.DRESS_INTEGRITY, left);
            return;
        }
        p.setData(DateALiveMod.DRESS_INTEGRITY, 0);
        p.setData(DateALiveMod.DRESS_REPAIR, Math.max(20, d.repairSeconds() * 20));
        String spirit = p.getData(DateALiveMod.SPIRIT_TYPE);
        p.sendSystemMessage(Component.literal("§c✦ Your " + AstralDresses.kind(spirit) + " is torn! §7It protects far less until it has mended ("
                + d.repairSeconds() + "s, " + d.repairCost() + " Reiryoku a second)."));
        if (p.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.0, p.getZ(), 40, 0.5, 0.8, 0.5, 0.2);
            level.playSound(null, p.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0F, 0.7F);
        }
    }

    /** Every second: a torn dress mends (for Reiryoku), a worn one mends a little on its own. */
    static void dressSecond(Player p, Progression.Rules r, long now) {
        Progression.DressRules d = r.dress();
        int repair = p.getData(DateALiveMod.DRESS_REPAIR);
        if (repair > 0) {
            int have = ReiryokuPool.get(p);
            if (!p.isCreative() && have < d.repairCost()) {
                if (dressed(p) && p.tickCount % 200 == 0) p.displayClientMessage(Component.literal("§7Your dress waits for Reiryoku to mend."), true);
                return;
            }
            if (!p.isCreative()) ReiryokuPool.spend(p, d.repairCost());
            repair = Math.max(0, repair - 20);
            p.setData(DateALiveMod.DRESS_REPAIR, repair);
            if (dressed(p) && p.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.0, p.getZ(), 4, 0.4, 0.6, 0.4, 0.05);
            }
            if (repair == 0) {
                p.setData(DateALiveMod.DRESS_INTEGRITY, -1);
                if (dressed(p)) {
                    p.displayClientMessage(Component.literal("§d✦ Your " + AstralDresses.kind(p.getData(DateALiveMod.SPIRIT_TYPE)) + " has mended."), true);
                    p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
                }
            }
            return;
        }
        int i = p.getData(DateALiveMod.DRESS_INTEGRITY);
        if (i < 0) return;
        int max = maxIntegrity(p);
        if (i >= max) {
            p.setData(DateALiveMod.DRESS_INTEGRITY, -1);
            return;
        }
        long hit = p.getPersistentData().getLong(HIT_AT);
        if (now - hit >= d.mendDelay() * 20L) p.setData(DateALiveMod.DRESS_INTEGRITY, Math.min(max, i + d.mendPerSecond()) >= max ? -1 : i + d.mendPerSecond());
    }

    /** Every second while she's wearing her dress: its upkeep (Reiryoku per minute, by tier). Counted in sixtieths of a
     *  Reiryoku, so a minute takes exactly the upkeep. */
    static void upkeepSecond(Player p, Progression.Rules r) {
        if (!dressed(p) || p.isCreative()) return;
        int owed = p.getPersistentData().getInt(UPKEEP) + r.dress().upkeep()[tier(p).ordinal()];
        int whole = owed / 60;
        if (whole > 0) {
            ReiryokuPool.spend(p, whole);
            owed -= whole * 60;
        }
        p.getPersistentData().putInt(UPKEEP, owed);
    }

    /** How much of the AST alert her own activity raises: her dress's tier (transforming and using skills only). */
    public static double detectability(Player p, AstAlert.Cause cause) {
        if ((cause != AstAlert.Cause.TRANSFORM && cause != AstAlert.Cause.ABILITY) || AstralDressItem.pieces(p.getData(DateALiveMod.SPIRIT_TYPE)) == null
                || !p.getData(DateALiveMod.SEALED_SPIRITS).isEmpty()) return 1.0;
        return rules(p).dress().detect()[tier(p).ordinal()] / 100.0;
    }

    // =================================================================================================================
    // SPIRITUAL INSTABILITY
    // =================================================================================================================

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        Progression.Rules r = rules(p);
        long now = p.level().getGameTime();
        instabilitySecond(p, r, now);
        dressSecond(p, r, now);
        upkeepSecond(p, r);
    }

    static void instabilitySecond(ServerPlayer p, Progression.Rules r, long now) {
        int inst = p.getData(DateALiveMod.INSTABILITY);
        if (inst <= 0) return;
        Progression.OverdrawRules o = r.overdraw();
        int since = (int) Math.min(Integer.MAX_VALUE, (now - p.getPersistentData().getLong(OVERDRAW_AT)) / 20);
        int after = Progression.decay(inst, since, o);
        if (after != inst) p.setData(DateALiveMod.INSTABILITY, after);
        if (after <= 0) {
            p.removeEffect(DateALiveMod.SPIRITUAL_INSTABILITY);
            return;
        }
        boolean high = after >= o.threshold() * 10;
        p.addEffect(new MobEffectInstance(DateALiveMod.SPIRITUAL_INSTABILITY, 50, high ? 1 : 0, false, false, true));
        if (Progression.unstable(after, o) && p.getRandom().nextInt(100) < o.chance()) shockwave(p, o);
    }

    /** A small spacequake around her: it throws back and hurts everything near, hurts her a little, and (if the world allows
     *  it) leaves a small crater. */
    static void shockwave(ServerPlayer p, Progression.OverdrawRules o) {
        ServerLevel level = p.serverLevel();
        Vec3 c = p.position();
        level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 0.5, c.z, 3, 0.6, 0.3, 0.6, 0.0);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y + 1.0, c.z, 80, o.radius() / 2.0, 0.6, o.radius() / 2.0, 0.2);
        level.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9F, 1.5F);
        double r = o.radius();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c.x - r, c.y - r, c.z - r, c.x + r, c.y + r, c.z + r))) {
            if (e == p || e.distanceToSqr(c) > r * r) continue;
            e.hurt(p.damageSources().indirectMagic(p, p), o.damage());
            Vec3 away = e.position().subtract(c);
            double len = Math.max(0.3, away.length());
            e.push(away.x / len * 0.9, 0.45, away.z / len * 0.9);
            e.hurtMarked = true;
        }
        if (o.selfDamage() > 0) p.hurt(p.damageSources().magic(), o.selfDamage());
        p.displayClientMessage(Component.literal("§5✦ Your unstable Reiryoku tears at space!"), true);
        if (o.craters() && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) && o.craterRadius() > 0) {
            float hardest = o.maxHardness() / 10.0F;
            BlockCarver.schedule(level, p.blockPosition().below(), o.craterRadius(), 1.4D, (pos, state, distSq, random) -> {
                if (state.isAir() || !state.getFluidState().isEmpty() || level.getBlockEntity(pos) != null) return null;   // never chests
                float hard = state.getDestroySpeed(level, pos);
                if (hard < 0 || hard > hardest || state.getBlock() == DateALiveMod.SPACEQUAKE_SHELTER.get()) return null;
                return random.nextFloat() < 0.85F ? Blocks.AIR.defaultBlockState() : null;
            });
        }
    }

    // =================================================================================================================
    // /spirit (operators)
    // =================================================================================================================

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("spirit").requires(s -> s.hasPermission(2))
                .then(Commands.literal("info").executes(c -> info(c.getSource())))
                .then(Commands.literal("level").then(Commands.argument("level", IntegerArgumentType.integer(1, 1000))
                        .executes(c -> setLevel(c, null))
                        .then(Commands.argument("spirit", StringArgumentType.word()).executes(c -> setLevel(c, StringArgumentType.getString(c, "spirit"))))))
                .then(Commands.literal("xp").then(Commands.argument("amount", IntegerArgumentType.integer(1, 1000000))
                        .executes(c -> giveXp(c, null))
                        .then(Commands.argument("spirit", StringArgumentType.word()).executes(c -> giveXp(c, StringArgumentType.getString(c, "spirit"))))))
                .then(Commands.literal("points").then(Commands.argument("amount", IntegerArgumentType.integer(1, 1000))
                        .executes(c -> givePoints(c, null))
                        .then(Commands.argument("spirit", StringArgumentType.word()).executes(c -> givePoints(c, StringArgumentType.getString(c, "spirit"))))))
                .then(Commands.literal("reset")
                        .executes(c -> reset(c, null))
                        .then(Commands.argument("spirit", StringArgumentType.word()).executes(c -> reset(c, StringArgumentType.getString(c, "spirit")))))
                .then(Commands.literal("calm").executes(c -> calm(c.getSource()))));
    }

    /** The spirit a command means: the one named, or her first power. */
    private static String which(ServerPlayer p, String named) {
        List<Progression.Power> pw = powers(p);
        if (named != null) return pw.stream().anyMatch(x -> x.spirit().equals(named)) ? named : null;
        return pw.isEmpty() ? null : pw.get(0).spirit();
    }

    private static int info(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        List<Progression.Power> pw = powers(p);
        if (pw.isEmpty()) {
            src.sendFailure(Component.literal("You have no spirit powers."));
            return 0;
        }
        Progression.Rules r = rules(p);
        StringBuilder sb = new StringBuilder("Progression " + (r.enabled() ? "on" : "off") + ".");
        for (Progression.Power x : pw) {
            SpiritTree t = tree(p, x.spirit());
            sb.append("\n").append(name(x.spirit())).append(": level ").append(t.level()).append(", ").append(t.xp()).append("/")
                    .append(Progression.xpToNext(t.level(), r.leveling())).append(" XP, ").append(t.points()).append(" points");
        }
        sb.append("\nDress: ").append(tier(p).title).append(" tier, ").append(torn(p) ? "torn" : integrity(p) + "/" + maxIntegrity(p))
                .append(". Instability ").append(p.getData(DateALiveMod.INSTABILITY) / 10).append("%.");
        String text = sb.toString();
        src.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int setLevel(CommandContext<CommandSourceStack> c, String named) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String spirit = which(p, named);
        if (spirit == null) { c.getSource().sendFailure(Component.literal("Not one of your spirit powers.")); return 0; }
        Progression.Rules r = rules(p);
        SpiritTree t = tree(p, spirit);
        t.setLevel(IntegerArgumentType.getInteger(c, "level"), spirit, r);
        save(p, spirit, t);
        p.setData(DateALiveMod.DRESS_INTEGRITY, -1);
        int lv = t.level();
        c.getSource().sendSuccess(() -> Component.literal(name(spirit) + " is now level " + lv + "."), true);
        return 1;
    }

    private static int giveXp(CommandContext<CommandSourceStack> c, String named) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String spirit = which(p, named);
        if (spirit == null) { c.getSource().sendFailure(Component.literal("Not one of your spirit powers.")); return 0; }
        addXp(p, spirit, IntegerArgumentType.getInteger(c, "amount"), rules(p));
        c.getSource().sendSuccess(() -> Component.literal("Gave " + name(spirit) + " experience."), true);
        return 1;
    }

    private static int givePoints(CommandContext<CommandSourceStack> c, String named) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String spirit = which(p, named);
        if (spirit == null) { c.getSource().sendFailure(Component.literal("Not one of your spirit powers.")); return 0; }
        SpiritTree t = tree(p, spirit);
        t.addPoints(IntegerArgumentType.getInteger(c, "amount"));
        save(p, spirit, t);
        c.getSource().sendSuccess(() -> Component.literal("Gave " + name(spirit) + " points."), true);
        return 1;
    }

    private static int reset(CommandContext<CommandSourceStack> c, String named) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String spirit = which(p, named);
        if (spirit == null) { c.getSource().sendFailure(Component.literal("Not one of your spirit powers.")); return 0; }
        save(p, spirit, SpiritTree.fresh());
        p.setData(DateALiveMod.DRESS_INTEGRITY, -1);
        c.getSource().sendSuccess(() -> Component.literal(name(spirit) + "'s tree is back to level 1."), true);
        return 1;
    }

    private static int calm(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        p.setData(DateALiveMod.INSTABILITY, 0);
        p.setData(DateALiveMod.DRESS_REPAIR, 0);
        p.setData(DateALiveMod.DRESS_INTEGRITY, -1);
        p.removeEffect(DateALiveMod.SPIRITUAL_INSTABILITY);
        src.sendSuccess(() -> Component.literal("Instability gone, dress mended."), true);
        return 1;
    }

    /** Which piece an armor slot holds. */
    static Progression.Piece piece(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> Progression.Piece.HEAD;
            case LEGS -> Progression.Piece.LEGS;
            case FEET -> Progression.Piece.FEET;
            default -> Progression.Piece.CHEST;
        };
    }
}
