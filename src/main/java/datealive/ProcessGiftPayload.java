package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ProcessGiftPayload(int targetEntityId) implements CustomPacketPayload {

    public static final Type<ProcessGiftPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "process_gift"));

    public static final StreamCodec<FriendlyByteBuf, ProcessGiftPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.INT, ProcessGiftPayload::targetEntityId, ProcessGiftPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    // =========================================================
    // HELPER: Evaluate the Tier of the Gift given to the NPC!
    // =========================================================
    private static int evaluateGiftTier(ItemStack stack, String favItemRegName) {
        String itemName = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();

        // 3: LOVED (Exact match)
        if (itemName.equals(favItemRegName)) return 3;

        // 0: HATED (Weapons, Armor, Rotten Food, Dirt)
        net.minecraft.world.item.Item item = stack.getItem();
        if (item instanceof net.minecraft.world.item.SwordItem ||
                item instanceof net.minecraft.world.item.AxeItem ||
                item instanceof net.minecraft.world.item.BowItem ||
                item instanceof net.minecraft.world.item.ArmorItem ||
                itemName.equals("minecraft:rotten_flesh") ||
                itemName.equals("minecraft:spider_eye") ||
                itemName.equals("minecraft:dirt") ||
                itemName.equals("minecraft:cobblestone")) {
            return 0;
        }

        // 2: LIKED (All Foods, All Flowers, and Valuables)
        if (stack.has(net.minecraft.core.component.DataComponents.FOOD) ||
                stack.is(net.minecraft.tags.ItemTags.FLOWERS) ||
                itemName.equals("minecraft:diamond") ||
                itemName.equals("minecraft:emerald") ||
                itemName.equals("minecraft:gold_ingot") ||
                itemName.equals("minecraft:amethyst_shard")) {
            return 2;
        }

        // 1: NEUTRAL (Everything else)
        return 1;
    }

    public static void handleData(ProcessGiftPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player.containerMenu instanceof GiftMenu giftMenu && giftMenu.targetEntityId == payload.targetEntityId()) {
                ItemStack giftItem = giftMenu.getGiftContainer().getItem(0);
                if (giftItem.isEmpty()) return;

                Entity targetEntity = player.level().getEntity(payload.targetEntityId());
                // FIX: only a spirit you are allowed to date and are standing next to (a sealed spirit only takes gifts from her owner)
                if (targetEntity instanceof LivingEntity targetMob && PayloadChecks.canDate(player, targetMob)) {
                    String currentItemName = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(giftItem.getItem()).toString();
                    long currentTime = player.level().getGameTime(); // Get exact current tick

                    // === PLAYER TO PLAYER DATING EVALUATION ===
                    if (targetMob instanceof Player spiritPlayer) {
                        long lastDate = spiritPlayer.getData(DateALiveMod.LAST_DATE_TIME);

                        int wait = PayloadChecks.ticksLeft(lastDate, currentTime, DateALiveConfig.giftCooldownTicks());
                        if (wait > 0) {
                            player.displayClientMessage(Component.literal("§cThis Spirit has already been asked out recently! Try again in " + PayloadChecks.waitText(wait) + "."), true);
                        } else {
                            String favItem = spiritPlayer.getData(DateALiveMod.FAVORITE_ITEM);
                            if (favItem.equals(currentItemName)) {
                                giftItem.shrink(1);
                                // FIX: remember this request, so DateResponsePayload only accepts an answer to a request that was really made
                                spiritPlayer.getPersistentData().putString("pending_date_from", player.getUUID().toString());
                                spiritPlayer.getPersistentData().putLong("pending_date_time", currentTime);
                                PacketDistributor.sendToPlayer((ServerPlayer) spiritPlayer, new OpenDateRequestPayload(player.getUUID().toString(), player.getName().getString()));
                                player.displayClientMessage(Component.literal("§dYou offered her favorite item! Waiting for response..."), true);
                            } else {
                                player.displayClientMessage(Component.literal("§cShe doesn't seem interested in this item... You need to learn her favorite!"), true);
                            }
                        }
                    } else {
                        // === NPC TIERED GIFT EVALUATION ===
                        long lastGift = targetMob.getPersistentData().getLong("last_gift_time");
                        // [gifts] cooldownSeconds in the config (0 = no wait). The dating menu shows the same wait.
                        int wait = PayloadChecks.ticksLeft(lastGift, currentTime, DateALiveConfig.giftCooldownTicks());
                        if (wait > 0) {
                            player.displayClientMessage(Component.literal("§cShe doesn't want any more gifts right now. Try again in " + PayloadChecks.waitText(wait) + "."), true);
                            player.level().playSound(null, targetMob.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.0F, 1.0F);
                        } else {
                            targetMob.getPersistentData().putLong("last_gift_time", currentTime); // Lock the cooldown

                            int currentAffection = targetMob.getPersistentData().getInt("spirit_affection");
                            String identity = targetMob.getPersistentData().getString("spirit_identity");
                            String favItem = targetMob.getPersistentData().getString("npc_favorite_item");
                            if (favItem.isEmpty()) favItem = "minecraft:bread";

                            // Determine what Tier the item is!
                            int tier = evaluateGiftTier(giftItem, favItem);
                            ModAdvancements.award(player, "first_gift");
                            if (tier == 3) ModAdvancements.award(player, "loved_gift");
                            String giftName = giftItem.getHoverName().getString();   // for her reaction, before the stack shrinks
                            giftItem.shrink(1); // Consume the item
                            boolean isInverse = identity.equals("nahemah") || identity.equals("satan");

                            int affectionChange = 0;

                            if (tier == 3) {
                                affectionChange = 30;
                                if (player.level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.HEART, targetMob.getX(), targetMob.getY() + 2.0, targetMob.getZ(), 5, 0.5, 0.5, 0.5, 0);
                                player.displayClientMessage(Component.literal(isInverse ? "§dShe accepted it, but remains guarded. (+10 Affection)" : "§dShe loved the gift! (+30 Affection)"), true);
                            } else if (tier == 2) {
                                affectionChange = 10;
                                if (player.level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.HEART, targetMob.getX(), targetMob.getY() + 2.0, targetMob.getZ(), 2, 0.5, 0.5, 0.5, 0);
                                player.displayClientMessage(Component.literal(isInverse ? "§aShe barely reacted. (+3 Affection)" : "§aShe smiled. She likes this! (+10 Affection)"), true);
                            } else if (tier == 1) {
                                affectionChange = 2;
                                player.displayClientMessage(Component.literal("§7She accepted the gift, but seems unimpressed."), true);
                            } else {
                                affectionChange = -15;
                                player.level().playSound(null, targetMob.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.0F, 1.0F);
                                if (player.level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.ANGRY_VILLAGER, targetMob.getX(), targetMob.getY() + 2.0, targetMob.getZ(), 3, 0.5, 0.5, 0.5, 0);
                                player.displayClientMessage(Component.literal(isInverse ? "§4She is enraged by this insult! (-30 Affection)" : "§cShe hated that gift! (-15 Affection)"), true);
                            }

// === THE INVERSE NERF ===
                            if (isInverse) {
                                if (affectionChange > 0) affectionChange /= 3; // +30 becomes +10
                                else affectionChange *= 2; // -15 becomes -30
                            }

                            currentAffection += DifficultyService.affection(affectionChange);     // the difficulty (docs/40)
                            targetMob.getPersistentData().putInt("spirit_affection", currentAffection);

                            // FIX: one shared method decides what the new affection does to her mood (rogue / calm / ready to seal)
                            AffectionDecayHandler.refreshMood(targetMob, player);

                            // She says something about the gift (speech bubble), and the journal remembers it
                            SpiritChatter.giftReaction(player, targetMob, giftName, tier);
                            int giftTier = tier;
                            JournalService.record(player, targetMob, entry -> {
                                entry.gifts++;
                                if (giftTier == 3) entry.lovedGift = giftName.toLowerCase(java.util.Locale.ROOT);
                            });
                        }
                    }
                }

                // If the item wasn't consumed (due to cooldown) or if there are leftover items in the stack, pop it safely back into their inventory
                if (!giftItem.isEmpty()) {
                    if (!player.getInventory().add(giftItem)) {
                        player.drop(giftItem, false);
                    }
                }

                // Clear the UI slot and close it
                giftMenu.getGiftContainer().setItem(0, ItemStack.EMPTY);
                player.closeContainer();
            }
        });
    }
}
