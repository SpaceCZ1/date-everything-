package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The Moon in the world (docs/36): getting there from orbit and back (a shuttle with an Adeptus Lunar Booster, or one whose
 * pilot has a Ratatoskr Beacon there), where its gravity and its vacuum hold (OrbitLifeService asks), and what a pilot is told
 * landing: where DEM's Ark is.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class MoonService {
    private MoonService() {}

    /** What a player is told the first time they walk into the Ark (kept in their own data). */
    static final String SEEN_ARK = "datealive_seen_ark";

    public static boolean onMoon(Level level) {
        return level != null && level.dimension().equals(DateALiveMod.MOON);
    }

    public static boolean travelOn(Level level) {
        return level.getGameRules().getBoolean(DateALiveMod.MOON_TRAVEL_RULE);
    }

    /** The low gravity where this is (orbit's or the Moon's, each by its own gamerule and settings), or null: normal gravity. */
    public static OrbitLife.GravityRules gravity(Level level) {
        if (OrbitService.inOrbit(level)) {
            OrbitLife.GravityRules g = DateALiveConfig.gravityRules();
            return g.lowGravity() && OrbitLifeService.gravityOn(level) ? g : null;
        }
        if (onMoon(level)) {
            OrbitLife.GravityRules g = DateALiveConfig.moonGravity();
            return g.lowGravity() && level.getGameRules().getBoolean(DateALiveMod.MOON_GRAVITY_RULE) ? g : null;
        }
        return null;
    }

    /** Whether there's no air here: orbit (gamerule orbitVacuum) and the Moon (gamerule moonVacuum). */
    public static boolean airless(Level level) {
        if (OrbitService.inOrbit(level)) return OrbitLifeService.vacuumOn(level);
        return onMoon(level) && level.getGameRules().getBoolean(DateALiveMod.MOON_VACUUM_RULE);
    }

    // ================================================================================================================ the trip
    /** Who's flying it: its pilot, else its owner. */
    static UUID who(ShuttleEntity s) {
        if (s.getControllingPassenger() instanceof Player p) return p.getUUID();
        return s.owner();
    }

    /** When each shuttle's riders were last told why it can't go (its tick count): told every two seconds, not every tick. */
    static final java.util.Map<ShuttleEntity, Integer> TOLD = new java.util.WeakHashMap<>();

    static void tell(ShuttleEntity s, String text) {
        Integer last = TOLD.get(s);
        if (last != null && s.tickCount - last < 40 && s.tickCount >= last) return;
        TOLD.put(s, s.tickCount);
        for (Entity e : s.getPassengers()) if (e instanceof Player p) p.displayClientMessage(Component.literal(text), true);
    }

    static void back(ShuttleEntity s) {
        s.setDeltaMovement(s.getDeltaMovement().x, -0.3, s.getDeltaMovement().z);
        s.hurtMarked = true;
    }

    /** Each tick, from the shuttle: whether it crosses between orbit and the Moon, and if so, takes it (and its passengers) across. */
    public static void crossing(ShuttleEntity s, ServerLevel level) {
        if (s.getServer() == null) return;
        Moon.TravelRules t = DateALiveConfig.moonTravel();
        Moon.Cross c = Moon.crossing(OrbitService.inOrbit(level), onMoon(level), s.getY(), t);
        if (c == Moon.Cross.NONE) return;
        if (c == Moon.Cross.TO_ORBIT) {                                   // home: always allowed, so nobody's ever stranded
            ServerLevel to = s.getServer().getLevel(DateALiveMod.ORBIT);
            if (to != null) carry(s, to, Moon.toOrbit(s.getX(), t), t.orbitArrivalY(), Moon.toOrbit(s.getZ(), t), false, false);
            return;
        }
        ServerLevel to = s.getServer().getLevel(DateALiveMod.MOON);
        if (to == null) return;
        UUID who = who(s);
        BlockPos beacon = who == null ? null : MoonData.get(s.getServer()).first(who);
        String why = Moon.tripRefusal(travelOn(level), beacon != null, s.booster());
        if (why != null) {
            tell(s, "§c" + why);
            back(s);
            return;
        }
        if (!s.burnForOrbit(level)) {                                     // the cells, as for breaking orbit
            back(s);
            return;
        }
        boolean burns = Moon.burnsBooster(beacon != null, s.booster(), t);
        if (burns) s.setBooster(false);
        double x = beacon != null ? beacon.getX() + 0.5 : Moon.landing(s.getX(), t), z = beacon != null ? beacon.getZ() + 0.5 : Moon.landing(s.getZ(), t);
        carry(s, to, x, t.arrivalY(), z, true, burns);
    }

    /** What the pilot's gauge adds (docs/36): in orbit, where the Moon is (once she can go); on the Moon, where orbit is. */
    public static String gaugeHint(ShuttleEntity s, ServerLevel level) {
        Moon.TravelRules t = DateALiveConfig.moonTravel();
        if (onMoon(level)) return " (orbit at " + t.returnY() + ")";
        if (!OrbitService.inOrbit(level) || !travelOn(level) || s.getServer() == null) return "";
        UUID who = who(s);
        boolean beacon = who != null && MoonData.get(s.getServer()).has(who);
        return s.booster() || beacon ? " (Moon at " + t.leaveOrbitY() + ")" : "";
    }

    /** Takes a shuttle and its passengers between orbit and the Moon, to (x, y, z). */
    public static void carry(ShuttleEntity s, ServerLevel to, double x, double y, double z, boolean toMoon, boolean boosterSpent) {
        List<Entity> riders = new ArrayList<>(s.getPassengers());
        s.ejectPassengers();
        UUID id = s.getUUID();
        s.teleportTo(to, x, y, z, Set.of(), s.getYRot(), 0);
        String line = toMoon ? arrivalLine(to, x, z) : "§b✦ Orbit again. §7The Moon falls away behind you.";
        for (Entity e : riders) {
            e.teleportTo(to, x, y + 1, z, Set.of(), e.getYRot(), e.getXRot());
            if (e instanceof ServerPlayer sp) {
                OrbitService.PENDING.add(new OrbitService.Remount(sp.getUUID(), id, to.dimension(), 60));
                sp.displayClientMessage(Component.literal(line), false);
                if (toMoon) {
                    if (boosterSpent) sp.displayClientMessage(Component.literal("§7The Adeptus Lunar Booster burns out on the way."), false);
                    ModAdvancements.award(sp, "moon_landing");
                }
            }
        }
        to.playSound(null, x, y, z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.NEUTRAL, 2.0F, toMoon ? 0.5F : 1.0F);
    }

    // ================================================================================================================ the Ark
    /** The Moon's seed in this world. */
    public static long seed(ServerLevel moon) {
        return LunarSurfaceGenerator.seed(moon.getChunkSource().randomState());
    }

    /** The middle of the Ark's hall floor. */
    public static BlockPos ark(ServerLevel moon) {
        Moon.Spot s = Moon.ark(seed(moon), DateALiveConfig.moonArk());
        return new BlockPos(s.x(), Moon.arkFloor(DateALiveConfig.moonTerrain(), DateALiveConfig.moonArk()), s.z());
    }

    /** Where the Ark's throne is (the boss's, round 34). */
    public static BlockPos throne(ServerLevel moon) {
        Moon.Spot s = Moon.ark(seed(moon), DateALiveConfig.moonArk());
        int[] o = ShipLayout.turn(Moon.Ark.THRONE[0], Moon.Ark.THRONE[2], s.quarters());
        return ark(moon).offset(o[0], Moon.Ark.THRONE[1], o[1]);
    }

    static String arrivalLine(ServerLevel moon, double x, double z) {
        BlockPos a = ark(moon);
        return Moon.arrival(a.getX() + 0.5 - x, a.getZ() + 0.5 - z);
    }

    /** Walking into the Ark's hall: "The Hidden Ark", and what she sees. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer sp) || sp.tickCount % 20 != 0 || !(sp.level() instanceof ServerLevel l) || !onMoon(l)) return;
        if (sp.getPersistentData().getBoolean(SEEN_ARK)) return;
        BlockPos a = ark(l);
        if (!Moon.Ark.inside(sp.getX() - (a.getX() + 0.5), sp.getY() - a.getY(), sp.getZ() - (a.getZ() + 0.5))) return;
        sp.getPersistentData().putBoolean(SEEN_ARK, true);
        ModAdvancements.award(sp, "lunar_ark");
        sp.displayClientMessage(Component.literal("§4✦ DEM's Hidden Lunar Ark. §7The throne at its heart stands empty. For now."), false);
    }
}
