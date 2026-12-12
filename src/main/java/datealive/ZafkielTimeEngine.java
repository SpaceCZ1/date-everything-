package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Zafkiel's time rewind ("Yud Bet").
 *
 * WHAT IS REWOUND: normal blocks, the position and health of living things, and mobs that died in the meantime come
 * back. Things that appeared in the meantime (mob drops, mobs, arrows...) are erased.
 *
 * WHAT IS LEFT ALONE ON PURPOSE: chests, barrels, shulker boxes, furnaces, machines - every block that has a block entity -
 * and everything stored in them. Their contents cannot be restored, so the rewind never touches them: it does not put a
 * broken one back, does not remove a placed one, and does not take anything out of one.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class ZafkielTimeEngine {

    /** Items with this mark are never erased by a rewind (see step 1 of executeYudBet). */
    public static final String KEEP_KEY = "temporal_keep";

    // FIX: every record now knows its dimension (the lists used to mix up Overworld, Nether, End and Shadow Realm)
    public record EntitySnapshot(ResourceKey<Level> dimension, double x, double y, double z, float health, long timestamp) {}
    public record BlockSnapshot(ResourceKey<Level> dimension, BlockPos pos, BlockState oldState, long timestamp) {}
    public record DeadEntityRecord(ResourceKey<Level> dimension, CompoundTag nbt, double x, double y, double z, long timestamp) {}
    private record KeepZone(ResourceKey<Level> dimension, BlockPos pos) {}

    // A rolling buffer of everything that has happened in the server
    private static final Map<UUID, LinkedList<EntitySnapshot>> ENTITY_HISTORY = new ConcurrentHashMap<>();
    private static final LinkedList<BlockSnapshot> BLOCK_HISTORY = new LinkedList<>();
    private static final LinkedList<DeadEntityRecord> DEAD_HISTORY = new LinkedList<>();
    private static final List<KeepZone> KEEP_ZONES = new ArrayList<>();

    /** Whether anyone on the server can rewind time (TemporalDropHandler.canRewindTime): only then is history kept. Looked at
     *  every second. (docs/38: it used to record every living thing on the server, every second, whether or not anyone could
     *  ever rewind.) Chests' spilled items are protected either way. */
    static volatile boolean recording;

    static boolean anyRewinder(net.minecraft.server.MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (TemporalDropHandler.canRewindTime(p)) return true;
        return false;
    }

    /** History nobody can use: let go. */
    static void forgetHistory() {
        ENTITY_HISTORY.clear();
        BLOCK_HISTORY.clear();
        DEAD_HISTORY.clear();
    }

    // 1. Record Block Breaks
    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel().isClientSide()) return;
        ServerLevel level = (ServerLevel) event.getLevel();

        // FIX: blocks with a block entity (chests, barrels, shulker boxes, machines...) are not rewound, and whatever spills
        // out of one when it is broken must not be erased as a "future item" either.
        if (event.getState().hasBlockEntity()) {
            markKeepZone(level, event.getPos());
            return;
        }
        if (!recording) return;
        BLOCK_HISTORY.addLast(new BlockSnapshot(level.dimension(), event.getPos().immutable(), event.getState(), level.getGameTime()));
    }

    // 2. Record Block Placements
    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!recording || event.getLevel().isClientSide() || event.getPlacedBlock().isAir()) return;
        // FIX: a chest or machine you placed stays where it is (rewinding would remove it)
        if (event.getPlacedBlock().hasBlockEntity()) return;

        ServerLevel level = (ServerLevel) event.getLevel();
        BLOCK_HISTORY.addLast(new BlockSnapshot(level.dimension(), event.getPos().immutable(), Blocks.AIR.defaultBlockState(), level.getGameTime()));
    }

    // 3. Record Entity Movements & Health
    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!recording || !(event.getEntity() instanceof LivingEntity entity) || entity.level().isClientSide()) return;

        // Record their status once per second (every 20 ticks) to save server memory
        if (entity.tickCount % 20 == 0) {
            ENTITY_HISTORY.computeIfAbsent(entity.getUUID(), k -> new LinkedList<>())
                    .addLast(new EntitySnapshot(entity.level().dimension(), entity.getX(), entity.getY(), entity.getZ(), entity.getHealth(), entity.level().getGameTime()));
        }
    }

    // 4. Record explosions
    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel().isClientSide()) return;
        ServerLevel level = (ServerLevel) event.getLevel();
        long currentTime = level.getGameTime();

        for (BlockPos pos : event.getAffectedBlocks()) {
            BlockState oldState = level.getBlockState(pos);
            if (oldState.isAir()) continue;
            if (oldState.hasBlockEntity()) {   // FIX: not rewound, and its drops are protected
                markKeepZone(level, pos);
                continue;
            }
            if (recording) BLOCK_HISTORY.addLast(new BlockSnapshot(level.dimension(), pos.immutable(), oldState, currentTime));
        }
    }

    // 5. Record deaths (so the dead can be brought back)
    @SubscribeEvent
    public static void onEntityDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!recording || entity.level().isClientSide() || entity instanceof Player) return;

        CompoundTag nbt = new CompoundTag();
        if (entity.saveAsPassenger(nbt)) {
            DEAD_HISTORY.addLast(new DeadEntityRecord(entity.level().dimension(), nbt, entity.getX(), entity.getY(), entity.getZ(), entity.level().getGameTime()));
        }
    }

    private static void markKeepZone(ServerLevel level, BlockPos pos) {
        KEEP_ZONES.add(new KeepZone(level.dimension(), pos.immutable()));
    }

    // 6. Memory Cleanup (Cull history older than 45 seconds to prevent server lag!)
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        // Items that spill out of a broken chest appear in the same tick it is broken: mark them now so a rewind never erases them
        if (!KEEP_ZONES.isEmpty()) {
            for (KeepZone zone : KEEP_ZONES) {
                ServerLevel zoneLevel = event.getServer().getLevel(zone.dimension());
                if (zoneLevel == null) continue;
                for (ItemEntity item : zoneLevel.getEntitiesOfClass(ItemEntity.class, new AABB(zone.pos()).inflate(3.0D), e -> e.tickCount <= 5)) {
                    item.getPersistentData().putBoolean(KEEP_KEY, true);
                }
            }
            KEEP_ZONES.clear();
        }

        if (event.getServer().getTickCount() % 20 == 0) {
            boolean now = anyRewinder(event.getServer());
            if (recording && !now) forgetHistory();                 // the last one who could rewind left
            recording = now;
        }

        if (event.getServer().getTickCount() % 100 != 0) return; // Only cull every 5 seconds

        long cutoffTime = event.getServer().overworld().getGameTime() - 900; // 45 Seconds ago

        BLOCK_HISTORY.removeIf(snapshot -> snapshot.timestamp() < cutoffTime);
        DEAD_HISTORY.removeIf(record -> record.timestamp() < cutoffTime);

        for (LinkedList<EntitySnapshot> history : ENTITY_HISTORY.values()) {
            history.removeIf(snapshot -> snapshot.timestamp() < cutoffTime);
        }
        ENTITY_HISTORY.entrySet().removeIf(entry -> entry.getValue().isEmpty());
    }

    // FIX: these lists are static, so they survived leaving a singleplayer world and the next world could replay the old
    // world's history. Forget everything when the server stops.
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        forgetHistory();
        KEEP_ZONES.clear();
        recording = false;
    }

    /** Things a rewind must never erase: items (step 1 decides about those), and things players place or fill with items. */
    private static boolean keepsAcrossRewind(Entity e) {
        return e instanceof ItemEntity
                || e instanceof net.minecraft.world.entity.vehicle.AbstractMinecart
                || e instanceof net.minecraft.world.entity.vehicle.Boat
                || e instanceof net.minecraft.world.entity.decoration.HangingEntity
                || e instanceof net.minecraft.world.entity.decoration.ArmorStand;
    }

    /** True if this stack carries a "dropped at tick X" stamp (see TemporalDropHandler) with X inside the rewound time span. */
    private static boolean isParadoxStack(ItemStack stack, long targetTime) {
        if (stack.isEmpty()) return false;
        CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return data.contains(TemporalDropHandler.STAMP_KEY) && data.copyTag().getLong(TemporalDropHandler.STAMP_KEY) >= targetTime;
    }

    /** The snapshot to go back to, only looking at this dimension. May be null if the entity was never seen here. */
    private static EntitySnapshot pickSnapshot(LinkedList<EntitySnapshot> history, ResourceKey<Level> dimension, long targetTime) {
        EntitySnapshot oldestHere = null;
        for (EntitySnapshot snap : history) {
            if (!snap.dimension().equals(dimension)) continue;
            if (oldestHere == null) oldestHere = snap;
            if (snap.timestamp() >= targetTime) return snap;
        }
        return oldestHere;
    }

    // 7. YUD BET EXECUTION: Physically Rewind Time!
    public static void executeYudBet(ServerLevel level, BlockPos center, int blockRadius, int entityRadius, int secondsToRewind) {
        int rewindTicks = secondsToRewind * 20;
        long currentTime = level.getGameTime();
        long targetTime = currentTime - rewindTicks;
        ResourceKey<Level> dimension = level.dimension();

        AABB cleanupBox = new AABB(center).inflate(entityRadius);

        // =========================================
        // 1. PARADOX PREVENTION: ERASE "FUTURE" ITEMS
        // =========================================
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, cleanupBox)) {
            // FIX: items that a rewind cannot give back from anywhere else are never erased: the gear of a dead player,
            // things a player threw away, and whatever spilled out of a broken chest.
            if (item.getPersistentData().getBoolean(KEEP_KEY)) continue;

            if (item.tickCount < rewindTicks) {
                level.sendParticles(ParticleTypes.SMOKE, item.getX(), item.getY(), item.getZ(), 5, 0.1, 0.1, 0.1, 0.0);
                item.discard();
            } else {
                AbilityExecutor.revertCrystalItem(item);
            }
        }

        // =========================================
        // 2. FUTURE ENTITY ERASURE (Zombies, arrows, etc.)
        // =========================================
        // FIX: items (step 1 decides), boats and minecarts (can be chest boats / chest minecarts), item frames, paintings and
        // armor stands are things players place or fill, so they are not erased.
        List<Entity> allEntities = level.getEntities((Entity) null, cleanupBox, e -> !(e instanceof Player) && !keepsAcrossRewind(e));
        for (Entity entity : allEntities) {
            if (entity.tickCount < rewindTicks) {
                level.sendParticles(ParticleTypes.SQUID_INK, entity.getX(), entity.getY() + 1.0, entity.getZ(), 10, 0.2, 0.2, 0.2, 0.0);
                entity.discard();
            }
        }

        // =========================================
        // 3. CHESTS AND OTHER STORAGE: LEFT ALONE ON PURPOSE
        // =========================================
        // FIX: this step used to scan every chest, barrel and modded storage block (and the Ender Chest) and erase the "paradox"
        // items it found inside. Nothing that is stored is ever taken out of storage now.

        // =========================================
        // 4. THIEF PARADOX CLEANUP (items in the pockets of players)
        // =========================================
        for (ServerPlayer p : level.players()) {
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                if (isParadoxStack(p.getInventory().getItem(i), targetTime)) {
                    p.getInventory().setItem(i, ItemStack.EMPTY);
                    p.displayClientMessage(Component.literal("§8[Yud Bet] Time has corrected itself. A paradox item faded from your inventory."), true);
                }
            }
        }

        // =========================================
        // 4.5 MOB EQUIPMENT PARADOX CLEANUP
        // =========================================
        // Zombies, Foxes, and Piglins can pick up dropped items! We must scrub their hands and armor.
        for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, cleanupBox)) {
            if (mob instanceof Player) continue;
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (isParadoxStack(mob.getItemBySlot(slot), targetTime)) {
                    mob.setItemSlot(slot, ItemStack.EMPTY);
                    level.sendParticles(ParticleTypes.WITCH, mob.getX(), mob.getY() + 1.0, mob.getZ(), 5, 0.2, 0.2, 0.2, 0.0);
                }
            }
        }

        // =========================================
        // 5. REWIND BLOCKS
        // =========================================
        Iterator<BlockSnapshot> blockIt = BLOCK_HISTORY.descendingIterator();
        while (blockIt.hasNext()) {
            BlockSnapshot snap = blockIt.next();
            if (!snap.dimension().equals(dimension)) continue;   // FIX: only this dimension's history
            if (snap.timestamp() >= targetTime && snap.pos().closerToCenterThan(center.getCenter(), blockRadius)) {
                // FIX: never overwrite a chest or machine that is standing there now
                if (level.getBlockEntity(snap.pos()) != null) continue;
                level.setBlock(snap.pos(), snap.oldState(), 3);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, snap.pos().getX() + 0.5, snap.pos().getY() + 0.5, snap.pos().getZ() + 0.5, 5, 0.2, 0.2, 0.2, 0);
            }
        }

        // =========================================
        // 6. REWIND LIVING ENTITIES
        // =========================================
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, cleanupBox)) {
            LinkedList<EntitySnapshot> history = ENTITY_HISTORY.get(entity.getUUID());
            if (history != null && !history.isEmpty()) {
                EntitySnapshot targetSnap = pickSnapshot(history, dimension, targetTime);
                if (targetSnap != null) {   // FIX: a snapshot from another dimension is never used
                    entity.teleportTo(targetSnap.x(), targetSnap.y(), targetSnap.z());
                    entity.setHealth(targetSnap.health());
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, entity.getX(), entity.getY() + 1, entity.getZ(), 20, 0.5, 0.5, 0.5, 0.1);
                }
                history.removeIf(snap -> snap.timestamp() >= targetTime);
            }
            // Cleanse any Inverted players or spirits caught in the blast
            AbilityExecutor.revertInversion(entity);
        }

        // =========================================
        // 7. RESURRECT DEAD ENTITIES
        // =========================================
        Iterator<DeadEntityRecord> deadIt = DEAD_HISTORY.iterator();
        while (deadIt.hasNext()) {
            DeadEntityRecord record = deadIt.next();
            if (!record.dimension().equals(dimension)) continue;   // FIX: only this dimension's dead

            if (record.timestamp() >= targetTime) {
                double distSqr = center.distToCenterSqr(record.x(), record.y(), record.z());
                if (distSqr <= entityRadius * entityRadius) {

                    Entity revived = EntityType.loadEntityRecursive(record.nbt(), level, e -> e);
                    if (revived instanceof LivingEntity livingRevived) {

                        LinkedList<EntitySnapshot> history = ENTITY_HISTORY.get(livingRevived.getUUID());
                        EntitySnapshot targetSnap = (history != null && !history.isEmpty()) ? pickSnapshot(history, dimension, targetTime) : null;
                        if (targetSnap != null) {
                            livingRevived.setPos(targetSnap.x(), targetSnap.y(), targetSnap.z());
                            livingRevived.setHealth(targetSnap.health() > 0 ? targetSnap.health() : livingRevived.getMaxHealth());
                        } else {
                            livingRevived.setPos(record.x(), record.y(), record.z());
                            livingRevived.setHealth(livingRevived.getMaxHealth());
                        }

                        level.addFreshEntity(livingRevived);
                        level.sendParticles(ParticleTypes.REVERSE_PORTAL, livingRevived.getX(), livingRevived.getY() + 1, livingRevived.getZ(), 50, 0.5, 1.0, 0.5, 0.2);
                        level.playSound(null, livingRevived.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.HOSTILE, 1.0F, 2.0F);
                        AbilityExecutor.revertInversion(livingRevived);
                    }
                    deadIt.remove();
                }
            }
        }
    }
}
