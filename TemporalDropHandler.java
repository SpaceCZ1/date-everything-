package datealive;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Stamps fresh drops with the game tick they appeared on, so Zafkiel's "Yud Bet" (ZafkielTimeEngine)
 * can erase items that did not exist yet at the moment time is rewound to.
 *
 * FIX: the old version stamped EVERY drop of EVERY mob with a different number. Items with different
 * data never stack, so loot from different kills stopped stacking. Now:
 *  1. drops are only stamped when somebody nearby can actually use time magic, and
 *  2. the stamp is removed again once it is too old to matter (the engine only remembers about
 *     45 seconds), which makes the item completely normal again.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public class TemporalDropHandler {

    // Same key that ZafkielTimeEngine looks for
    public static final String STAMP_KEY = "temporal_drop_time";

    // ZafkielTimeEngine keeps 900 ticks of history and Yud Bet rewinds at most 800 ticks
    private static final long STAMP_LIFETIME_TICKS = 1000L;

    // Yud Bet affects a 100 block radius around the caster, plus some room for the caster moving
    private static final double RANGE_SQR = 128.0D * 128.0D;

    @SubscribeEvent
    public static void onEntityDrop(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;

        // FIX: a dead player's gear is never a "paradox" item. A rewind cannot give it back from anywhere else, so it must not be
        // stamped, and the rewind must not erase it from the ground either.
        if (entity instanceof Player) {
            for (ItemEntity drop : event.getDrops()) {
                drop.getPersistentData().putBoolean(ZafkielTimeEngine.KEEP_KEY, true);
            }
            return;
        }

        if (!isRewinderNearby(entity)) return;

        long currentTime = entity.level().getGameTime();
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putLong(STAMP_KEY, currentTime));
            drop.setItem(stack);
        }
    }

    // Clean old stamps out of player inventories (every 5 seconds)
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % 100 != 0) return;

        long now = player.level().getGameTime();
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            stripIfExpired(inventory.getItem(i), now);
        }
    }

    // ...and off items lying on the ground
    @SubscribeEvent
    public static void onItemTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ItemEntity item) || item.level().isClientSide()) return;
        if (item.tickCount % 100 != 0) return;

        ItemStack stack = item.getItem();
        if (stripIfExpired(stack, item.level().getGameTime())) {
            item.setItem(stack);
        }
    }

    private static boolean stripIfExpired(ItemStack stack, long now) {
        if (stack.isEmpty()) return false;
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.contains(STAMP_KEY)) return false;

        long stamp = data.copyTag().getLong(STAMP_KEY);
        if (now - stamp < STAMP_LIFETIME_TICKS) return false;

        // CustomData.update removes the whole component when nothing is left in it,
        // so the stack becomes identical to a normal one and stacks again.
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(STAMP_KEY));
        return true;
    }

    private static boolean isRewinderNearby(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return false;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.distanceToSqr(entity) > RANGE_SQR) continue;
            if (canRewindTime(player)) return true;
        }
        return false;
    }

    // Everybody who can reach "Yud Bet (12)": Kurumi, a Shido who sealed her, a resonance
    // partner, or a Haniel who is mimicking her.
    static boolean canRewindTime(Player player) {
        return "zafkiel".equals(player.getData(DateALiveMod.SPIRIT_TYPE))
                || "zafkiel".equals(player.getData(DateALiveMod.SECONDARY_SPIRIT_TYPE)) || "zafkiel".equals(player.getData(DateALiveMod.TERTIARY_SPIRIT_TYPE))
                || "zafkiel".equals(player.getData(DateALiveMod.HANIEL_MIMIC_TARGET))
                || player.getData(DateALiveMod.SEALED_SPIRITS).contains("zafkiel");
    }

    // FIX: things a player throws away are not erased by a rewind either (they would simply be deleted from the world)
    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        event.getEntity().getPersistentData().putBoolean(ZafkielTimeEngine.KEEP_KEY, true);
    }
}
