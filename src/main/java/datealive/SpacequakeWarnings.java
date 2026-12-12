package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Spacequake countdown (the texts and numbers are in SpacequakeWarning): a red bar for everyone near a coming quake with
 * the time left, the distance and the direction, a warning when you stand in the blast zone, and the Spacequake Shelter
 * as a personal bunker: standing next to it, the blast cannot hurt you. SpacequakeEvents calls in here.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class SpacequakeWarnings {
    private SpacequakeWarnings() {}

    private static final Map<SpacequakeEvents.PendingSpacequake, Map<UUID, ServerBossEvent>> BARS = new IdentityHashMap<>();
    private static ServerLevel blastLevel;

    /** Every tick of a pending quake. */
    public static void tick(SpacequakeEvents.PendingSpacequake quake) {
        if (quake.ticks % 10 != 0 || quake.ticks <= 0) return;
        ServerLevel level = quake.level;
        Map<UUID, ServerBossEvent> bars = BARS.computeIfAbsent(quake, q -> new HashMap<>());
        for (ServerPlayer p : level.players()) {
            double dx = quake.pos.getX() + 0.5 - p.getX(), dz = quake.pos.getZ() + 0.5 - p.getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            ServerBossEvent bar = bars.get(p.getUUID());
            if (dist > SpacequakeWarning.BAR_RANGE) {
                if (bar != null) bar.removePlayer(p);
                continue;
            }
            if (bar == null) {
                bar = new ServerBossEvent(Component.literal("Spacequake"), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_20);
                bars.put(p.getUUID(), bar);
            }
            bar.setName(Component.literal(SpacequakeWarning.barText(quake.ticks, dx, dz)));
            bar.setProgress(SpacequakeWarning.progress(quake.ticks, quake.total));
            bar.addPlayer(p);
            if (quake.ticks % 40 == 0 && SpacequakeWarning.inBlastZone(dist)) {
                p.displayClientMessage(Component.literal(sheltered(p) ? "§aYou're in a Spacequake Shelter's protection. The blast can't reach you here."
                        : "§cYou're in the blast zone! Get inside a bunker or next to a Spacequake Shelter, or run."), true);
            }
        }
        if (quake.ticks <= 600) {                             // the air starts to tear in the last 30 seconds
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, quake.pos.getX() + 0.5, quake.pos.getY() + 2, quake.pos.getZ() + 0.5,
                    30, 3, 3, 3, 0.05);
        }
    }

    /** The quake went off (or was cancelled): its bars go away. */
    public static void done(SpacequakeEvents.PendingSpacequake quake) {
        Map<UUID, ServerBossEvent> bars = BARS.remove(quake);
        if (bars != null) for (ServerBossEvent b : bars.values()) b.removeAllPlayers();
    }

    /** Runs the explosion; while it runs, players next to a shelter take no blast damage. */
    public static void detonate(ServerLevel level, BlockPos center, Runnable explosion) {
        blastLevel = level;
        try {
            explosion.run();
        } finally {
            blastLevel = null;
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (blastLevel == null || !(event.getEntity() instanceof Player p) || p.level() != blastLevel) return;
        if (!event.getSource().is(DamageTypeTags.IS_EXPLOSION) || !sheltered(p)) return;
        event.setCanceled(true);
        if (p instanceof net.minecraft.server.level.ServerPlayer sp) ModAdvancements.award(sp, "shelter");
        p.displayClientMessage(Component.literal("§aThe Spacequake Shelter protected you from the blast."), true);
    }

    /** Is the player protected: inside a bunker, or near a lone Spacequake Shelter, whose core has HP? */
    public static boolean sheltered(Player p) {
        return BunkerService.coverFor(p) != null;
    }

    /** For tests. */
    static ServerBossEvent barOf(SpacequakeEvents.PendingSpacequake quake, ServerPlayer p) {
        Map<UUID, ServerBossEvent> bars = BARS.get(quake);
        return bars == null ? null : bars.get(p.getUUID());
    }
}
