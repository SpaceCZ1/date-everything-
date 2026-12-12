package datealive;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Getting to orbit and back (docs/31). A shuttle climbing past the launch altitude over the overworld burns its cells and comes
 * out in orbit right above; one flying down out of the field comes out high above the same spot on Earth. Its passengers go
 * with it and are back in their seats a moment later. Anyone who falls out of the field without a shuttle falls to Earth.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class OrbitService {
    private OrbitService() {}

    public static boolean inOrbit(Level level) {
        return level != null && level.dimension().equals(DateALiveMod.ORBIT);
    }

    public static boolean travelOn(Level l) {
        return l.getGameRules().getBoolean(DateALiveMod.ORBIT_TRAVEL_RULE);
    }

    /** Players to seat again in their shuttle once both have arrived: who, which shuttle, where, and how long to keep trying. */
    record Remount(UUID player, UUID shuttle, ResourceKey<Level> level, int ticks) {}

    static final List<Remount> PENDING = new ArrayList<>();

    // ================================================================================================================ shuttles
    /** Each tick, from the shuttle: whether it crosses, and if so, takes it (and its passengers) across. */
    public static void crossing(ShuttleEntity s, ServerLevel level) {
        if (!travelOn(level) || s.getServer() == null) return;
        Orbit.TravelRules t = DateALiveConfig.orbitTravelRules();
        Orbit.Cross c = Orbit.crossing(level.dimension().equals(Level.OVERWORLD), inOrbit(level), s.getY(), t);
        if (c == Orbit.Cross.NONE) return;
        ServerLevel to = s.getServer().getLevel(c == Orbit.Cross.TO_ORBIT ? DateALiveMod.ORBIT : Level.OVERWORLD);
        if (to == null) return;
        if (c == Orbit.Cross.TO_ORBIT && !s.burnForOrbit(level)) {
            s.setDeltaMovement(s.getDeltaMovement().x, -0.3, s.getDeltaMovement().z);
            s.hurtMarked = true;
            return;
        }
        boolean up = c == Orbit.Cross.TO_ORBIT;
        carry(s, to, Orbit.across(s.getX(), up, t), up ? t.arrivalY() : t.returnY(), Orbit.across(s.getZ(), up, t), up);
    }

    /** Takes a shuttle and its passengers to another world, at (x, y, z). */
    public static void carry(ShuttleEntity s, ServerLevel to, double x, double y, double z, boolean up) {
        List<Entity> riders = new ArrayList<>(s.getPassengers());
        s.ejectPassengers();
        UUID id = s.getUUID();
        s.teleportTo(to, x, y, z, Set.of(), s.getYRot(), 0);
        for (Entity e : riders) {
            e.teleportTo(to, x, y + 1, z, Set.of(), e.getYRot(), e.getXRot());
            if (e instanceof ServerPlayer sp) {
                PENDING.add(new Remount(sp.getUUID(), id, to.dimension(), 60));
                sp.displayClientMessage(Component.literal(up ? "§b✦ Orbit. The field drifts below you." : "§6✦ Re-entry. Earth below."), true);
                if (up) ModAdvancements.award(sp, "orbit_reached");
            }
        }
        to.playSound(null, x, y, z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.NEUTRAL, 2.0F, up ? 0.6F : 1.2F);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        remount(event.getServer());
    }

    /** Seats arriving passengers again, once both they and their shuttle are there. */
    static void remount(MinecraftServer server) {
        if (PENDING.isEmpty()) return;
        List<Remount> keep = new ArrayList<>();
        for (Iterator<Remount> it = PENDING.iterator(); it.hasNext(); ) {
            Remount r = it.next();
            it.remove();
            ServerPlayer p = server.getPlayerList().getPlayer(r.player());
            ServerLevel l = server.getLevel(r.level());
            Entity s = l == null ? null : l.getEntity(r.shuttle());
            if (p != null && s instanceof ShuttleEntity && p.level() == l && !p.isPassenger()) {
                p.startRiding(s, true);
                continue;
            }
            if (r.ticks() > 1 && p != null) keep.add(new Remount(r.player(), r.shuttle(), r.level(), r.ticks() - 1));
        }
        PENDING.addAll(keep);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PENDING.clear();
    }

    // ================================================================================================================ falling out
    /** Anyone (not in a shuttle) who falls out of the bottom of the field falls to Earth. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player p = event.getEntity();
        if (!(p instanceof ServerPlayer sp) || !inOrbit(sp.level()) || sp.isPassenger() || sp.getServer() == null) return;
        Orbit.TravelRules t = DateALiveConfig.orbitTravelRules();
        if (!t.fallToEarth() || !travelOn(sp.level()) || sp.getY() >= t.reentryY()) return;
        ServerLevel earth = sp.getServer().getLevel(Level.OVERWORLD);
        if (earth == null) return;
        sp.teleportTo(earth, Orbit.across(sp.getX(), false, t), t.returnY(), Orbit.across(sp.getZ(), false, t), Set.of(), sp.getYRot(), sp.getXRot());
        sp.displayClientMessage(Component.literal("§6✦ You fall out of orbit, toward Earth."), true);
    }

    /** Mining Exospheric Realizite: "Heart of the Rock". */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer sp && event.getState().is(DateALiveMod.REALIZITE_ORE.get())) ModAdvancements.award(sp, "realizite_mined");
    }
}
