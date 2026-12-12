package datealive;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Bunkers in the world: the designs (read from data packs and sent to players), building one from a kit, who a Spacequake
 * Shelter protects, and what wears its HP down: spacequakes, explosions (its bunker's blocks hold, the core pays), mining its
 * walls, and raids breaking in to get at someone sheltering inside. The rules are in Bunker.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class BunkerService {
    private BunkerService() {}

    private static final Logger LOGGER = LogUtils.getLogger();
    public static final String SHELTERS = "shelters";
    /** How far from a core its protected space can reach (bunker designs are at most this big around their core). */
    static final int SEARCH = 64;

    // ================================================================================================================ gamerules
    public static boolean kitsOn(Level level) {
        return DateALiveConfig.buildRules().enabled() && level.getGameRules().getBoolean(DateALiveMod.BUNKER_KITS_RULE);
    }

    public static boolean damageOn(Level level) {
        return level.getGameRules().getBoolean(DateALiveMod.BUNKER_DAMAGE_RULE);
    }

    public static boolean wallsOn(Level level) {
        return level.getGameRules().getBoolean(DateALiveMod.BUNKER_WALLS_RULE);
    }

    public static boolean siegesOn(Level level) {
        return level.getGameRules().getBoolean(DateALiveMod.BUNKER_SIEGES_RULE);
    }

    public static boolean selfRepairOn(Level level) {
        return level.getGameRules().getBoolean(DateALiveMod.BUNKER_SELF_REPAIR_RULE);
    }

    // ================================================================================================================ the designs
    @SubscribeEvent
    public static void onReload(AddReloadListenerEvent event) {
        event.addListener(new SimpleJsonResourceReloadListener(new Gson(), "bunker_designs") {
            @Override
            protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
                Map<String, String> json = new LinkedHashMap<>();
                for (Map.Entry<ResourceLocation, JsonElement> e : files.entrySet()) json.put(e.getKey().toString(), e.getValue().toString());
                List<String> problems = BunkerDesigns.load(json, false);
                for (String p : problems) LOGGER.warn("Bunker design left out: {}", p);
                STATES.clear();
            }
        });
    }

    /** Players get the server's designs when they join and after /reload. */
    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        BunkerDesignsPayload p = BunkerDesignsPayload.of(BunkerDesigns.json());
        event.getRelevantPlayers().forEach(sp -> PacketDistributor.sendToPlayer(sp, p));
    }

    private static final Map<String, BlockState> STATES = new HashMap<>();

    /** "minecraft:oak_stairs[facing=north]" as a block state (null: no such block). Unknown properties are ignored. */
    public static BlockState parseState(String s) {
        BlockState cached = STATES.get(s);
        if (cached != null) return cached;
        ResourceLocation id = ResourceLocation.tryParse(Bunker.blockId(s));
        if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) return null;
        Block b = BuiltInRegistries.BLOCK.get(id);
        BlockState st = b.defaultBlockState();
        for (Map.Entry<String, String> e : Bunker.props(s).entrySet()) {
            Property<?> prop = b.getStateDefinition().getProperty(e.getKey());
            if (prop != null) st = with(st, prop, e.getValue());
        }
        STATES.put(s, st);
        return st;
    }

    private static <T extends Comparable<T>> BlockState with(BlockState s, Property<T> p, String v) {
        return p.getValue(v).map(x -> s.setValue(p, x)).orElse(s);
    }

    // ================================================================================================================ building
    /** A build in progress (when blocksPerTick spreads it over ticks). */
    static final class Job {
        final ServerLevel level;
        final List<Bunker.Placement> steps;
        final Runnable done;
        int next;

        Job(ServerLevel level, List<Bunker.Placement> steps, Runnable done) {
            this.level = level;
            this.steps = steps;
            this.done = done;
        }
    }

    static final List<Job> JOBS = new ArrayList<>();

    /** A cell that's in the way: where, and what. */
    public record Blocked(BlockPos pos, String what) {}

    /** The cells in the way of a plan (what Bunker.fit calls BLOCKED), and unknown blocks as "?id". */
    public static List<Blocked> blocked(Level level, List<Bunker.Placement> plan, Bunker.BuildRules r) {
        List<Blocked> out = new ArrayList<>();
        for (Bunker.Placement p : plan) {
            BlockPos pos = new BlockPos(p.x(), p.y(), p.z());
            BlockState want = parseState(p.state());
            if (want == null) {
                out.add(new Blocked(pos, "?" + Bunker.blockId(p.state())));
                continue;
            }
            if (fit(level, pos, want, r) == Bunker.Fit.BLOCKED) out.add(new Blocked(pos, BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString()));
        }
        return out;
    }

    public static Bunker.Fit fit(Level level, BlockPos pos, BlockState want, Bunker.BuildRules r) {
        BlockState now = level.getBlockState(pos);
        boolean fluid = now.getBlock() instanceof LiquidBlock;
        return Bunker.fit(now.isAir(), now == want || now.equals(want), fluid, level.getBlockEntity(pos) != null, fluid ? 0F : now.getDestroySpeed(level, pos), r);
    }

    /**
     * Builds a design from the kit in {@code hand}: turned {@code turns} quarter turns, moved by the offset. Returns null when
     * it's built (or started), or why not.
     */
    public static String build(ServerPlayer p, String id, BlockPos clicked, int turns, int ox, int oy, int oz, InteractionHand hand) {
        ServerLevel level = p.serverLevel();
        Bunker.BuildRules r = DateALiveConfig.buildRules();
        if (!kitsOn(level)) return "§cBunker kits are off on this server.";
        ItemStack kit = p.getItemInHand(hand);
        if (!(kit.getItem() instanceof BunkerKitItem k)) return "§cHold a Bunker Kit.";
        Bunker.Design d = BunkerDesigns.get(id, false);
        if (d == null) return "§cThere's no bunker design \"" + id + "\".";
        if (BunkerDesigns.disabled(id, DateALiveConfig.disabledDesigns())) return "§cThe " + d.name() + " is off on this server.";
        if (d.tier() > k.tier) return "§cThe " + d.name() + " needs a " + Bunker.tierName(d.tier()) + " Bunker Kit.";
        double reach = Math.max(1, r.maxDistance());
        if (p.distanceToSqr(Vec3.atCenterOf(clicked)) > reach * reach) return "§cToo far: stand within " + r.maxDistance() + " blocks of where it goes.";
        int t = Math.floorMod(turns, 4);
        ox = Bunker.clampOffset(ox, r);
        oy = Bunker.clampOffset(oy, r);
        oz = Bunker.clampOffset(oz, r);
        int ax = clicked.getX(), ay = clicked.getY() + 1, az = clicked.getZ();
        List<Bunker.Placement> plan = Bunker.plan(d, ax, ay, az, t, ox, oy, oz);
        int[] zone = Bunker.zoneWorld(d, ax, ay, az, t, ox, oy, oz, DateALiveConfig.coreRules().zoneMargin());
        for (Bunker.Placement pl : plan) {
            if (pl.y() < level.getMinBuildHeight() || pl.y() >= level.getMaxBuildHeight()) return "§cIt doesn't fit between the world's floor and ceiling here.";
            if (!level.isLoaded(new BlockPos(pl.x(), pl.y(), pl.z()))) return "§cPart of it is in an unloaded area.";
        }
        BlockPos center = new BlockPos(ax, ay, az);
        for (BlockPos c : PowerIndex.near(SHELTERS, level, center, SEARCH)) {
            if (level.getBlockEntity(c) instanceof ShelterCoreBlockEntity other && Bunker.boxesMeet(other.box(), zone)) {
                return "§cToo close to another Spacequake Shelter (at " + c.getX() + " " + c.getY() + " " + c.getZ() + ").";
            }
        }
        if (r.maxPerPlayer() > 0 && BunkerData.get(level.getServer()).count(p.getUUID()) >= r.maxPerPlayer()) {
            return "§cYou already have " + r.maxPerPlayer() + " Spacequake Shelters (the most this server allows). Break one first.";
        }
        List<Blocked> in = blocked(level, plan, r);
        for (Blocked b : in) if (b.what().startsWith("?")) return "§cThis design uses a block this game doesn't have: " + b.what().substring(1);
        if (!in.isEmpty() && !r.skipBlocked()) {
            Blocked b = in.get(0);
            return "§cIn the way: " + in.size() + " block" + (in.size() == 1 ? "" : "s") + " (" + b.what() + " at " + b.pos().getX() + " " + b.pos().getY() + " "
                    + b.pos().getZ() + "). Chests, machines and hard blocks are never replaced: move it, or clear them.";
        }
        java.util.Set<BlockPos> skip = new java.util.HashSet<>();
        for (Blocked b : in) skip.add(b.pos());
        // solid blocks first, then what hangs on them (doors, ladders, lanterns, beds...)
        List<Bunker.Placement> steps = new ArrayList<>();
        for (int pass = 0; pass < 2; pass++) {
            for (Bunker.Placement pl : plan) {
                if (skip.contains(new BlockPos(pl.x(), pl.y(), pl.z()))) continue;
                boolean hangs = attached(pl.state());
                if (hangs == (pass == 1)) steps.add(pl);
            }
        }
        if (r.consumeKit() && !p.getAbilities().instabuild) kit.shrink(1);
        UUID owner = p.getUUID();
        Runnable done = () -> finished(level, p.getServer(), owner, d, plan, zone);
        if (r.blocksPerTick() <= 0) {
            for (Bunker.Placement pl : steps) place(level, pl, r);
            done.run();
        } else {
            JOBS.add(new Job(level, steps, done));
            p.displayClientMessage(Component.literal("§7Building the " + d.name() + "..."), true);
        }
        return null;
    }

    static boolean attached(String state) {
        String id = Bunker.blockId(state);
        return !id.equals(Bunker.AIR_STATE) && (Bunker.passable(state) || id.endsWith("_bed") || id.endsWith("_pane") || id.endsWith("bars"));
    }

    static void place(ServerLevel level, Bunker.Placement pl, Bunker.BuildRules r) {
        BlockPos pos = new BlockPos(pl.x(), pl.y(), pl.z());
        BlockState want = parseState(pl.state());
        if (want == null) return;
        BlockState now = level.getBlockState(pos);
        if (now == want || now.equals(want) || level.getBlockEntity(pos) != null && !pl.core()) return;
        if (r.dropReplaced() && !now.isAir() && !(now.getBlock() instanceof LiquidBlock)) Block.dropResources(now, level, pos);
        level.setBlock(pos, want, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    static void finished(ServerLevel level, MinecraftServer server, UUID owner, Bunker.Design d, List<Bunker.Placement> plan, int[] zone) {
        BlockPos core = null;
        for (Bunker.Placement pl : plan) if (pl.core()) core = new BlockPos(pl.x(), pl.y(), pl.z());
        ServerPlayer p = server == null ? null : server.getPlayerList().getPlayer(owner);
        if (core != null && level.getBlockEntity(core) instanceof ShelterCoreBlockEntity c) {
            c.built(d, zone, owner);
            BunkerData.get(level.getServer()).add(owner, level.dimension().location().toString(), core);
        }
        BlockPos mid = new BlockPos((zone[0] + zone[3]) / 2, zone[4] + 1, (zone[2] + zone[5]) / 2);
        level.playSound(null, mid, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F, 0.8F);
        level.sendParticles(ParticleTypes.CLOUD, mid.getX() + 0.5, mid.getY(), mid.getZ() + 0.5, 40, (zone[3] - zone[0]) / 2.0, 1.0, (zone[5] - zone[2]) / 2.0, 0.02);
        if (p != null) {
            ModAdvancements.award(p, "bunker_built");
            p.sendSystemMessage(Component.literal("§aBuilt: the " + d.name() + ". §7Everyone inside it is safe from spacequakes while its core has HP ("
                    + String.format("%,d", Bunker.maxHp(d.integrity(), DateALiveConfig.coreRules())) + "). Right-click the core for its window."));
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (JOBS.isEmpty()) return;
        Bunker.BuildRules r = DateALiveConfig.buildRules();
        int budget = Math.max(1, r.blocksPerTick());
        for (Iterator<Job> it = JOBS.iterator(); it.hasNext(); ) {
            Job j = it.next();
            for (int i = 0; i < budget && j.next < j.steps.size(); i++) place(j.level, j.steps.get(j.next++), r);
            if (j.next >= j.steps.size()) {
                it.remove();
                j.done.run();
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        JOBS.clear();
        STATES.clear();
    }

    // ================================================================================================================ who's protected
    /** The Spacequake Shelter protecting (x, y, z), or null. */
    public static ShelterCoreBlockEntity coverFor(Level level, double x, double y, double z) {
        int search = Math.max(SEARCH, DateALiveConfig.coreRules().standaloneRadius() * 2 + 2);
        for (BlockPos c : PowerIndex.near(SHELTERS, level, BlockPos.containing(x, y, z), search)) {
            if (level.getBlockEntity(c) instanceof ShelterCoreBlockEntity core && core.protects(x, y, z)) return core;
        }
        return null;
    }

    public static ShelterCoreBlockEntity coverFor(LivingEntity e) {
        return e == null ? null : coverFor(e.level(), e.getX(), e.getY() + 0.1, e.getZ());
    }

    /** A bunker (not a lone core) holding this block, if its core has HP. */
    public static ShelterCoreBlockEntity bunkerAt(Level level, BlockPos pos) {
        for (BlockPos c : PowerIndex.near(SHELTERS, level, pos, SEARCH)) {
            if (level.getBlockEntity(c) instanceof ShelterCoreBlockEntity core && core.zone() != null && core.intact()
                    && Bunker.inBox(core.zone(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)) return core;
        }
        return null;
    }

    // ================================================================================================================ spacequakes
    /** What a spacequake meets: the protected boxes (cores with HP), and every core in reach (they all take its damage). */
    public record Quake(List<int[]> safe, List<ShelterCoreBlockEntity> cores) {
        public boolean any() {
            return !safe.isEmpty();
        }

        public boolean safe(BlockPos pos) {
            for (int[] b : safe) if (Bunker.inBox(b, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)) return true;
            return false;
        }
    }

    /** The shelters a spacequake at {@code center} (its crater {@code radius}) reaches: before it does any damage. */
    public static Quake quakeAt(ServerLevel level, BlockPos center, int radius) {
        int r = Math.max(0, radius) + 1;
        int[] zone = {center.getX() - r, center.getY() - r, center.getZ() - r, center.getX() + r, center.getY() + r, center.getZ() + r};
        List<int[]> safe = new ArrayList<>();
        List<ShelterCoreBlockEntity> cores = new ArrayList<>();
        for (BlockPos c : PowerIndex.near(SHELTERS, level, center, r + SEARCH)) {
            if (!(level.getBlockEntity(c) instanceof ShelterCoreBlockEntity core) || !Bunker.boxesMeet(core.box(), zone)) continue;
            cores.add(core);
            if (core.intact()) safe.add(core.box());
        }
        return new Quake(safe, cores);
    }

    /** The spacequake hits them: each core in reach takes its damage; whoever sheltered in a bunker earns "Weathered It". */
    public static void quakeHits(ServerLevel level, Quake q) {
        int dmg = DateALiveConfig.bunkerDamageRules().spacequake();
        for (ShelterCoreBlockEntity c : q.cores()) {
            if (c.intact() && c.zone() != null) {
                for (ServerPlayer p : level.players()) if (c.protects(p.getX(), p.getY() + 0.1, p.getZ())) ModAdvancements.award(p, "bunker_held");
            }
            c.hit(dmg, "a spacequake");
        }
    }

    // ================================================================================================================ explosions and mining
    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        Level level = event.getLevel();
        if (level.isClientSide() || !wallsOn(level)) return;
        Map<ShelterCoreBlockEntity, Integer> held = new LinkedHashMap<>();
        for (Iterator<BlockPos> it = event.getAffectedBlocks().iterator(); it.hasNext(); ) {
            BlockPos pos = it.next();
            if (level.getBlockState(pos).isAir()) continue;
            ShelterCoreBlockEntity core = bunkerAt(level, pos);
            if (core == null) continue;
            it.remove();
            held.merge(core, 1, Integer::sum);
        }
        for (Map.Entry<ShelterCoreBlockEntity, Integer> e : held.entrySet()) {
            e.getKey().hit(Bunker.explosionDamage(e.getValue(), DateALiveConfig.bunkerDamageRules()), "an explosion");
        }
    }

    /** Breaking one of a bunker's walls (its Bunker Wall and Bunker Glass) costs its core. */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof Level level) || level.isClientSide() || !wallsOn(level)) return;
        if (!(event.getState().getBlock() instanceof BunkerWallBlock)) return;
        Player p = event.getPlayer();
        ShelterCoreBlockEntity core = bunkerAt(level, event.getPos());
        if (core == null || p == null || p.getAbilities().instabuild) return;
        Bunker.DamageRules r = DateALiveConfig.bunkerDamageRules();
        if (r.ownerExempt() && p.getUUID().equals(core.owner())) return;
        core.hit(r.mining(), "a wall broken");
    }

    /** How much slower a bunker wall at {@code pos} mines for {@code p} (1: as usual). */
    public static float miningFactor(Level level, BlockPos pos, Player p) {
        if (!wallsOn(level)) return 1.0F;
        ShelterCoreBlockEntity core = bunkerAt(level, pos);
        if (core == null) return 1.0F;
        return Bunker.miningFactor(true, p != null && p.getUUID().equals(core.owner()), DateALiveConfig.bunkerDamageRules());
    }

    // ================================================================================================================ raids
    /** How far a point is from a box (0 inside). */
    public static double distanceToBox(int[] box, Vec3 p) {
        double dx = Math.max(Math.max(box[0] - p.x, 0), p.x - (box[3] + 1));
        double dy = Math.max(Math.max(box[1] - p.y, 0), p.y - (box[4] + 1));
        double dz = Math.max(Math.max(box[2] - p.z, 0), p.z - (box[5] + 1));
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** The box's point nearest {@code p}. */
    public static Vec3 nearestOnBox(int[] box, Vec3 p) {
        return new Vec3(Math.max(box[0], Math.min(box[3] + 1, p.x)), Math.max(box[1], Math.min(box[4] + 1, p.y)), Math.max(box[2], Math.min(box[5] + 1, p.z)));
    }

    /**
     * The shelter a DEM raid has to break into first: the one its target (you, or your Base Core) is sheltering in. Null: none
     * (or sieges are off, or it's broken).
     */
    public static ShelterCoreBlockEntity demSiege(ServerLevel level, DemThreat.Target target, BlockPos point, ServerPlayer player) {
        if (!siegesOn(level)) return null;
        if (target == DemThreat.Target.PLAYER) return player != null && player.level() == level ? coverFor(player) : null;
        if (target == DemThreat.Target.BASE) return coverFor(level, point.getX() + 0.5, point.getY() + 0.5, point.getZ() + 0.5);
        return null;
    }

    /**
     * An AST raid on a spirit sheltering in a bunker: soldiers within reach of it strike its core each second, the rest close
     * in. Returns the damage done.
     */
    public static int astSiege(ServerLevel level, LivingEntity spirit, List<UUID> soldiers) {
        if (!siegesOn(level) || spirit == null) return 0;
        ShelterCoreBlockEntity core = coverFor(spirit);
        if (core == null) return 0;
        Bunker.DamageRules r = DateALiveConfig.bunkerDamageRules();
        int[] box = core.box();
        int hits = 0;
        for (UUID id : soldiers) {
            if (!(level.getEntity(id) instanceof Mob s) || !s.isAlive()) continue;
            if (distanceToBox(box, s.position()) <= r.astRange()) {
                hits++;
                Vec3 at = nearestOnBox(box, s.position());
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 4, 0.2, 0.2, 0.2, 0.1);
            } else {
                BlockPos c = core.getBlockPos();
                s.getNavigation().moveTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 1.0);
            }
        }
        return hits == 0 ? 0 : core.hit(hits * Math.max(0, r.astStrike()), "the AST");
    }

    // ================================================================================================================ owners
    /** A lone core placed: counts toward its owner's limit. Returns why it can't stay (null: it can). */
    public static String placed(ServerLevel level, BlockPos pos, ServerPlayer p) {
        Bunker.BuildRules r = DateALiveConfig.buildRules();
        BunkerData data = BunkerData.get(level.getServer());
        if (r.maxPerPlayer() > 0 && data.count(p.getUUID()) >= r.maxPerPlayer() && !p.getAbilities().instabuild) {
            return "§cYou already have " + r.maxPerPlayer() + " Spacequake Shelters (the most this server allows). Break one first.";
        }
        data.add(p.getUUID(), level.dimension().location().toString(), pos);
        return null;
    }

    /** A core broken or removed. */
    public static void coreGone(ServerLevel level, BlockPos pos, UUID owner, boolean bunker) {
        if (owner == null) return;
        BunkerData.get(level.getServer()).remove(owner, level.dimension().location().toString(), pos);
        ServerPlayer o = level.getServer().getPlayerList().getPlayer(owner);
        if (o != null) {
            o.displayClientMessage(Component.literal("§c" + (bunker ? "Your bunker's Spacequake Shelter is gone: the bunker protects nothing now."
                    : "Your Spacequake Shelter is gone: this area is open to spacequakes.")), true);
        }
    }

    /** For tests. */
    static void reset() {
        JOBS.clear();
        STATES.clear();
    }
}
