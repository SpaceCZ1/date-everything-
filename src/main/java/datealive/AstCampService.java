package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * AST field camps (the layout is in AstCapture). When the containment field finishes, the AST build a small camp
 * 300-500 blocks away, lock her in a cell of iron bars and leave a squad of guards. Break the lock on top of the cell
 * (the AST radar block) to free her: she follows you home.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class AstCampService {
    private AstCampService() {}

    public static final String HELD = "ast_held";
    public static final int GUARDS = 4;

    private static final Set<UUID> HELD_IDS = new HashSet<>();
    private static boolean loaded;

    // =================================================================================================================
    // TAKING HER
    // =================================================================================================================

    public static void takeToCamp(ServerLevel level, LivingEntity spirit, UUID owner) {
        ensureLoaded(level.getServer());
        level.sendParticles(ParticleTypes.CLOUD, spirit.getX(), spirit.getY() + 1, spirit.getZ(), 40, 1, 1, 1, 0.2);
        level.playSound(null, spirit.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.6F);

        int[] xz = AstCapture.campSpot(spirit.getX(), spirit.getZ(), level.random::nextDouble);
        level.getChunk(xz[0] >> 4, xz[1] >> 4);                       // load (or generate) the place first
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, xz[0], xz[1]);
        BlockPos base = new BlockPos(xz[0], y, xz[1]);
        build(level, base);

        double fromX = spirit.getX(), fromZ = spirit.getZ();
        spirit.teleportTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);
        CompoundTag d = spirit.getPersistentData();
        d.putBoolean(HELD, true);
        if (spirit instanceof SpiritEntity se) se.setSpiritMode(1);
        else d.putInt("spirit_mode", 1);
        if (spirit instanceof Mob mob) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        spirit.setHealth(Math.max(spirit.getHealth(), spirit.getMaxHealth() * 0.5F));

        List<AstSoldierEntity> guards = new ArrayList<>();
        for (int i = 0; i < GUARDS; i++) {
            AstSoldierEntity g = DateALiveMod.AST_SOLDIER.get().create(level);
            if (g == null) continue;
            double a = i * Math.PI / 2 + Math.PI / 4;
            g.setPos(base.getX() + 0.5 + Math.cos(a) * 3, base.getY(), base.getZ() + 0.5 + Math.sin(a) * 3);
            g.finalizeSpawn(level, level.getCurrentDifficultyAt(g.blockPosition()), MobSpawnType.EVENT, null);
            g.setPersistenceRequired();
            level.addFreshEntity(g);
            guards.add(g);
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
        int alert = player == null ? 70 : AstRaidService.alertOf(player);
        AstSquadService.form(level, guards, null, null, new double[]{base.getX() + 0.5, base.getY(), base.getZ() + 0.5}, alert);

        AstCampData.get(level.getServer()).add(new AstCampData.Camp(spirit.getUUID(), owner, level.dimension().location().toString(),
                base.getX(), base.getY(), base.getZ(), level.getGameTime(), SpiritPersona.name(spirit)));
        HELD_IDS.add(spirit.getUUID());

        if (player != null) {
            double dx = base.getX() - fromX, dz = base.getZ() - fromZ;
            player.sendSystemMessage(Component.literal("§c[AST] Intercepted: \"Target secured. Holding her at field camp X: " + base.getX()
                    + ", Z: " + base.getZ() + ".\" (" + (int) Math.sqrt(dx * dx + dz * dz) + " m " + SpacequakeWarning.direction(dx, dz)
                    + "). Break the lock on top of her cell to free " + SpiritPersona.name(spirit) + "."));
            JournalService.record(player, spirit, null);
        }
    }

    /** The camp around `base` (where she stands). Leaves unbreakable blocks alone. */
    static void build(ServerLevel level, BlockPos base) {
        for (AstCapture.Part p : AstCapture.LAYOUT) {
            BlockPos pos = base.offset(p.dx(), p.dy(), p.dz());
            BlockState now = level.getBlockState(pos);
            if (now.getDestroySpeed(level, pos) < 0) continue;
            BlockState want = switch (p.piece()) {
                case FLOOR -> Blocks.POLISHED_ANDESITE.defaultBlockState();
                case BARS -> Blocks.IRON_BARS.defaultBlockState();
                case LOCK -> DateALiveMod.AST_RADAR_BLOCK.get().defaultBlockState();
                case LIGHT -> Blocks.SEA_LANTERN.defaultBlockState();
                case AIR -> Blocks.AIR.defaultBlockState();
            };
            if (!now.is(want.getBlock())) level.setBlock(pos, want, 3);
        }
    }

    // =================================================================================================================
    // WATCHING THE CAMPS
    // =================================================================================================================

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) return;
        ensureLoaded(server);
        if (HELD_IDS.isEmpty()) return;
        AstCampData data = AstCampData.get(server);
        for (AstCampData.Camp camp : new ArrayList<>(data.camps())) {
            ServerLevel level = levelOf(server, camp.dimension);
            if (level == null) continue;
            BlockPos her = new BlockPos(camp.x, camp.y, camp.z);
            if (!level.isLoaded(her)) continue;
            BlockPos lock = her.offset(AstCapture.LOCK[0], AstCapture.LOCK[1], AstCapture.LOCK[2]);
            if (!level.getBlockState(lock).is(DateALiveMod.AST_RADAR_BLOCK.get())) {
                free(server, level, camp, nearestPlayer(level, lock, 16));
                continue;
            }
            Entity e = level.getEntity(camp.spirit);
            if (e instanceof LivingEntity spirit && spirit.distanceToSqr(her.getX() + 0.5, her.getY(), her.getZ() + 0.5) > 2.25) {
                spirit.teleportTo(her.getX() + 0.5, her.getY(), her.getZ() + 0.5);    // she stays in her cell
            }
            ServerPlayer intruder = nearestPlayer(level, her, AstCapture.GUARD_RANGE);
            if (intruder != null && !camp.alerted) {
                camp.alerted = true;
                intruder.displayClientMessage(Component.literal("§c[AST] \"Intruder at the perimeter!\""), true);
                for (AstSoldierEntity g : level.getEntitiesOfClass(AstSoldierEntity.class, intruder.getBoundingBox().inflate(40), g -> g.isAlive())) {
                    AstSquadService.say(g, AstSquadPlan.Call.INTRUDER);
                    break;
                }
            } else if (intruder == null) {
                camp.alerted = false;
            }
        }
    }

    private static void free(MinecraftServer server, ServerLevel level, AstCampData.Camp camp, ServerPlayer freer) {
        AstCampData.get(server).remove(camp.spirit);
        HELD_IDS.remove(camp.spirit);
        ServerPlayer owner = server.getPlayerList().getPlayer(camp.owner);
        ModAdvancements.award(owner, "camp_rescue");
        if (freer != owner) ModAdvancements.award(freer, "camp_rescue");
        Entity e = level.getEntity(camp.spirit);
        if (e instanceof LivingEntity spirit) {
            CompoundTag d = spirit.getPersistentData();
            d.remove(HELD);
            if (spirit instanceof SpiritEntity se) se.setSpiritMode(0);
            else d.putInt("spirit_mode", 0);
            d.putInt(ConversationService.AFFECTION, d.getInt(ConversationService.AFFECTION) + 10);
            DateEventService.addMemory(spirit, camp.owner, "the day you broke her out of the AST camp");
            level.sendParticles(ParticleTypes.HEART, spirit.getX(), spirit.getY() + 2, spirit.getZ(), 10, 0.6, 0.4, 0.6, 0);
            level.playSound(null, spirit.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.NEUTRAL, 1.0F, 1.0F);
            SpeechBubbles.say(spirit, SpiritLines.pick(SpiritLines.FREED, SpiritChatter::random));
            if (owner != null) JournalService.record(owner, spirit, null);
        }
        Component msg = Component.literal("§a" + camp.name + " is free! She follows you home. (+10 affection)");
        if (owner != null) owner.sendSystemMessage(msg);
        if (freer != null && freer != owner) freer.sendSystemMessage(Component.literal("§aYou broke " + camp.name + " out of the AST camp."));
    }

    // =================================================================================================================
    // KEEPING HER SAFE (AND STILL) WHILE HELD
    // =================================================================================================================

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity().getPersistentData().getBoolean(HELD)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target == null) return;
        if (event.getEntity().getPersistentData().getBoolean(HELD)) event.setCanceled(true);          // she can't fight from her cell
        else if (event.getEntity() instanceof AstSoldierEntity && target.getPersistentData().getBoolean(HELD)) {
            event.setCanceled(true);                                                                  // and the AST leave their prisoner alone
        }
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        HELD_IDS.clear();
        loaded = false;
    }

    // =================================================================================================================
    // FOR OTHER CLASSES
    // =================================================================================================================

    /** Is she held at an AST camp? */
    public static boolean held(UUID spirit) {
        return HELD_IDS.contains(spirit);
    }

    /** "the AST camp at X: 120, Z: -340", or null. */
    public static String where(MinecraftServer server, UUID spirit) {
        ensureLoaded(server);
        AstCampData.Camp c = AstCampData.get(server).of(spirit);
        return c == null ? null : "the AST camp at X: " + c.x + ", Z: " + c.z;
    }

    private static void ensureLoaded(MinecraftServer server) {
        if (loaded || server == null) return;
        loaded = true;
        HELD_IDS.clear();
        for (AstCampData.Camp c : AstCampData.get(server).camps()) HELD_IDS.add(c.spirit);
    }

    private static ServerLevel levelOf(MinecraftServer server, String dimension) {
        ResourceLocation id = ResourceLocation.tryParse(dimension);
        return id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    private static ServerPlayer nearestPlayer(ServerLevel level, BlockPos pos, double range) {
        ServerPlayer best = null;
        double bestD = range * range;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || !p.isAlive()) continue;
            double d = p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            if (d <= bestD) {
                bestD = d;
                best = p;
            }
        }
        return best;
    }

    static void reset() {
        HELD_IDS.clear();
        loaded = false;
    }
}
