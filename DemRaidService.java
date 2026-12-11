package datealive;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * DEM hunting spirits and Shidos (the numbers are DemThreat's). Sealing spirits, harvesting fissures, killing DEM's units and
 * clearing their wrecks raise your Threat; it fades once you lie low. With enough stars, DEM warn over the radio and, a little
 * later, send a strike team in waves (Bandersnatch in drop pods, then a Nibelcol swarm, then Adepti) at your Base Core, at one of
 * your Fissure Extractors, or at you. Beat them all and you salvage their gear; hold out and they withdraw; let them breach your
 * core and they take Reiryoku and knock it offline.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class DemRaidService {
    private DemRaidService() {}

    /** How long a Fissure Extractor counts as at work after it last harvested. */
    static final long EXTRACTOR_ACTIVE_TICKS = 2400;

    static final class Raid {
        final UUID player;
        final DemThreat.Target target;
        final ResourceKey<Level> dimension;
        BlockPos point;
        final long warnedAt, startAt;
        long startedAt = -1;
        int stars;
        DemThreat.Squad squad;
        final List<Integer> waves = new ArrayList<>();
        int nextWave;
        final List<UUID> units = new ArrayList<>();
        final Map<UUID, Integer> pods = new HashMap<>();
        int outpost;
        boolean playerDown;
        ServerBossEvent bar;

        Raid(UUID player, DemThreat.Target target, ResourceKey<Level> dimension, BlockPos point, long warnedAt, long startAt) {
            this.player = player;
            this.target = target;
            this.dimension = dimension;
            this.point = point.immutable();
            this.warnedAt = warnedAt;
            this.startAt = startAt;
        }

        boolean started() {
            return startedAt >= 0;
        }
    }

    private static final Map<UUID, Raid> RAIDS = new HashMap<>();
    /** Each owner's Fissure Extractors, and when each last harvested. Not saved: it only says how many are at work now. */
    private static final Map<UUID, Map<String, Long>> EXTRACTORS = new HashMap<>();
    /** What each player's stars widget last showed (so it's only sent when it changes). */
    private static final Map<UUID, DemThreatPayload> SHOWN = new HashMap<>();
    /** When each player last gained a star (the widget flashes). */
    private static final Map<UUID, Long> FLASH = new HashMap<>();

    // =================================================================================================================
    // RULES IN FORCE
    // =================================================================================================================

    static boolean threatOn(MinecraftServer server) {
        return DateALiveConfig.threatRules().enabled() && server.getGameRules().getBoolean(DateALiveMod.DEM_THREAT_RULE);
    }

    static boolean raidsOn(MinecraftServer server) {
        return threatOn(server) && DateALiveConfig.raidRules().enabled() && server.getGameRules().getBoolean(DateALiveMod.DEM_RAIDS_RULE);
    }

    /** Who DEM care about: a spirit (her crystal, a Resonance partner's power) or a Shido (spirits sealed in him), in survival. */
    public static boolean eligible(ServerPlayer p) {
        return p != null && WizardProgress.hasSpiritPowers(p) && !p.isCreative() && !p.isSpectator();
    }

    public static DemThreat.Meter meter(ServerPlayer p) {
        return DemThreatData.get(p.getServer()).of(p.getUUID());
    }

    public static int threatOf(ServerPlayer p) {
        return p.getServer() == null ? 0 : meter(p).level();
    }

    public static int starsOf(ServerPlayer p) {
        return p.getServer() == null ? 0 : meter(p).stars(DateALiveConfig.threatRules());
    }

    // =================================================================================================================
    // RAISING THREAT
    // =================================================================================================================

    public static void raise(ServerPlayer p, DemThreat.Cause cause) {
        if (p == null || p.getServer() == null) return;
        raise(p, DemThreat.amount(cause, DateALiveConfig.threatRules()));
    }

    /** Raises it by an amount (fractions add up); a star gained is announced. */
    public static void raise(ServerPlayer p, double amount) {
        if (p == null || p.getServer() == null || !threatOn(p.getServer()) || !eligible(p)) return;
        amount *= DifficultyService.factor(Difficulty.Category.ATTENTION) * Compat.attention(p);      // docs/40
        DemThreat.ThreatRules r = DateALiveConfig.threatRules();
        DemThreatData data = DemThreatData.get(p.getServer());
        int gained = data.of(p.getUUID()).raise(amount, p.level().getGameTime(), r);
        data.changed();
        if (gained > 0) starGained(p, gained, r);
        sync(p, false);
    }

    private static void starGained(ServerPlayer p, int stars, DemThreat.ThreatRules r) {
        FLASH.put(p.getUUID(), p.level().getGameTime());
        if (stars >= 1) ModAdvancements.award(p, "dem_noticed");
        if (stars >= DemThreat.STARS) ModAdvancements.award(p, "dem_most_wanted");
        if (!r.warnings()) return;
        String who = p.getName().getString();
        String line = switch (stars) {
            case 1 -> "\"Reiryoku signature logged: " + who + ". Open a file.\"";
            case 2 -> "\"" + who + " is now a target. Strike teams on standby.\"";
            case 3 -> "\"Priority target: " + who + ". Deploy the Nibelcol.\"";
            case 4 -> "\"" + who + " is a high-value target. Adepti authorized.\"";
            default -> "\"All units: " + who + " is our most wanted. Bring them in.\"";
        };
        boolean show = DemThreat.visible(r.display(), p.getServer().getGameRules().getBoolean(DateALiveMod.DEM_THREAT_VISIBLE_RULE));
        p.sendSystemMessage(Component.literal("§5[DEM] Intercepted: " + line + (show ? " §d" + DemThreat.starText(stars) : "")));
        p.playNotifySound(SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.0F, 0.6F);
    }

    /**
     * A Fissure Extractor harvested {@code amount} Reiryoku for its owner: their Threat rises, the more so the more Extractors they
     * have at work.
     */
    public static void harvested(Level level, BlockPos extractor, UUID owner, int amount) {
        if (owner == null || amount <= 0 || !(level instanceof ServerLevel sl) || sl.getServer() == null) return;
        long now = level.getGameTime();
        Map<String, Long> mine = EXTRACTORS.computeIfAbsent(owner, k -> new HashMap<>());
        mine.put(level.dimension().location() + "@" + extractor.asLong(), now);
        mine.values().removeIf(t -> now - t > EXTRACTOR_ACTIVE_TICKS);
        ServerPlayer p = sl.getServer().getPlayerList().getPlayer(owner);
        if (p == null) return;                                             // DEM only notice what they see you doing
        raise(p, DemThreat.fissureThreat(amount, mine.size(), DateALiveConfig.threatRules()));
    }

    /** How many of a player's Extractors are at work. */
    public static int extractorsAtWork(UUID owner, long now) {
        Map<String, Long> mine = EXTRACTORS.get(owner);
        if (mine == null) return 0;
        int n = 0;
        for (long t : mine.values()) if (now - t <= EXTRACTOR_ACTIVE_TICKS) n++;
        return n;
    }

    /** A wreck's guard is down: everyone near who DEM care about is noticed. */
    public static void wreckCleared(ServerLevel level, BlockPos core, double radius) {
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(core.getX() + 0.5, core.getY() + 0.5, core.getZ() + 0.5) <= radius * radius) raise(p, DemThreat.Cause.WRECK_CLEARED);
        }
    }

    // =================================================================================================================
    // EVERY SECOND
    // =================================================================================================================

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int tick = server.getTickCount();
        if (tick % 20 != 0) return;
        DemThreatData data = DemThreatData.get(server);
        DemThreat.ThreatRules t = DateALiveConfig.threatRules();

        if (tick % 1200 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (data.of(p.getUUID()).decay(p.level().getGameTime(), RAIDS.containsKey(p.getUUID()), t)) data.changed();
            }
        }

        for (Raid raid : new ArrayList<>(RAIDS.values())) step(server, raid);

        if (raidsOn(server)) {
            DemThreat.RaidRules r = DateALiveConfig.raidRules();
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (RAIDS.containsKey(p.getUUID()) || !eligible(p)) continue;
                long now = p.level().getGameTime();
                DemThreat.Meter m = data.of(p.getUUID());
                if (!m.raidDue(now, t, r)) continue;
                if (r.overworldOnly() && p.level().dimension() != Level.OVERWORLD) continue;
                if (warn(p, m.stars(t), r, false) != null) data.changed();
            }
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) sync(p, false);
    }

    /** Picks where the raid goes and warns the player (null: nowhere to go, they wait). */
    static Raid warn(ServerPlayer p, int stars, DemThreat.RaidRules r, boolean forced) {
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        DemThreatData data = DemThreatData.get(p.getServer());
        BlockPos base = activeBase(p, data);
        double baseDist = base == null ? -1 : Math.sqrt(p.distanceToSqr(base.getX() + 0.5, base.getY() + 0.5, base.getZ() + 0.5));
        BlockPos outpost = nearestOutpost(p, r.outpostRadius());
        double outpostDist = outpost == null ? -1 : Math.sqrt(p.distanceToSqr(outpost.getX() + 0.5, outpost.getY() + 0.5, outpost.getZ() + 0.5));
        DemThreat.Target where = DemThreat.where(baseDist, outpostDist, r);
        if (where == null && forced) where = DemThreat.Target.PLAYER;
        if (where == null) return null;
        BlockPos point = switch (where) {
            case BASE -> base;
            case OUTPOST -> outpost;
            case PLAYER -> p.blockPosition();
        };
        Raid raid = new Raid(p.getUUID(), where, level.dimension(), point, now, now + Math.max(0, r.warningSeconds()) * 20L);
        raid.stars = Math.max(Math.max(1, r.minStars()), stars);
        raid.outpost = Math.max(1, DateALiveConfig.baseRules().integrity() / 2);
        RAIDS.put(p.getUUID(), raid);
        data.of(p.getUUID()).raidStarted(now);
        data.changed();
        if (DateALiveConfig.threatRules().warnings()) {
            String at = switch (where) {
                case BASE -> "their base";
                case OUTPOST -> "a fissure outpost";
                case PLAYER -> "their position";
            };
            p.sendSystemMessage(Component.literal("§5[DEM] Intercepted: \"" + DemThreat.label(raid.stars).substring(0, 1).toUpperCase()
                    + DemThreat.label(raid.stars).substring(1) + " " + p.getName().getString() + " located at " + at + ". Strike team launching, ETA "
                    + Math.max(0, r.warningSeconds()) + " seconds.\""));
            p.playNotifySound(SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 2.0F, 0.8F);
        }
        sync(p, true);
        return raid;
    }

    /** The player's Base Core, if it's whole, online, in their world and loaded. */
    static BlockPos activeBase(ServerPlayer p, DemThreatData data) {
        DemThreatData.Base b = data.base(p.getUUID());
        if (b == null || !b.dimension().equals(p.level().dimension().location().toString())) return null;
        if (!b.online(p.level().getGameTime()) || !p.level().isLoaded(b.pos())) return null;
        return p.level().getBlockEntity(b.pos()) instanceof BaseCoreBlockEntity ? b.pos() : null;
    }

    /** The player's nearest Fissure Extractor within that radius. */
    static BlockPos nearestOutpost(ServerPlayer p, double radius) {
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos at : PowerIndex.near(DemUnits.EXTRACTORS, p.level(), p.blockPosition(), radius)) {
            if (!(p.level().getBlockEntity(at) instanceof ReiryokuExtractorBlockEntity e) || !p.getUUID().equals(e.owner())) continue;
            double d = p.distanceToSqr(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5);
            if (d < bestD) {
                bestD = d;
                best = at;
            }
        }
        return best;
    }

    // =================================================================================================================
    // A RAID
    // =================================================================================================================

    static void step(MinecraftServer server, Raid raid) {
        ServerPlayer player = server.getPlayerList().getPlayer(raid.player);
        ServerLevel level = server.getLevel(raid.dimension);
        if (player == null || level == null) {
            end(server, raid, DemThreat.Outcome.CALLED_OFF);
            return;
        }
        long now = level.getGameTime();
        DemThreat.RaidRules r = DateALiveConfig.raidRules();
        if (!raid.started()) {
            if (away(player, raid, r, level)) {
                end(server, raid, DemThreat.Outcome.CALLED_OFF);
                return;
            }
            if (now < raid.startAt) return;
            start(level, player, raid, r, now);
        }
        if (raid.target == DemThreat.Target.PLAYER && player.isAlive() && player.level() == level) raid.point = player.blockPosition();

        // the waves, as they come due
        long waveTicks = Math.max(0, r.waveSeconds()) * 20L;
        while (raid.nextWave < raid.waves.size() && now >= raid.startedAt + raid.nextWave * waveTicks) {
            spawnWave(level, player, raid, raid.waves.get(raid.nextWave));
            raid.nextWave++;
        }

        int alive = direct(level, player, raid);
        for (int load : raid.pods.values()) alive += load;
        int integrity = integrity(level, raid);
        boolean allSpawned = raid.nextWave >= raid.waves.size() && raid.pods.isEmpty();
        DemThreat.Outcome outcome = DemThreat.check(allSpawned, alive, integrity, raid.playerDown, away(player, raid, r, level), now - raid.startedAt, r);

        if (raid.bar != null) {
            int total = Math.max(1, raid.squad.total());
            raid.bar.setProgress(Math.max(0F, Math.min(1F, (float) alive / total)));
            String core = integrity >= 0 ? " · " + (raid.target == DemThreat.Target.BASE ? "Base Core " : "Outpost ")
                    + Math.round(100.0 * integrity / Math.max(1, maxIntegrity(raid))) + "%" : "";
            raid.bar.setName(Component.literal("DEM Strike Team: " + alive + " left" + core));
        }
        if (outcome != null) end(server, raid, outcome);
    }

    /** The player went out of reach: another world, or past the leash (a dead player isn't away: they may be about to respawn). */
    static boolean away(ServerPlayer player, Raid raid, DemThreat.RaidRules r, ServerLevel level) {
        if (player.level() != level) return true;
        if (!player.isAlive()) return false;
        double leash = r.leashRadius();
        return player.distanceToSqr(raid.point.getX() + 0.5, raid.point.getY() + 0.5, raid.point.getZ() + 0.5) > leash * leash;
    }

    static int maxIntegrity(Raid raid) {
        int full = Math.max(1, DateALiveConfig.baseRules().integrity());
        return raid.target == DemThreat.Target.OUTPOST ? Math.max(1, full / 2) : full;
    }

    /** The core's or outpost's integrity now (0: gone or breached), or -1 for a raid on the player. */
    static int integrity(ServerLevel level, Raid raid) {
        return switch (raid.target) {
            case BASE -> level.getBlockEntity(raid.point) instanceof BaseCoreBlockEntity core ? core.integrity() : 0;
            case OUTPOST -> level.getBlockEntity(raid.point) instanceof ReiryokuExtractorBlockEntity ? Math.max(0, raid.outpost) : 0;
            case PLAYER -> -1;
        };
    }

    static void start(ServerLevel level, ServerPlayer player, Raid raid, DemThreat.RaidRules r, long now) {
        raid.startedAt = now;
        DemThreat.SquadRules sq = DateALiveConfig.squadRules();
        boolean named = level.getGameRules().getBoolean(DateALiveMod.DEM_NAMED_RULE);
        raid.squad = DemThreat.squad(raid.stars, sq, r.minStars(), level.random.nextInt(100), named, level.random.nextBoolean());
        raid.waves.addAll(raid.squad.waves());
        raid.bar = new ServerBossEvent(Component.literal("DEM Strike Team"), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
        raid.bar.setProgress(1.0F);
        raid.bar.addPlayer(player);
        player.sendSystemMessage(Component.literal("§5[DEM] \"Strike team, engage.\" §d" + raid.squad.total() + " units inbound"
                + (raid.target == DemThreat.Target.BASE ? ": defend your Base Core!" : raid.target == DemThreat.Target.OUTPOST ? ": defend your outpost!" : "!")));
        level.playSound(null, raid.point, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.6F, 1.6F);
    }

    static void spawnWave(ServerLevel level, ServerPlayer player, Raid raid, int wave) {
        BlockPos at = raid.point;
        switch (wave) {
            case 0 -> {
                int[] loads = DemThreat.podLoads(raid.squad.bandersnatch(), raid.squad.pods());
                for (int load : loads) {
                    if (load <= 0) continue;
                    Vec3 spot = around(level, at, 8, 16);
                    DemDropPodEntity pod = DateALiveMod.DEM_DROP_POD.get().create(level);
                    if (pod == null) continue;
                    double y = Math.min(level.getMaxBuildHeight() - 4, at.getY() + 45);
                    pod.setPos(spot.x, y, spot.z);
                    pod.setup(raid.player, load, at);
                    level.addFreshEntity(pod);
                    raid.pods.put(pod.getUUID(), load);
                }
                player.sendSystemMessage(Component.literal("§5[DEM] §dDrop pods incoming!"));
            }
            case 1 -> {
                for (int i = 0; i < raid.squad.nibelcol(); i++) {
                    NibelcolEntity n = DateALiveMod.NIBELCOL.get().create(level);
                    if (n == null) continue;
                    Vec3 spot = around(level, at, 10, 18).add(0, 8 + level.random.nextInt(6), 0);
                    n.setPos(spot.x, spot.y, spot.z);
                    n.finalizeSpawn(level, level.getCurrentDifficultyAt(n.blockPosition()), MobSpawnType.EVENT, null);
                    enlist(level, raid, n, player);
                    level.sendParticles(ParticleTypes.SQUID_INK, spot.x, spot.y + 0.8, spot.z, 12, 0.4, 0.6, 0.4, 0.05);
                }
                level.playSound(null, at, SoundEvents.PHANTOM_SWOOP, SoundSource.HOSTILE, 2.0F, 0.7F);
                player.sendSystemMessage(Component.literal("§5[DEM] §dA Nibelcol swarm tears through the sky!"));
            }
            default -> {
                for (int i = 0; i < raid.squad.adeptus(); i++) {
                    AdeptusWizardEntity a = DateALiveMod.ADEPTUS_WIZARD.get().create(level);
                    if (a == null) continue;
                    a.setRank(3 + level.random.nextInt(8), null);
                    Vec3 spot = around(level, at, 26, 34).add(0, 18, 0);
                    a.setPos(spot.x, spot.y, spot.z);
                    a.finalizeSpawn(level, level.getCurrentDifficultyAt(a.blockPosition()), MobSpawnType.EVENT, null);
                    enlist(level, raid, a, player);
                }
                DemThreat.Named n = raid.squad.named();
                if (n != null) {
                    AdeptusWizardEntity a = DateALiveMod.ADEPTUS_WIZARD.get().create(level);
                    if (a != null) {
                        a.setRank(n.rank, n);
                        Vec3 spot = around(level, at, 30, 32).add(0, 20, 0);
                        a.setPos(spot.x, spot.y, spot.z);
                        a.finalizeSpawn(level, level.getCurrentDifficultyAt(a.blockPosition()), MobSpawnType.EVENT, null);
                        enlist(level, raid, a, player);
                        player.sendSystemMessage(Component.literal("§5[DEM] " + n.title + ": §d" + (n == DemThreat.Named.ELLEN
                                ? "\"Adeptus 1, engaging. This won't take long.\"" : "\"Adeptus 2. Target acquired. Commencing.\"")));
                    }
                }
                if (raid.squad.adeptus() > 0) player.sendSystemMessage(Component.literal("§5[DEM] §dAdepti on approach!"));
            }
        }
    }

    /** A unit joins the raid: tagged, kept loaded, rallying on the raid's point, after the player if they're near. */
    static void enlist(ServerLevel level, Raid raid, Mob unit, ServerPlayer player) {
        DemUnits.tag(unit, raid.player);
        unit.setPersistenceRequired();
        if (unit instanceof BandersnatchEntity b) b.setHome(raid.point, 20);
        else if (unit instanceof NibelcolEntity n) n.setRally(raid.point);
        else if (unit instanceof AdeptusWizardEntity a) a.setRally(raid.point);
        if (player.level() == level && player.distanceToSqr(unit) < 48 * 48) unit.setTarget(player);
        level.addFreshEntity(unit);
        raid.units.add(unit.getUUID());
    }

    /** A drop pod is down: its Bandersnatch join the raid. */
    public static void podLanded(ServerLevel level, DemDropPodEntity pod, List<BandersnatchEntity> crew) {
        Raid raid = pod.raid() == null ? null : RAIDS.get(pod.raid());
        if (raid == null) return;
        raid.pods.remove(pod.getUUID());
        ServerPlayer player = level.getServer() == null ? null : level.getServer().getPlayerList().getPlayer(raid.player);
        for (BandersnatchEntity b : crew) {
            DemUnits.tag(b, raid.player);
            b.setPersistenceRequired();
            b.setHome(raid.point, 20);
            if (player != null && player.level() == level && player.distanceToSqr(b) < 48 * 48) b.setTarget(player);
            raid.units.add(b.getUUID());
        }
    }

    /** A spot {@code min} to {@code max} blocks from the point, on the ground there. */
    static Vec3 around(ServerLevel level, BlockPos at, double min, double max) {
        double angle = level.random.nextDouble() * Math.PI * 2, dist = min + level.random.nextDouble() * (max - min);
        double x = at.getX() + 0.5 + Math.cos(angle) * dist, z = at.getZ() + 0.5 + Math.sin(angle) * dist;
        int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
        return new Vec3(x, Math.max(y, at.getY()), z);
    }

    /**
     * Each second: the units after the raid's point. One with nobody to fight closes in on it and, near enough, strikes: the
     * Territory Shield over it if there is one (from outside it), else the core itself. Returns how many are still up.
     */
    static int direct(ServerLevel level, ServerPlayer player, Raid raid) {
        DemThreat.BaseRules b = DateALiveConfig.baseRules();
        int alive = 0;
        Vec3 point = Vec3.atCenterOf(raid.point);
        // their target sheltering in a bunker (you, or your Base Core): they break into it first (gamerule bunkerSieges)
        ShelterCoreBlockEntity siege = BunkerService.demSiege(level, raid.target, raid.point, player);
        for (UUID id : raid.units) {
            if (!(level.getEntity(id) instanceof Mob unit) || !unit.isAlive()) continue;
            alive++;
            if (siege != null) {
                besiege(level, unit, siege, b);
                continue;
            }
            LivingEntity t = unit.getTarget();
            boolean busy = t != null && t.isAlive() && t.distanceToSqr(point) < 24 * 24;
            if (raid.target == DemThreat.Target.PLAYER) {
                if ((t == null || !t.isAlive()) && player.isAlive() && player.level() == level) unit.setTarget(player);
                continue;
            }
            if (busy) continue;
            // a Territory Shield over the point: they go for the dome, from outside
            ShieldGeneratorBlockEntity shield = ShieldGeneratorBlockEntity.covering(level, raid.point, unit.position());
            Vec3 aim = shield != null ? shield.surfacePoint(unit.position()) : point;
            double range = DemUnits.strikeRange(unit);
            if (unit.position().distanceTo(aim) > range) {
                Vec3 to = shield != null ? aim.add(aim.subtract(shield.center()).normalize().scale(Math.min(range * 0.6, 3))) : aim;
                unit.getMoveControl().setWantedPosition(to.x, to.y + (unit instanceof NibelcolEntity || shield != null ? 1 : 5), to.z, 1.0);
                continue;
            }
            int damage = DemThreat.strike(DemUnits.strikeKind(unit), b);
            if (damage <= 0) continue;
            Vec3 hitAt = aim;
            if (shield != null) {
                shield.absorb(damage, unit);
            } else if (raid.target == DemThreat.Target.BASE && level.getBlockEntity(raid.point) instanceof BaseCoreBlockEntity core) {
                core.hit(damage);
            } else if (raid.target == DemThreat.Target.OUTPOST) {
                raid.outpost = Math.max(0, raid.outpost - damage);
            }
            beam(level, unit.getEyePosition(), hitAt, unit instanceof NibelcolEntity);
        }
        return alive;
    }

    /** A unit breaking into a shelter: it closes in on the shelter's space, then strikes its core (or a Territory Shield over it). */
    static void besiege(ServerLevel level, Mob unit, ShelterCoreBlockEntity core, DemThreat.BaseRules b) {
        int[] box = core.box();
        ShieldGeneratorBlockEntity shield = ShieldGeneratorBlockEntity.covering(level, core.getBlockPos(), unit.position());
        Vec3 aim = shield != null ? shield.surfacePoint(unit.position()) : BunkerService.nearestOnBox(box, unit.position());
        double range = DemUnits.strikeRange(unit);
        if (unit.position().distanceTo(aim) > range) {
            unit.getMoveControl().setWantedPosition(aim.x, aim.y + (unit instanceof NibelcolEntity ? 1 : 4), aim.z, 1.0);
            return;
        }
        int damage = DemThreat.strike(DemUnits.strikeKind(unit), b);
        if (damage <= 0) return;
        if (shield != null) shield.absorb(damage, unit);
        else core.hit(Bunker.demStrike(damage, DateALiveConfig.bunkerDamageRules()), "DEM's strike team");
        beam(level, unit.getEyePosition(), aim, unit instanceof NibelcolEntity);
    }

    /** A strike's streak of light. */
    static void beam(ServerLevel level, Vec3 from, Vec3 to, boolean dark) {
        Vec3 d = to.subtract(from);
        int n = (int) Math.min(40, Math.max(2, d.length() * 2));
        DustParticleOptions dust = new DustParticleOptions(dark ? new org.joml.Vector3f(0.2F, 0.05F, 0.25F) : new org.joml.Vector3f(1.0F, 0.25F, 0.35F), 1.0F);
        for (int i = 0; i <= n; i++) {
            Vec3 at = from.add(d.scale(i / (double) n));
            level.sendParticles(dust, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        if (level.random.nextInt(3) == 0) level.playSound(null, BlockPos.containing(to), dark ? SoundEvents.PHANTOM_BITE : SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 0.6F, 1.8F);
    }

    static void end(MinecraftServer server, Raid raid, DemThreat.Outcome outcome) {
        RAIDS.remove(raid.player, raid);
        if (raid.bar != null) raid.bar.removeAllPlayers();
        DemThreatData data = DemThreatData.get(server);
        DemThreat.Meter m = data.of(raid.player);
        DemThreat.RaidRules r = DateALiveConfig.raidRules();
        ServerLevel level = server.getLevel(raid.dimension);
        long now = level == null ? server.overworld().getGameTime() : level.getGameTime();
        if (outcome == DemThreat.Outcome.CALLED_OFF) m.raidCalledOff(now, r, DateALiveConfig.threatRules());
        else m.raidEnded(outcome, r);
        data.changed();

        if (outcome != DemThreat.Outcome.WON && level != null) withdraw(level, raid);
        ServerPlayer player = server.getPlayerList().getPlayer(raid.player);
        if (player != null && raid.started()) {
            switch (outcome) {
                case WON -> {
                    ModAdvancements.award(player, "dem_raid_won");
                    int times = 1 + Math.max(0, raid.stars - Math.max(1, r.minStars()));
                    List<String> got = new ArrayList<>();
                    for (Map.Entry<String, Integer> e : Power.items(DateALiveConfig.raidRewards()).entrySet()) {
                        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(e.getKey()));
                        if (item == null || item == net.minecraft.world.item.Items.AIR || e.getValue() <= 0) continue;
                        int count = e.getValue() * times;
                        ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(item, count));
                        got.add(count + " " + new ItemStack(item).getHoverName().getString());
                    }
                    player.sendSystemMessage(Component.literal("§a[DEM] \"Strike team is down... all units, abort!\" You beat them."
                            + (got.isEmpty() ? "" : " §7(salvaged: " + String.join(", ", got) + ")")));
                }
                case HELD -> player.sendSystemMessage(Component.literal("§b[DEM] \"Withdraw. We'll be back.\" You held out."));
                case BREACHED -> breached(server, level, raid, player);
                case DOWNED -> player.sendSystemMessage(Component.literal("§4[DEM] \"Target down. Collect what's left.\" The strike team withdraws."));
                case CALLED_OFF -> player.sendSystemMessage(Component.literal("§7[DEM] \"Target out of reach. Standing down.\" They'll try again."));
            }
        } else if (player != null && outcome == DemThreat.Outcome.CALLED_OFF) {
            player.sendSystemMessage(Component.literal("§7[DEM] \"Target out of reach. Standing down.\" They'll try again."));
        }
        if (player != null) sync(player, true);
    }

    /** Whoever is left flies off (and pods still falling are recalled). */
    static void withdraw(ServerLevel level, Raid raid) {
        List<UUID> all = new ArrayList<>(raid.units);
        all.addAll(raid.pods.keySet());
        for (UUID id : all) {
            Entity e = level.getEntity(id);
            if (e == null || !e.isAlive()) continue;
            level.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + 1.0, e.getZ(), 15, 0.5, 0.5, 0.5, 0.1);
            e.discard();
        }
    }

    /** They got in: the core goes offline, they take Reiryoku stored near it, and with demRaidGriefing on it blows. */
    static void breached(MinecraftServer server, ServerLevel level, Raid raid, ServerPlayer player) {
        DemThreat.BaseRules b = DateALiveConfig.baseRules();
        int taken = 0;
        if (level != null) {
            taken = steal(level, raid.point, b);
            if (raid.target == DemThreat.Target.BASE) {
                DemThreatData data = DemThreatData.get(server);
                DemThreatData.Base base = data.base(raid.player);
                if (base != null && base.pos().equals(raid.point)) {
                    data.setBase(raid.player, new DemThreatData.Base(base.dimension(), base.pos(), level.getGameTime() + Math.max(0, b.offlineMinutes()) * 1200L));
                }
                if (level.getBlockEntity(raid.point) instanceof BaseCoreBlockEntity core) core.breached();
            } else if (level.getBlockEntity(raid.point) instanceof ReiryokuExtractorBlockEntity ex && ex.fissure() != null) {
                SpacequakeFissureBlockEntity f = ex.fissure();
                taken += f.take(DemThreat.stolen(f.charge(), b));
            }
            if (level.getGameRules().getBoolean(DateALiveMod.DEM_GRIEFING_RULE) && b.griefPower() > 0) {
                level.explode(null, raid.point.getX() + 0.5, raid.point.getY() + 1.0, raid.point.getZ() + 0.5, b.griefPower() / 10.0F, Level.ExplosionInteraction.BLOCK);
            }
        }
        player.sendSystemMessage(Component.literal("§4[DEM] \"Breach confirmed. Data secured, Reiryoku recovered.\" §c"
                + (raid.target == DemThreat.Target.BASE ? "Your Base Core is offline for " + b.offlineMinutes() + " minutes." : "They drained your fissure.")
                + (taken > 0 ? " (" + String.format("%,d", taken) + " Reiryoku taken)" : "")));
    }

    /** DEM take their share of the Reiryoku stored near a breached core: placed containers and turrets. Returns how much. */
    static int steal(ServerLevel level, BlockPos center, DemThreat.BaseRules b) {
        int r = Math.max(0, b.stealRadius()), taken = 0;
        for (BlockPos at : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            if (!level.isLoaded(at)) continue;
            var be = level.getBlockEntity(at);
            if (be instanceof ReiryokuContainerBlockEntity c) {
                int take = DemThreat.stolen(c.amount(), b);
                if (take > 0) c.set(c.amount() - take, c.max());
                taken += take;
            } else if (be instanceof ReiryokuTurretBlockEntity t) {
                int take = DemThreat.stolen(t.store(), b);
                t.setStore(t.store() - take);
                taken += take;
            }
        }
        return taken;
    }

    // =================================================================================================================
    // THE STARS WIDGET
    // =================================================================================================================

    /** Sends the player's stars widget if it changed (or always, with {@code force}). */
    public static void sync(ServerPlayer p, boolean force) {
        if (p == null || p.getServer() == null || p.connection == null) return;
        DemThreatPayload now = snapshot(p);
        DemThreatPayload before = SHOWN.get(p.getUUID());
        if (!force && now.equals(before)) return;
        SHOWN.put(p.getUUID(), now);
        PacketDistributor.sendToPlayer(p, now);
    }

    static DemThreatPayload snapshot(ServerPlayer p) {
        DemThreat.ThreatRules t = DateALiveConfig.threatRules();
        boolean rule = p.getServer().getGameRules().getBoolean(DateALiveMod.DEM_THREAT_VISIBLE_RULE);
        boolean on = threatOn(p.getServer()) && WizardProgress.hasSpiritPowers(p);
        int display = !on ? DemThreat.Display.HIDDEN.ordinal() : DemThreat.visible(t.display(), rule) ? t.display().ordinal() : DemThreat.Display.HIDDEN.ordinal();
        DemThreat.Meter m = meter(p);
        boolean shown = display != DemThreat.Display.HIDDEN.ordinal();
        Raid raid = RAIDS.get(p.getUUID());
        long now = p.level().getGameTime();
        int state = 0, seconds = 0, left = 0, core = -1;
        if (raid != null && on) {
            if (!raid.started()) {
                state = 1;
                seconds = (int) Math.max(0, (raid.startAt - now + 19) / 20);
            } else {
                state = 2;
                ServerLevel level = p.getServer().getLevel(raid.dimension);
                if (level != null) {
                    for (UUID id : raid.units) if (level.getEntity(id) instanceof LivingEntity l && l.isAlive()) left++;
                    for (int load : raid.pods.values()) left += load;
                    int i = integrity(level, raid);
                    core = i < 0 ? -1 : (int) Math.round(100.0 * i / Math.max(1, maxIntegrity(raid)));
                }
            }
        }
        Long flash = FLASH.get(p.getUUID());
        boolean flashing = flash != null && now - flash < 100;
        return new DemThreatPayload(shown ? m.level() : 0, shown ? m.stars(t) : 0, display, state, seconds, left, core, shown && flashing);
    }

    // =================================================================================================================
    // OTHER EVENTS
    // =================================================================================================================

    /** Killing DEM's units outside a raid draws their eye; an Adeptus's fall is noted; dying in a raid on you ends it. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide()) return;
        if (dead instanceof ServerPlayer p) {
            Raid raid = RAIDS.get(p.getUUID());
            if (raid != null && raid.started() && raid.target == DemThreat.Target.PLAYER) raid.playerDown = true;
            return;
        }
        if (!DemUnits.isDem(dead) || !(event.getSource().getEntity() instanceof ServerPlayer killer)) return;
        if (dead instanceof AdeptusWizardEntity a) {
            ModAdvancements.award(killer, "dem_adeptus");
            if (a.named() != null) ModAdvancements.award(killer, "dem_named");
        }
        if (DemUnits.raidOf(dead) != null) return;                         // a raid's own units: the raid's end counts instead
        raise(killer, dead instanceof AdeptusWizardEntity ? DemThreat.Cause.ADEPTUS_KILLED : DemThreat.Cause.DEM_KILLED);
    }

    /** A named Adeptus withdrew, beaten. */
    public static void namedBeaten(AdeptusWizardEntity who, LivingEntity by) {
        if (by instanceof ServerPlayer p) {
            ModAdvancements.award(p, "dem_adeptus");
            ModAdvancements.award(p, "dem_named");
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Raid raid = RAIDS.get(event.getEntity().getUUID());
        if (raid != null && event.getEntity().getServer() != null) end(event.getEntity().getServer(), raid, DemThreat.Outcome.CALLED_OFF);
        SHOWN.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) sync(p, true);
    }

    /** For tests, the Base Core window and the journal. */
    static boolean raidOn(ServerPlayer p) {
        return RAIDS.containsKey(p.getUUID());
    }

    static Raid raidOf(UUID player) {
        return RAIDS.get(player);
    }

    static List<UUID> unitsOf(ServerPlayer p) {
        Raid raid = RAIDS.get(p.getUUID());
        return raid == null ? List.of() : List.copyOf(raid.units);
    }

    /** "DEM 2★" for the journal's header (empty when the stars are hidden there). */
    public static String journalText(ServerPlayer p) {
        DemThreatPayload s = snapshot(p);
        return s.display() == DemThreat.Display.HIDDEN.ordinal() ? "" : "DEM " + s.stars() + "★";
    }

    /** Forgets everything not saved (a server stopping). */
    static void reset() {
        RAIDS.clear();
        EXTRACTORS.clear();
        SHOWN.clear();
        FLASH.clear();
    }

    @SubscribeEvent
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        reset();
    }

    // =================================================================================================================
    // /demthreat (operators)
    // =================================================================================================================

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("demthreat").requires(s -> s.hasPermission(2))
                .executes(c -> info(c.getSource(), c.getSource().getPlayerOrException()))
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(c -> info(c.getSource(), EntityArgument.getPlayer(c, "player")))
                        .then(Commands.literal("set").then(Commands.argument("threat", IntegerArgumentType.integer(0, DemThreat.MAX)).executes(DemRaidService::set)))
                        .then(Commands.literal("raid").executes(c -> forceRaid(c.getSource(), EntityArgument.getPlayer(c, "player"))))
                        .then(Commands.literal("end").executes(c -> endRaid(c.getSource(), EntityArgument.getPlayer(c, "player"))))
                        .then(Commands.literal("clear").executes(c -> clear(c.getSource(), EntityArgument.getPlayer(c, "player"))))));
    }

    private static int info(CommandSourceStack src, ServerPlayer p) {
        DemThreat.ThreatRules t = DateALiveConfig.threatRules();
        DemThreat.Meter m = meter(p);
        Raid raid = RAIDS.get(p.getUUID());
        long now = p.level().getGameTime();
        long wait = m.lastRaid() == 0 ? 0 : Math.max(0, DemThreat.cooldownTicks(m.stars(t), DateALiveConfig.raidRules()) - (now - m.lastRaid()));
        String text = p.getName().getString() + ": DEM Threat " + m.level() + " " + DemThreat.starText(m.stars(t)) + (eligible(p) ? "" : " (DEM ignore them: not a spirit or Shido)")
                + ". " + (raid == null ? "No raid on; next one possible in " + (wait + 19) / 20 + " s." : raid.started() ? "A raid is on (" + raid.target + ")." : "A strike team is inbound.")
                + " Extractors at work: " + extractorsAtWork(p.getUUID(), now) + ".";
        src.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int set(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(c, "player");
        int v = IntegerArgumentType.getInteger(c, "threat");
        DemThreatData data = DemThreatData.get(p.getServer());
        data.of(p.getUUID()).set(v, p.level().getGameTime());
        data.changed();
        sync(p, true);
        c.getSource().sendSuccess(() -> Component.literal(p.getName().getString() + "'s DEM Threat is " + v + "."), true);
        return 1;
    }

    private static int forceRaid(CommandSourceStack src, ServerPlayer p) {
        if (RAIDS.containsKey(p.getUUID())) {
            src.sendFailure(Component.literal("A raid is already on for " + p.getName().getString() + "."));
            return 0;
        }
        Raid raid = warn(p, starsOf(p), DateALiveConfig.raidRules(), true);
        src.sendSuccess(() -> Component.literal("Strike team sent at " + p.getName().getString() + " (" + raid.target + ", " + raid.stars + " stars)."), true);
        return 1;
    }

    private static int endRaid(CommandSourceStack src, ServerPlayer p) {
        Raid raid = RAIDS.get(p.getUUID());
        if (raid == null) {
            src.sendFailure(Component.literal("No raid on for " + p.getName().getString() + "."));
            return 0;
        }
        end(p.getServer(), raid, DemThreat.Outcome.CALLED_OFF);
        src.sendSuccess(() -> Component.literal("Raid called off."), true);
        return 1;
    }

    private static int clear(CommandSourceStack src, ServerPlayer p) {
        DemThreatData data = DemThreatData.get(p.getServer());
        data.of(p.getUUID()).clear();
        data.changed();
        sync(p, true);
        src.sendSuccess(() -> Component.literal(p.getName().getString() + "'s DEM Threat is cleared."), true);
        return 1;
    }
}
