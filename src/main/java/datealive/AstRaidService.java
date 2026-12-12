package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The AST hunting your spirits (the numbers are in AstAlert). When your alert reaches the raid threshold and one of your
 * sealed spirits is near you, the AST warn you over the radio and, 30 seconds later, drop a strike team on her.
 * Beat them all: she is grateful, you get steel and the alert falls a lot. Keep her alive until they give up: the alert
 * falls a little. If she falls, despair takes her (she turns into a Demon King).
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class AstRaidService {
    private AstRaidService() {}

    public static final int WARNING_TICKS = 600;
    private static final double SEARCH_RADIUS = 48.0;
    public static final String RAID_TAG = "datealive_raid";

    private static final class Raid {
        final UUID player;
        final UUID spirit;
        final long warnedAt;
        long deadline = -1;
        final List<UUID> soldiers = new ArrayList<>();
        UUID squad;
        ServerBossEvent bar;

        Raid(UUID player, UUID spirit, long warnedAt) {
            this.player = player;
            this.spirit = spirit;
            this.warnedAt = warnedAt;
        }

        boolean started() { return deadline >= 0; }
    }

    private static final Map<UUID, Raid> RAIDS = new HashMap<>();

    /** The server stopped (in single player: you left the world): its raids are forgotten (docs/38). */
    @SubscribeEvent
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        RAIDS.clear();
    }

    // =================================================================================================================
    // RAISING THE ALERT
    // =================================================================================================================

    public static void raise(ServerPlayer player, AstAlert.Cause cause) {
        AstAlert.Rules rules = DateALiveConfig.astRules();
        if (!rules.enabled() || player.getServer() == null) return;
        if (WizardProgress.isWizard(player)) return;                     // a licensed Wizard is one of theirs
        AstAlertData data = AstAlertData.get(player.getServer());
        int crossed = data.of(player.getUUID()).raise(cause, player.level().getGameTime(), rules,
                SpiritProgress.detectability(player, cause) * DifficultyService.factor(Difficulty.Category.ATTENTION) * Compat.attention(player));
        data.changed();
        if (crossed == rules.raidThreshold()) {
            player.sendSystemMessage(Component.literal("§c[AST] Intercepted: \"Spirit activity confirmed around " + player.getName().getString()
                    + ". Strike team authorized.\" Keep your spirits close!"));
        } else if (crossed == AstAlert.WATCH) {
            player.sendSystemMessage(Component.literal("§b[AST] Intercepted: \"Unusual Reiryoku readings around " + player.getName().getString()
                    + ". Keep watching.\" The AST have noticed you."));
        }
    }

    /** Every player within radius of pos (spacequakes, a Demon King appearing). */
    public static void raiseNear(ServerLevel level, BlockPos pos, double radius, AstAlert.Cause cause) {
        for (ServerPlayer p : level.players()) {
            if (p.blockPosition().distSqr(pos) <= radius * radius) raise(p, cause);
        }
    }

    public static int alertOf(ServerPlayer player) {
        return player.getServer() == null ? 0 : AstAlertData.get(player.getServer()).of(player.getUUID()).level();
    }

    // =================================================================================================================
    // EVERY SECOND
    // =================================================================================================================

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int tick = server.getTickCount();
        if (tick % 20 != 0) return;
        AstAlert.Rules rules = DateALiveConfig.astRules();
        AstAlertData data = AstAlertData.get(server);

        if (tick % 1200 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) data.of(p.getUUID()).decay(rules);
            data.changed();
        }

        for (Raid raid : new ArrayList<>(RAIDS.values())) step(server, raid, rules);

        if (!rules.enabled()) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (RAIDS.containsKey(p.getUUID())) continue;
            long now = p.level().getGameTime();
            AstAlert alert = data.of(p.getUUID());
            if (!alert.raidDue(now, rules)) continue;
            LivingEntity target = target(p);
            if (target == null) continue;                    // none of your spirits around: they wait for a better moment
            alert.raidStarted(now);
            data.changed();
            warn(p, target, now);
        }
    }

    /** Your sealed spirit nearest to you, if the AST can reach her (Overworld only). */
    static LivingEntity target(ServerPlayer player) {
        if (player.level().dimension() != Level.OVERWORLD) return null;
        String me = player.getUUID().toString();
        List<LivingEntity> mine = player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(SEARCH_RADIUS),
                e -> e.isAlive() && e.getPersistentData().getBoolean("is_spirit_ritual") && e.getPersistentData().getBoolean("is_sealed")
                        && !e.getPersistentData().getBoolean("is_inverse") && me.equals(e.getPersistentData().getString("sealed_by")));
        return mine.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
    }

    private static void warn(ServerPlayer player, LivingEntity spirit, long now) {
        RAIDS.put(player.getUUID(), new Raid(player.getUUID(), spirit.getUUID(), now));
        String name = SpiritPersona.name(spirit);
        player.sendSystemMessage(Component.literal("§c[AST] Intercepted: \"Target " + name + " located. Strike team dropping in 30 seconds.\""));
        player.playNotifySound(SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 2.0F, 1.2F);
        SpiritChatter.speak(player, spirit, ChatterPrompts.raidWarning(), SpiritLines.pick(SpiritLines.RAID_WARNING, SpiritChatter::random), null);
    }

    private static void step(MinecraftServer server, Raid raid, AstAlert.Rules rules) {
        ServerPlayer player = server.getPlayerList().getPlayer(raid.player);
        if (player == null) {
            end(server, raid, AstAlert.Outcome.CALLED_OFF, null);
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        Entity found = level.getEntity(raid.spirit);
        LivingEntity spirit = found instanceof LivingEntity l && l.isAlive() ? l : null;

        if (!raid.started()) {
            if (now < raid.warnedAt + WARNING_TICKS) return;
            if (spirit == null || player.level().dimension() != Level.OVERWORLD) {
                end(server, raid, AstAlert.Outcome.CALLED_OFF, null);      // she is out of reach: they call it off
                return;
            }
            spawnSquad(level, player, spirit, raid, rules, now);
            return;
        }

        if (AstCampService.held(raid.spirit)) {                    // they got her
            end(server, raid, AstAlert.Outcome.CAPTURED, spirit);
            return;
        }
        for (UUID id : AstSquadService.roster(raid.squad)) if (!raid.soldiers.contains(id)) raid.soldiers.add(id);   // backup joins
        int alive = 0;
        for (UUID id : raid.soldiers) {
            if (level.getEntity(id) instanceof LivingEntity s && s.isAlive()) alive++;
        }
        if (raid.bar != null) raid.bar.setProgress(raid.soldiers.isEmpty() ? 0F : (float) alive / raid.soldiers.size());

        if (spirit != null && alive > 0) BunkerService.astSiege(level, spirit, raid.soldiers);   // she's in a bunker: they break in
        if (spirit == null) {
            end(server, raid, AstAlert.Outcome.ESCAPED, null);         // she is out of their reach (summoned away, unloaded...)
        } else if (spirit.getPersistentData().getBoolean("is_inverse") || !spirit.getPersistentData().getBoolean("is_sealed")) {
            end(server, raid, AstAlert.Outcome.LOST, spirit);
        } else if (alive == 0) {
            end(server, raid, AstAlert.Outcome.WON, spirit);
        } else if (now >= raid.deadline) {
            end(server, raid, AstAlert.Outcome.ESCAPED, spirit);
        }
    }

    private static void spawnSquad(ServerLevel level, ServerPlayer player, LivingEntity spirit, Raid raid, AstAlert.Rules rules, long now) {
        int alert = AstAlertData.get(level.getServer()).of(player.getUUID()).level();
        int size = AstAlert.squadSize(alert, rules);
        List<AstSoldierEntity> team = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            AstSoldierEntity ast = DateALiveMod.AST_SOLDIER.get().create(level);
            if (ast == null) continue;
            double angle = level.random.nextDouble() * Math.PI * 2;
            double dist = 16 + level.random.nextDouble() * 8;
            ast.setPos(spirit.getX() + Math.cos(angle) * dist, spirit.getY() + 15.0, spirit.getZ() + Math.sin(angle) * dist);
            ast.finalizeSpawn(level, level.getCurrentDifficultyAt(ast.blockPosition()), MobSpawnType.EVENT, null);
            ast.getPersistentData().putString(RAID_TAG, player.getUUID().toString());
            ast.setPersistenceRequired();
            ast.setTarget(spirit);
            level.addFreshEntity(ast);
            level.sendParticles(ParticleTypes.CLOUD, ast.getX(), ast.getY(), ast.getZ(), 20, 1.0, 1.0, 1.0, 0.1);
            raid.soldiers.add(ast.getUUID());
            team.add(ast);
        }
        raid.squad = AstSquadService.form(level, team, spirit, player, null, alert);      // they fight as a team
        raid.deadline = now + rules.raidTicks();
        raid.bar = new ServerBossEvent(Component.literal("AST Strike Team: protect " + SpiritPersona.name(spirit)),
                BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
        raid.bar.setProgress(1.0F);
        raid.bar.addPlayer(player);
        level.playSound(null, spirit.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.5F, 2.0F);
        player.sendSystemMessage(Component.literal("§c[AST] \"Engage!\" " + raid.soldiers.size() + " AST wizards are after "
                + SpiritPersona.name(spirit) + ". Protect her!"));
    }

    private static void end(MinecraftServer server, Raid raid, AstAlert.Outcome outcome, LivingEntity spirit) {
        RAIDS.remove(raid.player, raid);
        if (raid.bar != null) raid.bar.removeAllPlayers();
        AstSquadService.disband(raid.squad);
        AstAlertData data = AstAlertData.get(server);
        data.of(raid.player).raidEnded(outcome);
        data.changed();
        ServerPlayer player = server.getPlayerList().getPlayer(raid.player);

        if (outcome != AstAlert.Outcome.WON) {               // whoever is left flies off
            for (ServerLevel level : server.getAllLevels()) {
                for (UUID id : raid.soldiers) {
                    if (level.getEntity(id) instanceof AstSoldierEntity s && s.isAlive()) {
                        level.sendParticles(ParticleTypes.CLOUD, s.getX(), s.getY() + 1.0, s.getZ(), 15, 0.5, 0.5, 0.5, 0.1);
                        s.discard();
                    }
                }
            }
        }
        if (player == null || !raid.started()) return;

        switch (outcome) {
            case WON -> {
                ModAdvancements.award(player, "raid_won");
                int steel = 2 + player.getRandom().nextInt(3);
                ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(DateALiveMod.STEEL_INGOT.get(), steel));
                player.sendSystemMessage(Component.literal("§a[AST] \"Strike team down... all units, fall back!\" You protected "
                        + (spirit == null ? "her" : SpiritPersona.name(spirit)) + ". (+" + steel + " steel salvaged)"));
                if (spirit != null) {
                    int affection = spirit.getPersistentData().getInt(ConversationService.AFFECTION) + DifficultyService.affection(5);
                    spirit.getPersistentData().putInt(ConversationService.AFFECTION, affection);
                    DateEventService.addMemory(spirit, player.getUUID(), "the day you fought off the AST to protect her");
                    SpiritChatter.speak(player, spirit, ChatterPrompts.raidWon(player.getName().getString()),
                            SpiritLines.pick(SpiritLines.RAID_WON, SpiritChatter::random), null);
                    JournalService.record(player, spirit, null);
                }
            }
            case ESCAPED -> {
                player.sendSystemMessage(Component.literal("§b[AST] \"Target lost. Withdrawing.\" They gave up, for now."));
                if (spirit != null) {
                    SpiritChatter.speak(player, spirit, ChatterPrompts.raidEscaped(), SpiritLines.pick(SpiritLines.RAID_ESCAPED, SpiritChatter::random), null);
                }
            }
            case LOST -> player.sendSystemMessage(Component.literal("§4[AST] \"Target down. Mission complete.\" The AST are leaving..."));
            case CAPTURED -> player.sendSystemMessage(Component.literal("§4[AST] \"Package secured. All units, return to base.\""));
            case CALLED_OFF -> { }
        }
    }

    // =================================================================================================================
    // OTHER EVENTS
    // =================================================================================================================

    /** Killing AST soldiers outside a raid makes them angrier. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof AstSoldierEntity soldier) || soldier.level().isClientSide()) return;
        if (!soldier.getPersistentData().getString(RAID_TAG).isEmpty()) return;
        if (event.getSource().getEntity() instanceof ServerPlayer killer) raise(killer, AstAlert.Cause.AST_KILLED);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Raid raid = RAIDS.get(event.getEntity().getUUID());
        if (raid != null && event.getEntity().getServer() != null) end(event.getEntity().getServer(), raid, AstAlert.Outcome.CALLED_OFF, null);
    }

    /** For tests and the journal. */
    static boolean raidOn(ServerPlayer player) {
        return RAIDS.containsKey(player.getUUID());
    }

    static List<UUID> soldiersOf(ServerPlayer player) {
        Raid raid = RAIDS.get(player.getUUID());
        return raid == null ? List.of() : List.copyOf(raid.soldiers);
    }
}
