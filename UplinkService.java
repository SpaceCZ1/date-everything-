package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * The uplink's work on the server (docs/35): a scan (the map from above, coloured as vanilla maps are, and what's on it), and
 * orbital strikes: each one warns for a few seconds (a beam from the sky everyone near can see and hear, and a warning on
 * their screens), then lands: damage around it (its owner's pets spared, other players only where PvP allows), and a crater
 * only with gamerule orbitalStrikeCraters.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class UplinkService {
    private UplinkService() {}

    /** A strike on its way. */
    public record Strike(ResourceKey<Level> dimension, BlockPos at, UUID owner, Uplink.Rules rules, boolean craters, long landsAt) {}

    static final List<Strike> STRIKES = new ArrayList<>();
    /** Who hears the warning: this far from where it lands. */
    static final double WARN = 64;

    public static List<Strike> strikes() {
        return new ArrayList<>(STRIKES);
    }

    // ================================================================================================================ the scan
    public static UplinkScanPayload scan(ServerLevel level, BlockPos dish, int radius, ServerPlayer who) {
        int r = Math.max(1, radius);
        byte[] cells = new byte[Uplink.MAP * Uplink.MAP];
        int[] north = new int[Uplink.MAP];
        java.util.Arrays.fill(north, Integer.MIN_VALUE);
        for (int cz = 0; cz < Uplink.MAP; cz++) {
            for (int cx = 0; cx < Uplink.MAP; cx++) {
                int x = dish.getX() + Uplink.offsetOf(cx, r), z = dish.getZ() + Uplink.offsetOf(cz, r);
                BlockPos column = new BlockPos(x, dish.getY(), z);
                if (!level.isLoaded(column)) {
                    north[cx] = Integer.MIN_VALUE;
                    continue;
                }
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                BlockPos top = new BlockPos(x, y, z);
                MapColor c = level.getBlockState(top).getMapColor(level, top);
                int shade = north[cx] == Integer.MIN_VALUE ? 1 : Uplink.shade(y, north[cx]);
                cells[cz * Uplink.MAP + cx] = (byte) Uplink.pack(c == null ? 0 : c.id, shade);
                north[cx] = y;
            }
        }
        return new UplinkScanPayload(dish, r, cells, Uplink.nearest(marks(level, dish, r, who), r));
    }

    /** What a scan sees: spirits, DEM's forces, other players, hostile mobs (in loaded chunks), and the DEM wrecks. */
    static List<Uplink.Marker> marks(ServerLevel level, BlockPos dish, int r, ServerPlayer who) {
        List<Uplink.Marker> out = new ArrayList<>();
        AABB box = new AABB(dish.getX() - r, level.getMinBuildHeight(), dish.getZ() - r, dish.getX() + r + 1, level.getMaxBuildHeight(), dish.getZ() + r + 1);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
            Uplink.Mark m = mark(e, who);
            if (m == null) continue;
            out.add(new Uplink.Marker(m, (int) Math.floor(e.getX()) - dish.getX(), (int) Math.floor(e.getZ()) - dish.getZ(), e.getName().getString()));
        }
        for (BlockPos w : PowerIndex.near(PowerIndex.WRECKS, level, dish, r)) {
            boolean clear = level.getBlockEntity(w) instanceof ShipCoreBlockEntity core && core.unlocked();
            out.add(new Uplink.Marker(Uplink.Mark.WRECK, w.getX() - dish.getX(), w.getZ() - dish.getZ(), clear ? "DEM wreck (cleared)" : "DEM wreck (guarded)"));
        }
        return out;
    }

    /** How a scan marks someone (null: it doesn't). */
    static Uplink.Mark mark(LivingEntity e, ServerPlayer who) {
        if (e instanceof SpiritEntity) return Uplink.Mark.SPIRIT;
        if (e instanceof AdeptusWizardEntity || e instanceof BandersnatchEntity || e instanceof NibelcolEntity) return Uplink.Mark.DEM;
        if (e instanceof Player p) return p == who || p.isSpectator() ? null : Uplink.Mark.PLAYER;
        if (e instanceof Enemy) return Uplink.Mark.HOSTILE;
        return null;
    }

    // ================================================================================================================ strikes
    /** A strike on its way to {@code at}: it warns everyone near, and lands rules.strikeWarningTicks later. */
    public static void schedule(ServerLevel level, BlockPos at, UUID owner, Uplink.Rules rules, boolean craters) {
        STRIKES.add(new Strike(level.dimension(), at.immutable(), owner, rules, craters, level.getGameTime() + Math.max(0, rules.strikeWarningTicks())));
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(Vec3.atCenterOf(at)) < WARN * WARN) p.displayClientMessage(Component.literal("§c⚠ ORBITAL STRIKE INCOMING ⚠ §7get clear!"), true);
        }
        level.playSound(null, at, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 4.0F, 0.6F);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        tick(event.getServer());
    }

    static void tick(MinecraftServer server) {
        if (STRIKES.isEmpty()) return;
        Iterator<Strike> it = STRIKES.iterator();
        List<Strike> landing = new ArrayList<>();
        while (it.hasNext()) {
            Strike s = it.next();
            ServerLevel level = server.getLevel(s.dimension());
            if (level == null) {
                it.remove();
                continue;
            }
            long now = level.getGameTime();
            if (now < s.landsAt()) {
                warn(level, s, now);
                continue;
            }
            it.remove();
            landing.add(s);
        }
        for (Strike s : landing) {
            ServerLevel level = server.getLevel(s.dimension());
            if (level != null) land(level, s);
        }
    }

    /** The warning beam: a column of light from the sky and a ring where it'll hit. */
    static void warn(ServerLevel level, Strike s, long now) {
        if (!level.isLoaded(s.at())) return;
        double x = s.at().getX() + 0.5, y = s.at().getY(), z = s.at().getZ() + 0.5;
        if (now % 2 == 0) {
            for (int i = 0; i < 24; i++) level.sendParticles(ParticleTypes.END_ROD, x, y + i * 2.0, z, 1, 0.05, 0.5, 0.05, 0.0);
            int rad = Math.max(1, s.rules().strikeRadius());
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * 2 * i / 16 + now * 0.05;
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x + Math.cos(a) * rad, y + 0.2, z + Math.sin(a) * rad, 1, 0, 0, 0, 0);
            }
        }
        if (now % 20 == 0) level.playSound(null, s.at(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 3.0F, 2.0F);
    }

    /** It lands. */
    static void land(ServerLevel level, Strike s) {
        if (!level.isLoaded(s.at())) return;                                  // nobody there to see it: it fizzles
        Vec3 c = Vec3.atBottomCenterOf(s.at());
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 0.5, c.z, 2, 1.0, 0.5, 1.0, 0.0);
        level.sendParticles(ParticleTypes.FLASH, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
        for (int i = 0; i < 40; i++) level.sendParticles(ParticleTypes.END_ROD, c.x, c.y + i * 3.0, c.z, 2, 0.2, 1.0, 0.2, 0.02);
        level.playSound(null, s.at(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 6.0F, 0.7F);
        level.playSound(null, s.at(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 6.0F, 1.2F);
        hurt(level, s, c);
        if (s.craters()) crater(level, s);
    }

    /** The damage around it. */
    static int hurt(ServerLevel level, Strike s, Vec3 c) {
        Uplink.Rules r = s.rules();
        double reach = Math.max(0.5, r.strikeRadius());
        ServerPlayer owner = s.owner() == null || level.getServer() == null ? null : level.getServer().getPlayerList().getPlayer(s.owner());
        DamageSource src = owner != null ? level.damageSources().indirectMagic(owner, owner) : level.damageSources().magic();
        int hit = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(reach + 1), LivingEntity::isAlive)) {
            if (spared(e, s.owner(), owner, level)) continue;
            float dmg = Uplink.damage(e.position().distanceTo(c), r);
            if (dmg <= 0) continue;
            if (e.hurt(src, dmg)) hit++;
        }
        return hit;
    }

    /** Whether a strike leaves someone alone: its owner's pets, and players PvP protects. */
    static boolean spared(LivingEntity e, UUID ownerId, ServerPlayer owner, ServerLevel level) {
        if (ownerId != null && e instanceof OwnableEntity o && ownerId.equals(o.getOwnerUUID())) return true;
        if (e instanceof Player p && !p.getUUID().equals(ownerId)) {
            if (level.getServer() != null && !level.getServer().isPvpAllowed()) return true;
            if (owner != null && !owner.canHarmPlayer(p)) return true;
        }
        return false;
    }

    /** The crater (gamerule orbitalStrikeCraters): blocks within craterRadius go, but not hard ones or ones holding things. */
    static int crater(ServerLevel level, Strike s) {
        int cr = Math.max(0, s.rules().craterRadius());
        if (cr <= 0) return 0;
        int gone = 0;
        BlockPos at = s.at().below();
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-cr, -cr, -cr), at.offset(cr, cr, cr))) {
            double d = Math.sqrt(p.distSqr(at));
            BlockState state = level.getBlockState(p);
            if (state.isAir()) continue;
            if (!Uplink.crater(d, cr, state.getDestroySpeed(level, p), level.getBlockEntity(p) != null)) continue;
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            gone++;
        }
        return gone;
    }

    // a new world (or the next singleplayer save) starts with none on their way
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        STRIKES.clear();
        UplinkScanPayload.last = null;
    }

}
