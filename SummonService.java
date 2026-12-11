package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Summoning a sealed spirit to your side from the Spirit Journal. Works across dimensions and from unloaded areas: if she
 * is not loaded, the area where she was last seen is loaded for a few seconds until she is there, then she comes.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class SummonService {
    private SummonService() {}

    /** Keeps the area around her last position loaded while she is fetched; expires by itself after 5 seconds. */
    private static final TicketType<ChunkPos> TICKET = TicketType.create("datealive_summon", Comparator.comparingLong(ChunkPos::toLong), 100);
    private static final int WAIT_TICKS = 100;

    private record Pending(UUID player, UUID spirit, ServerLevel level, long until) {}
    private static final List<Pending> PENDING = new ArrayList<>();

    /** The server stopped (in single player: you left the world): its spirits still on their way are forgotten (each one holds on to its world) (docs/38). */
    @SubscribeEvent
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        PENDING.clear();
    }

    public static void summon(ServerPlayer player, UUID spiritId) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        SpiritJournal journal = SpiritJournal.get(server);
        JournalEntry e = journal.find(player.getUUID(), spiritId);
        if (e != null && e.sealedByYou && (e.status.equals("captured") || AstCampService.held(spiritId))) {
            String camp = AstCampService.where(server, spiritId);
            tell(player, "§c" + e.name + " is held by the AST" + (camp == null ? "" : " at " + camp) + ". Break her out first.");
            return;
        }
        if (e == null || !e.sealedByYou || !e.status.equals("sealed")) {
            tell(player, "§cOnly a spirit sealed to you can be summoned.");
            return;
        }
        long now = server.overworld().getGameTime();
        int cooldown = DateALiveConfig.summonCooldownTicks();
        if (e.lastSummon != 0 && now - e.lastSummon < cooldown) {
            long secs = (e.lastSummon + cooldown - now + 19) / 20;
            tell(player, "§c" + e.name + " can't answer your call yet (" + (secs / 60) + ":" + String.format("%02d", secs % 60) + ").");
            return;
        }
        for (Pending p : PENDING) if (p.spirit.equals(spiritId)) return;       // already on her way

        LivingEntity spirit = JournalService.findLoaded(server, spiritId);
        if (spirit != null && AstCaptureService.contained(spirit)) {
            tell(player, "§c" + e.name + " is caught in an AST containment field! Break it before it closes!");
            return;
        }
        if (spirit != null) {
            arrive(player, spirit, now);
            return;
        }
        ResourceLocation dim = ResourceLocation.tryParse(e.dimension);
        ServerLevel level = dim == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, dim));
        if (level == null) {
            tell(player, "§c" + e.name + " can't be reached.");
            return;
        }
        ChunkPos chunk = new ChunkPos(BlockPos.containing(e.x, e.y, e.z));
        level.getChunkSource().addRegionTicket(TICKET, chunk, 2, chunk);
        PENDING.add(new Pending(player.getUUID(), spiritId, level, now + WAIT_TICKS));
        tell(player, "§dCalling " + e.name + "...");
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) return;
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();
        for (Iterator<Pending> it = PENDING.iterator(); it.hasNext(); ) {
            Pending p = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(p.player);
            if (player == null) {
                it.remove();
                continue;
            }
            Entity found = p.level.getEntity(p.spirit);
            if (found instanceof LivingEntity spirit && spirit.isAlive()) {
                it.remove();
                arrive(player, spirit, now);
            } else if (now >= p.until) {
                it.remove();
                JournalEntry e = SpiritJournal.get(server).find(p.player, p.spirit);
                tell(player, "§c" + (e == null ? "She" : e.name) + " couldn't be reached. Try again closer to where she was.");
            }
        }
    }

    /** She appears next to the player (from any dimension) and starts following again. */
    static void arrive(ServerPlayer player, LivingEntity spirit, long now) {
        UUID id = spirit.getUUID();
        ServerLevel from = (ServerLevel) spirit.level();
        if (spirit.isSleeping()) spirit.stopSleeping();                // she was asleep in her Spirit Bed
        from.sendParticles(ParticleTypes.PORTAL, spirit.getX(), spirit.getY() + 1.0, spirit.getZ(), 30, 0.5, 1.0, 0.5, 0.1);
        ServerLevel to = player.serverLevel();
        double x = player.getX() + 1.0, y = player.getY(), z = player.getZ() + 1.0;
        spirit.teleportTo(to, x, y, z, Set.of(), player.getYRot(), 0.0F);
        Entity moved = to.getEntity(id);                       // after a change of dimension she is a new entity
        if (!(moved instanceof LivingEntity arrived)) {
            tell(player, "§cShe couldn't come.");
            return;
        }
        arrived.getPersistentData().putInt("spirit_mode", 0);          // follow, not stay
        arrived.getPersistentData().putInt("interaction_ticks", 0);
        ModAdvancements.award(player, "summon");
        to.sendParticles(ParticleTypes.PORTAL, x, y + 1.0, z, 40, 0.5, 1.0, 0.5, 0.1);
        to.playSound(null, arrived.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 1.0F, 1.2F);
        JournalService.record(player, arrived, entry -> entry.lastSummon = now);
        SpiritChatter.speak(player, arrived, ChatterPrompts.summoned(player.getName().getString()),
                SpiritLines.pick(SpiritLines.SUMMONED, SpiritChatter::random), null);
    }

    private static void tell(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal(text), true);
    }

    /** For tests: is a summon waiting for this spirit to load? */
    static boolean pending(UUID spirit) {
        for (Pending p : PENDING) if (p.spirit.equals(spirit)) return true;
        return false;
    }
}
