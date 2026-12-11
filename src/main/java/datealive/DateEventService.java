package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Date events (the rules are in DateEvent): a few seconds after you arrive at the date spot, something may happen.
 * Until it is over, the date talk waits. Doing it well raises the date bonus and gives her a memory of you.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class DateEventService {
    private DateEventService() {}

    private static final int START_DELAY_TICKS = 100;
    private static final String MEMORIES = "date_memories_";      // + player UUID: shared memories she keeps
    public static final int MAX_MEMORIES = 10;
    private static final String RIBBON = "datealive_ribbon";
    private static final String AMBUSH_TAG = "datealive_ambush";

    private static final Set<Item> SWEET = Set.of(Items.COOKIE, Items.CAKE, Items.PUMPKIN_PIE, Items.HONEY_BOTTLE, Items.SWEET_BERRIES,
            Items.GLOW_BERRIES, Items.MELON_SLICE, Items.APPLE, Items.GOLDEN_APPLE);
    private static final Set<Item> WARM = Set.of(Items.BAKED_POTATO, Items.BREAD, Items.COOKED_BEEF, Items.COOKED_PORKCHOP, Items.COOKED_CHICKEN,
            Items.COOKED_MUTTON, Items.COOKED_RABBIT, Items.COOKED_COD, Items.COOKED_SALMON, Items.MUSHROOM_STEW, Items.RABBIT_STEW,
            Items.BEETROOT_SOUP, Items.SUSPICIOUS_STEW);
    private static final Set<Item> SHINY = Set.of(Items.DIAMOND, Items.EMERALD, Items.AMETHYST_SHARD, Items.GOLD_INGOT, Items.LAPIS_LAZULI,
            Items.PRISMARINE_CRYSTALS, Items.NAUTILUS_SHELL, Items.QUARTZ);

    private static final class Active {
        final UUID player;
        final UUID spirit;
        final DatePlace place;
        final long startAt;
        DateEvent event;
        final List<UUID> mobs = new ArrayList<>();
        UUID ribbon;

        Active(UUID player, UUID spirit, DatePlace place, long startAt) {
            this.player = player;
            this.spirit = spirit;
            this.place = place;
            this.startAt = startAt;
        }
    }

    private static final Map<UUID, Active> BY_PLAYER = new HashMap<>();

    /** The server stopped (in single player: you left the world): its date events are forgotten (they'd carry on in the next world you open) (docs/38). */
    @SubscribeEvent
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        BY_PLAYER.clear();
    }

    /** Tests only: choose the event instead of rolling for it (null in the game). */
    static DateEvent.Kind testKind;

    // =================================================================================================================
    // STARTING
    // =================================================================================================================

    /** DateService: the two of you just arrived. Maybe something happens a few seconds later. */
    public static void arrived(ServerPlayer player, LivingEntity spirit, DatePlan plan) {
        DateEvent.Rules rules = DateALiveConfig.dateEventRules();
        if (rules.chancePercent() <= 0 || SpiritChatter.random(100) >= rules.chancePercent()) return;
        BY_PLAYER.put(player.getUUID(), new Active(player.getUUID(), spirit.getUUID(), plan.place,
                player.level().getGameTime() + START_DELAY_TICKS));
    }

    /** DateService: the date is over (talked, missed, logged out...). */
    public static void dateEnded(UUID player, MinecraftServer server) {
        Active a = BY_PLAYER.remove(player);
        if (a != null && server != null) clearRibbon(server, a);
    }

    private static void begin(ServerPlayer player, LivingEntity spirit, Active a, DatePlan plan, long now) {
        ServerLevel level = player.serverLevel();
        boolean monstersAllowed = level.getDifficulty() != Difficulty.PEACEFUL;
        DateEvent ev = testKind != null ? DateEvent.of(testKind, DateEvent.wishesAt(a.place).get(0), now)
                : DateEvent.pick(a.place, monstersAllowed, now, SpiritChatter::random);
        if (ev.kind == DateEvent.Kind.AMBUSH && spawnAmbush(level, player, spirit, a) == 0) {
            ev = DateEvent.of(DateEvent.Kind.STAY, null, now);              // no room for monsters here: something calmer
        }
        if (ev.kind == DateEvent.Kind.LOST) dropRibbon(level, spirit, a);
        if (ev.kind == DateEvent.Kind.AMBUSH) ev.monsters(a.mobs.size());
        a.event = ev;
        plan.extend(ev.deadline - now);
        String playerName = player.getName().getString();
        String fallback = SpiritLines.fill(SpiritLines.pick(SpiritLines.EVENT_START.get(ev.kind), SpiritChatter::random), playerName,
                ev.wish == null ? "" : ev.wish.phrase, a.place.phrase);
        SpiritChatter.speak(player, spirit, ev.started(a.place, playerName), fallback, null);
        bar(player, "§e" + ev.task(a.place, SpiritPersona.name(spirit), now));
    }

    // =================================================================================================================
    // EVERY SECOND
    // =================================================================================================================

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0 || BY_PLAYER.isEmpty()) return;
        for (Active a : new ArrayList<>(BY_PLAYER.values())) {
            ServerPlayer player = server.getPlayerList().getPlayer(a.player);
            DatePlan plan = player == null ? null : DateService.planOf(player);
            if (player == null || plan == null || !plan.spirit.equals(a.spirit) || plan.phase() == DatePlan.Phase.DONE) {
                dateEnded(a.player, server);
                continue;
            }
            long now = player.level().getGameTime();
            Entity found = player.serverLevel().getEntity(a.spirit);
            LivingEntity spirit = found instanceof LivingEntity l && l.isAlive() ? l : null;
            if (a.event == null) {
                if (plan.phase() != DatePlan.Phase.ARRIVED || spirit == null) dateEnded(a.player, server);   // you talked first: no event
                else if (now >= a.startAt) begin(player, spirit, a, plan, now);
                continue;
            }
            DateEvent ev = a.event;
            if (spirit == null) {
                ev.fail();
            } else if (ev.kind == DateEvent.Kind.STAY) {
                ev.stay(spirit.distanceTo(player) <= DateEvent.STAY_DISTANCE, 20);
            } else if (ev.kind == DateEvent.Kind.AMBUSH) {
                ev.monsters(alive(player.serverLevel(), a.mobs));
            }
            ev.timeCheck(now);
            if (ev.running()) {
                if (server.getTickCount() % 40 == 0) bar(player, "§e" + ev.task(a.place, SpiritPersona.name(spirit), now));
            } else {
                finish(player, spirit, a, plan, "");
            }
        }
    }

    private static void finish(ServerPlayer player, LivingEntity spirit, Active a, DatePlan plan, String item) {
        DateEvent ev = a.event;
        BY_PLAYER.remove(a.player, a);
        if (player.getServer() != null) clearRibbon(player.getServer(), a);
        boolean success = ev.result() == DateEvent.Result.SUCCESS;
        DateEvent.Rules rules = DateALiveConfig.dateEventRules();
        plan.eventResult(success, rules);
        if (spirit == null) return;
        String playerName = player.getName().getString();
        String fallback = success
                ? SpiritLines.fill(SpiritLines.pick(SpiritLines.EVENT_SUCCESS.get(ev.kind), SpiritChatter::random), playerName, item, a.place.phrase)
                : SpiritLines.pick(SpiritLines.EVENT_FAILED, SpiritChatter::random);
        SpiritChatter.speak(player, spirit, ev.ended(playerName, item), fallback, null);
        ServerLevel level = player.serverLevel();
        if (success) {
            ModAdvancements.award(player, "date_event");
            addMemory(spirit, player.getUUID(), ev.memory(a.place, item));
            level.sendParticles(ParticleTypes.HEART, spirit.getX(), spirit.getY() + 2.0, spirit.getZ(), 6, 0.6, 0.4, 0.6, 0);
            level.playSound(null, spirit.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 1.0F, 1.3F);
            bar(player, "§d" + SpiritPersona.name(spirit) + " won't forget that! Date bonus +" + rules.bonus() + ". Now talk to her.");
        } else {
            bar(player, "§7That didn't go as planned (date bonus -" + rules.penalty() + "). Talk to her anyway.");
        }
        JournalService.record(player, spirit, null);
    }

    private static int alive(ServerLevel level, List<UUID> mobs) {
        int n = 0;
        for (UUID id : mobs) {
            if (level.getEntity(id) instanceof LivingEntity l && l.isAlive()) n++;
        }
        return n;
    }

    // =================================================================================================================
    // HANDING HER SOMETHING
    // =================================================================================================================

    /** Right-clicking her with what she wished for (or her ribbon) completes the event instead of opening the menu. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != InteractionHand.MAIN_HAND) return;
        Active a = BY_PLAYER.get(player.getUUID());
        if (a == null || a.event == null || !a.event.running() || !event.getTarget().getUUID().equals(a.spirit)) return;
        if (!(event.getTarget() instanceof LivingEntity spirit)) return;
        ItemStack held = event.getItemStack();
        boolean right = switch (a.event.kind) {
            case WISH -> accepts(a.event.wish, held);
            case LOST -> isRibbon(held, a.spirit);
            default -> false;
        };
        if (!right) return;                                   // anything else: the dating menu opens as usual
        DatePlan plan = DateService.planOf(player);
        if (plan == null) return;
        String item = a.event.kind == DateEvent.Kind.LOST ? "her ribbon" : held.getHoverName().getString().toLowerCase(java.util.Locale.ROOT);
        held.shrink(1);
        a.event.delivered();
        finish(player, spirit, a, plan, a.event.kind == DateEvent.Kind.LOST ? "" : item);
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    public static boolean accepts(DateEvent.Wish wish, ItemStack stack) {
        if (stack.isEmpty() || wish == null) return false;
        return switch (wish) {
            case SWEET -> SWEET.contains(stack.getItem());
            case FLOWER -> stack.is(ItemTags.FLOWERS) || stack.is(ItemTags.SMALL_FLOWERS);
            case WARM -> WARM.contains(stack.getItem());
            case SHINY -> SHINY.contains(stack.getItem());
        };
    }

    public static boolean isRibbon(ItemStack stack, UUID spirit) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && spirit.toString().equals(data.copyTag().getString(RIBBON));
    }

    // =================================================================================================================
    // MONSTERS AND THE RIBBON
    // =================================================================================================================

    private static int spawnAmbush(ServerLevel level, ServerPlayer player, LivingEntity spirit, Active a) {
        boolean night = WorldSpots.at(level, spirit.blockPosition()).night();
        int count = 3 + (night ? 1 : 0);
        List<EntityType<? extends Mob>> types = switch (a.place) {
            case DESERT -> List.of(EntityType.HUSK, EntityType.HUSK, EntityType.SPIDER);
            case SNOW -> List.of(EntityType.STRAY, EntityType.ZOMBIE, EntityType.STRAY);
            default -> List.of(EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER);
        };
        for (int i = 0; i < count; i++) {
            BlockPos pos = spotNear(level, spirit.blockPosition(), 9, 13);
            if (pos == null) continue;
            Mob mob = types.get(i % types.size()).create(level);
            if (mob == null) continue;
            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
            mob.setPersistenceRequired();
            if (mob.getType() != EntityType.SPIDER && mob.getType() != EntityType.HUSK) {
                mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));   // so daylight doesn't end the fight for you
                mob.setDropChance(EquipmentSlot.HEAD, 0.0F);
            }
            mob.getPersistentData().putString(AMBUSH_TAG, a.player.toString());
            mob.setTarget(player);
            level.addFreshEntity(mob);
            level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY() + 1.0, mob.getZ(), 10, 0.3, 0.5, 0.3, 0.02);
            a.mobs.add(mob.getUUID());
        }
        if (!a.mobs.isEmpty()) level.playSound(null, spirit.blockPosition(), SoundEvents.ZOMBIE_AMBIENT, SoundSource.HOSTILE, 1.0F, 0.8F);
        return a.mobs.size();
    }

    private static void dropRibbon(ServerLevel level, LivingEntity spirit, Active a) {
        BlockPos pos = spotNear(level, spirit.blockPosition(), 10, 16);
        if (pos == null) pos = spirit.blockPosition();
        ItemStack ribbon = new ItemStack(Items.PINK_DYE);
        ribbon.set(DataComponents.CUSTOM_NAME, Component.literal(SpiritPersona.name(spirit) + "'s ribbon"));
        CompoundTag tag = new CompoundTag();
        tag.putString(RIBBON, a.spirit.toString());
        ribbon.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, ribbon);
        item.setGlowingTag(true);
        item.setUnlimitedLifetime();
        level.addFreshEntity(item);
        a.ribbon = item.getUUID();
    }

    private static void clearRibbon(MinecraftServer server, Active a) {
        if (a.ribbon == null) return;
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(a.ribbon) instanceof ItemEntity item) item.discard();
        }
        a.ribbon = null;
    }

    /** A spot 'min'..'max' blocks away where something can stand (air for two blocks, ground below), or null. */
    private static BlockPos spotNear(ServerLevel level, BlockPos center, int min, int max) {
        for (int tries = 0; tries < 12; tries++) {
            double angle = level.random.nextDouble() * Math.PI * 2;
            int dist = min + level.random.nextInt(max - min + 1);
            int x = center.getX() + (int) Math.round(Math.cos(angle) * dist);
            int z = center.getZ() + (int) Math.round(Math.sin(angle) * dist);
            for (int dy = 0; dy <= 6; dy++) {
                for (int sign : new int[]{1, -1}) {
                    BlockPos p = new BlockPos(x, center.getY() + dy * sign, z);
                    BlockState below = level.getBlockState(p.below());
                    if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir() && below.isSolid()) return p;
                }
            }
        }
        return null;
    }

    // =================================================================================================================
    // MEMORIES
    // =================================================================================================================

    public static void addMemory(LivingEntity spirit, UUID player, String text) {
        CompoundTag data = spirit.getPersistentData();
        String key = MEMORIES + player;
        ListTag list = data.getList(key, Tag.TAG_STRING);
        list.add(StringTag.valueOf(text));
        while (list.size() > MAX_MEMORIES) list.remove(0);
        data.put(key, list);
    }

    public static List<String> memories(LivingEntity spirit, UUID player) {
        ListTag list = spirit.getPersistentData().getList(MEMORIES + player, Tag.TAG_STRING);
        List<String> out = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) out.add(list.getString(i));
        return out;
    }

    // =================================================================================================================
    // FOR OTHER CLASSES
    // =================================================================================================================

    /** What you still have to do for her before the date talk ("Bring her something sweet"), or null. */
    public static String busy(ServerPlayer player, LivingEntity spirit) {
        Active a = BY_PLAYER.get(player.getUUID());
        if (a == null || !a.spirit.equals(spirit.getUUID())) return null;
        if (a.event == null) return null;                    // not started yet: talking now simply skips it
        return a.event.running() ? a.event.shortTask() : null;
    }

    /** For tests: the running event of this player, or null. */
    static DateEvent eventOf(ServerPlayer player) {
        Active a = BY_PLAYER.get(player.getUUID());
        return a == null ? null : a.event;
    }

    static List<UUID> ambushOf(ServerPlayer player) {
        Active a = BY_PLAYER.get(player.getUUID());
        return a == null ? List.of() : List.copyOf(a.mobs);
    }

    static UUID ribbonOf(ServerPlayer player) {
        Active a = BY_PLAYER.get(player.getUUID());
        return a == null ? null : a.ribbon;
    }

    private static void bar(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal(text), true);
    }
}
