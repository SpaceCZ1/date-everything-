package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = DateALiveMod.MODID)
public class DatingAndSealingSystem {

    @SubscribeEvent
    public static void onSpiritInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()) return;
        Player player = event.getEntity();

        LivingEntity target = null;
        boolean isPlayerSpirit = false;
        String identity = "";

        if (event.getTarget() instanceof Player targetPlayer) {
            if (PayloadChecks.isDatablePlayerSpirit(targetPlayer)) {
                target = targetPlayer;
                isPlayerSpirit = true;
                identity = targetPlayer.getData(DateALiveMod.SPIRIT_TYPE);
            }
        } else if (event.getTarget() instanceof LivingEntity mob && mob.getPersistentData().getBoolean("is_spirit_ritual")) {
            target = mob;
            identity = mob.getPersistentData().getString("spirit_identity");
            if (identity.isEmpty()) identity = "sandalphon";
        }

        if (target == null) return;

        // Keep Mode Toggling (Shift + Right Click for NPCs ONLY)
        // FIX: this event fires once per hand. The main hand click was cancelled on the server only, so the client carried
        // on and sent the off hand click too: the mode switched twice and ended up where it started.
        if (event.getHand() == InteractionHand.MAIN_HAND && player.isShiftKeyDown()
                && target.getPersistentData().getBoolean("is_sealed") && !isPlayerSpirit) {
            String owner = target.getPersistentData().getString("sealed_by");
            if (player.getUUID().toString().equals(owner)) {
                if (target instanceof SpiritEntity spirit) {
                    int currentMode = spirit.getPersistentData().getInt("spirit_mode");
                    int nextMode = (currentMode + 1) % 3;
                    boolean home = nextMode == SpiritHome.MODE_HOME && SpiritHome.hasHome(spirit);
                    if (home) SpiritHome.goHome(spirit);                 // she has a Spirit Bed: off she goes
                    else spirit.setSpiritMode(nextMode);
                    String modeName = nextMode == 0 ? "Following" : (nextMode == 1 ? "Staying" : home ? "Going home to her Spirit Bed" : "Wandering (30 blocks)");
                    player.displayClientMessage(Component.literal("§d[System] " + spirit.getCustomName().getString() + " is now: " + modeName), true);
                    event.setCanceled(true);
                    event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
                    return;
                }
            }
        }

        // FIX: the owner of a sealed spirit can now open the dating menu below. Gifts and talking are the only way to stop
        // her neglect decay, but the menu used to refuse every sealed spirit. Everybody else still gets the old message.
        boolean isSealed = target.getPersistentData().getBoolean("is_sealed");
        if (isSealed && (isPlayerSpirit || !PayloadChecks.isOwner(player, target))) {
            player.displayClientMessage(Component.literal("§dThis Spirit's power is already sealed."), true);
            return;
        }

        // Mutual Exclusion: True Spirits cannot seal others
        if (isTrueSpiritWhoCannotSeal(player)) {
            player.displayClientMessage(Component.literal("§cTrue Spirits cannot seal others!"), true);
            event.setCanceled(true);
            return;
        }

// === NEW: ROUTE ALL EMPTY-HAND CLICKS TO THE UI HUB ===
        if (player.getItemInHand(event.getHand()).isEmpty() && event.getHand() == InteractionHand.MAIN_HAND) {
            int currentAffection = target.getPersistentData().getInt("spirit_affection");
            if (!isPlayerSpirit) SpiritPersona.refreshName(target);   // spirits from older worlds get their random name here
            String targetName = target.getName().getString();
            if (!isPlayerSpirit) {
                // a sealed spirit only pauses for a moment, so she keeps following you afterwards
                target.getPersistentData().putInt("interaction_ticks", isSealed ? 100 : 600);
            }

            // Extract the favorite item dynamically
            String favItem = "minecraft:bread";
            if (isPlayerSpirit && target instanceof Player p) {
                favItem = p.getData(DateALiveMod.FAVORITE_ITEM);
            } else if (target.getPersistentData().contains("npc_favorite_item")) {
                favItem = target.getPersistentData().getString("npc_favorite_item");
            }

            // How long until she talks again / takes another gift, so the menu can say so BEFORE the player tries.
            // (The server still checks again when the answer or the gift arrives.)
            long nowTick = player.level().getGameTime();
            int talkWaitTicks = 0;
            int giftWaitTicks;
            if (isPlayerSpirit && target instanceof Player waitingSpirit) {
                giftWaitTicks = PayloadChecks.ticksLeft(waitingSpirit.getData(DateALiveMod.LAST_DATE_TIME), nowTick, DateALiveConfig.giftCooldownTicks());
            } else {
                talkWaitTicks = PayloadChecks.ticksLeft(target.getPersistentData().getLong("last_dialogue_time"), nowTick, DateALiveConfig.talkCooldownTicks());
                giftWaitTicks = PayloadChecks.ticksLeft(target.getPersistentData().getLong("last_gift_time"), nowTick, DateALiveConfig.giftCooldownTicks());
            }

            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                // Dates: can she be asked out, or are you already on one with her? At the date spot the talk is free of the wait.
                int dateState = DateService.MENU_NO;
                String dateInfo = "";
                if (!isPlayerSpirit) {
                    JournalService.record(serverPlayer, target, null);          // she is in your Spirit Journal from now on
                    DateService.MenuState date = DateService.menuState(serverPlayer, target);
                    dateState = date.state();
                    dateInfo = date.info();
                    if (DateService.dateTalkReady(serverPlayer, target)) talkWaitTicks = 0;
                }
                // her story (docs/45): what its button says, and whether sealing is open (the story may hold it back)
                Route.Menu story = isPlayerSpirit ? new Route.Menu(Route.Avail.NONE, "") : RouteService.menu(serverPlayer, target);
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(
                        serverPlayer,
                        new OpenDatingMenuPayload(target.getId(), currentAffection, isPlayerSpirit, targetName, identity, favItem, isSealed, talkWaitTicks, giftWaitTicks, dateState, dateInfo,
                                story.avail().ordinal(), story.info(), sealingProblem(player, target) == null)
                );
            }
            event.setCanceled(true);
            event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        }
    }

    // === NEW: EXTRACTED SEALING LOGIC FIRED FROM THE UI PACKET ===
    public static void executeSealing(Player shido, LivingEntity target) {
        // a licensed Wizard can't take a spirit's power into herself: a Realizer and spirit power can't share one body
        if (WizardProgress.isWizard(shido)) {
            shido.displayClientMessage(net.minecraft.network.chat.Component.literal("§c" + WizardProgress.WIZARD_REFUSAL), true);
            return;
        }
        if (shido instanceof net.minecraft.server.level.ServerPlayer sp) ModAdvancements.award(sp, "first_seal");
        boolean isPlayerSpirit = target instanceof Player;
        String identity = target.getPersistentData().getString("spirit_identity");

        if (isPlayerSpirit) {
            identity = ((Player) target).getData(DateALiveMod.SPIRIT_TYPE);
        } else if (identity.isEmpty()) {
            identity = "sandalphon";
        }

        // FIX: purifying a Demon King (Tenka -> Tohka, Inverse Origami -> Origami) used to exist only in
        // SpiritEntity.mobInteract, which the dating menu bypasses. Now every sealing goes through this method.
        if (!isPlayerSpirit) {
            // every Demon King, not just Tenka and Inverse Origami (InverseService knows her angel, also for spirits without a canon inverse)
            String purified = target.getPersistentData().getBoolean("is_inverse") ? InverseService.purifiedIdentity(target.getPersistentData()) : null;
            if (purified != null) {
                identity = purified;
                InverseService.clearInverse(target);
                target.getPersistentData().putString("spirit_identity", purified);
                shido.getPersistentData().putBoolean("purified_inverse_" + purified, true);
                announcePurification(shido, purified, SpiritPersona.name(target));
            }
        }

        String currentSealed = shido.getData(DateALiveMod.SEALED_SPIRITS);
        target.getPersistentData().putBoolean("is_sealed", true);
        DifficultyService.clear(target);                             // no enemy now (docs/40)
        target.getPersistentData().putString("sealed_by", shido.getUUID().toString());
        target.getPersistentData().putInt("interaction_ticks", 0);
        target.getPersistentData().putBoolean("is_rogue", false);

        if (isPlayerSpirit) {
            target.getPersistentData().putBoolean("sealed_by_player_shido", true);
        }

        String newSealed = currentSealed.isEmpty() ? identity : currentSealed + "," + identity;
        shido.setData(DateALiveMod.SEALED_SPIRITS, newSealed);
        SpiritStats.updateShidoStats(shido);

        // FIX: this used to set Shido's SPIRIT_TYPE to the first spirit he sealed. That made her count at 125%, kept her
        // 'equipped' after he lost her, and made a Haniel sealed first weaken every other spirit. Shido's power now comes from
        // his sealed list only. His Reiryoku just starts full when the first corridor opens.
        if (currentSealed.isEmpty()) {
            ReiryokuPool.fill(shido);                                                 // or his magicules, with Tensura (docs/41)
        }

        if (!isPlayerSpirit) {
            SpiritPersona.refreshName(target);
            if (shido instanceof net.minecraft.server.level.ServerPlayer sp) JournalService.record(sp, target, null);
            if (target instanceof SpiritEntity spirit) {
                spirit.setPersistenceRequired();
                spirit.setTarget(null);
                spirit.setSpiritMode(0);
                // FIX: the old sealing path in SpiritEntity did this too: she puts on her own dress (important after a
                // purification, when she was still wearing the Demon King armor) and gets her normal stats back.
                spirit.equipAstralDress(identity);
                spirit.applyBossStats(identity);
            }
        }

        if (shido.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1.0, target.getZ(), 50, 0.5, 1.0, 0.5, 0.1);
            serverLevel.sendParticles(ParticleTypes.FLASH, target.getX(), target.getY() + 1.0, target.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        }

        shido.level().playSound(null, target.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 0.5F);
        if (shido instanceof net.minecraft.server.level.ServerPlayer sp) {
            AstRaidService.raise(sp, AstAlert.Cause.SEAL);   // the AST notice
            DemRaidService.raise(sp, DemThreat.Cause.SEAL);  // and so do DEM
        }
        shido.sendSystemMessage(Component.literal("§d[System]: Corridor established! You have inherited the power of " + identity.toUpperCase() + "."));
        if (java.util.Arrays.asList(currentSealed.split(",")).contains(identity)) {
            shido.sendSystemMessage(Component.literal("§d[System] You already carry " + identity.toUpperCase() + "'s power, so she follows you but her power does not stack."));
        }

        if (isPlayerSpirit && target instanceof Player spiritPlayer) {
            spiritPlayer.sendSystemMessage(Component.literal("§d[System]: Perfect Corridor established with " + shido.getName().getString() + "!"));
        }
    }

    private static void announcePurification(Player shido, String purified, String name) {
        if (shido.level().getServer() == null) return;
        String what = switch (purified) {
            case "sandalphon" -> " has shattered the despair of the Demon King! " + name + " has been purified!";
            case "metatron" -> " has erased the Devil's sins! " + name + " has been purified!";
            default -> " has purified " + name + ", a Demon King!";
        };
        shido.level().getServer().getPlayerList().broadcastSystemMessage(
                Component.literal("§d[System] " + shido.getName().getString() + what), false);
    }

    // === Rules shared by the right-click event and the seal button ===
    /**
     * True Spirits cannot seal anybody. A True Spirit is a player with a Spirit type and no sealed Spirits: a Shido never
     * has a Spirit type of their own, and a Shido who lost every corridor is a plain human again.
     * CLEANUP: the old "has_ever_sealed" flag was read here but never set anywhere, so it never changed the result.
     */
    private static boolean isTrueSpiritWhoCannotSeal(Player player) {
        String currentSpirit = player.getData(DateALiveMod.SPIRIT_TYPE);
        String currentSealed = player.getData(DateALiveMod.SEALED_SPIRITS);
        return !currentSpirit.equals("none") && currentSealed.isEmpty();
    }

    /**
     * FIX: the server never re-checked what the seal button promised (affection 100, a real spirit, ...), so a modified
     * client could seal anything. Returns a message for the player when sealing is not allowed, or null when it is fine.
     */
    public static String sealingProblem(Player shido, LivingEntity target) {
        if (target == shido) return "§cYou cannot seal yourself.";

        if (target instanceof Player other) {
            if (!PayloadChecks.isDatablePlayerSpirit(other)) return "§cThat player is not a Spirit you can seal.";
        } else if (!target.getPersistentData().getBoolean("is_spirit_ritual")) {
            return "§cThat is not a Spirit.";
        }

        if (target.getPersistentData().getBoolean("is_sealed")) return "§dThis Spirit's power is already sealed.";
        if (target.getPersistentData().getInt("spirit_affection") < 100) return "§cShe does not trust you enough yet.";
        if (!(target instanceof Player)) {
            String story = RouteService.sealProblem(target);                // her story isn't at its good ending yet (docs/45)
            if (story != null) return story;
        }
        if (isTrueSpiritWhoCannotSeal(shido)) return "§cTrue Spirits cannot seal others!";
        if (WizardProgress.isWizard(shido)) return "§c" + WizardProgress.WIZARD_REFUSAL;
        return null;
    }
}
