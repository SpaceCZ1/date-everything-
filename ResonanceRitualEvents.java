package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@EventBusSubscriber(modid = DateALiveMod.MODID)
public class ResonanceRitualEvents {

    public static class ActiveRitual {
        public int ticksRemaining = 3600; // 3 Minutes
        public final BlockPos center;
        public final ServerLevel level;
        public final Player player;
        public final String secondarySpirit;

        public ActiveRitual(BlockPos center, ServerLevel level, Player player, String secondarySpirit) {
            this.center = center;
            this.level = level;
            this.player = player;
            this.secondarySpirit = secondarySpirit;
        }
    }

    public static final List<ActiveRitual> RITUALS = new ArrayList<>();

    public static void startRitual(ServerLevel level, BlockPos center, Player player, String secondarySpirit) {
        RITUALS.add(new ActiveRitual(center, level, player, secondarySpirit));

        // === NEW: SERVER-WIDE COORDINATE BROADCAST ===
        String playerName = player.getName().getString();
        String coordinates = "[X: " + center.getX() + ", Y: " + center.getY() + ", Z: " + center.getZ() + "]";

        level.getServer().getPlayerList().broadcastSystemMessage(
                Component.literal("§5[WARNING] Massive Reiryoku surge detected at " + coordinates + "! " + playerName + " is attempting Sephira Resonance!"),
                false
        );
        // ===============================================

        level.playSound(null, center, SoundEvents.WITHER_SPAWN, SoundSource.AMBIENT, 1.0F, 0.5F);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (RITUALS.isEmpty()) return;

        Iterator<ActiveRitual> iterator = RITUALS.iterator();
        while (iterator.hasNext()) {
            ActiveRitual ritual = iterator.next();
            ritual.ticksRemaining--;

            // FAIL 1: Player dies or disconnects
            if (!ritual.player.isAlive() || ritual.player.isRemoved()) {
                ritual.level.playSound(null, ritual.center, SoundEvents.GLASS_BREAK, SoundSource.AMBIENT, 1.0F, 0.5F);
                iterator.remove();
                continue;
            }

            // FAIL 2: Player abandons the altar (20 block radius)
            if (ritual.player.distanceToSqr(ritual.center.getX(), ritual.center.getY(), ritual.center.getZ()) > 400) {
                ritual.level.playSound(null, ritual.center, SoundEvents.GLASS_BREAK, SoundSource.AMBIENT, 1.0F, 0.5F);
                ritual.player.sendSystemMessage(Component.literal("§cYou abandoned the altar! The crystal shattered."));

                // Broadcast the failure to the server
                ritual.level.getServer().getPlayerList().broadcastSystemMessage(
                        Component.literal("§8[System] The Reiryoku surge has dissipated. The Resonance failed."), false
                );

                iterator.remove();
                continue;
            }

            // Visual Effect: Draw a rotating magic circle
            if (ritual.ticksRemaining % 5 == 0) {
                double angle = (ritual.ticksRemaining * 0.1) % (2 * Math.PI);
                double x = ritual.center.getX() + 0.5 + Math.cos(angle) * 20;
                double z = ritual.center.getZ() + 0.5 + Math.sin(angle) * 20;
                ritual.level.sendParticles(ParticleTypes.WITCH, x, ritual.center.getY() + 1, z, 5, 0, 5, 0, 0);
            }

            // AST Drop Pods: Spawn 2 soldiers every 15 seconds
            if (ritual.ticksRemaining % 300 == 0) {
                for (int i = 0; i < 2; i++) {
                    AstSoldierEntity ast = DateALiveMod.AST_SOLDIER.get().create(ritual.level);
                    if (ast != null) {
                        double offsetX = (ritual.level.random.nextDouble() - 0.5) * 30;
                        double offsetZ = (ritual.level.random.nextDouble() - 0.5) * 30;
                        int spawnX = (int) (ritual.center.getX() + offsetX);
                        int spawnZ = (int) (ritual.center.getZ() + offsetZ);

                        // Spawn them in the sky, safely above the terrain
                        int spawnY = Math.max(ritual.center.getY() + 20, ritual.level.getHeight(Heightmap.Types.MOTION_BLOCKING, spawnX, spawnZ) + 15);

                        ast.setPos(spawnX, spawnY, spawnZ);
                        // FIX: finalizeSpawn gives the soldier its gear, its class and its attack goals (without it they just floated around).
                        ast.finalizeSpawn(ritual.level, ritual.level.getCurrentDifficultyAt(ast.blockPosition()), net.minecraft.world.entity.MobSpawnType.EVENT, null);
                        ast.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 400, 0, false, false));
                        ast.setTarget(ritual.player);
                        ritual.level.addFreshEntity(ast);
                    }
                }
                ritual.player.displayClientMessage(Component.literal("§b[AST] Intruder detected! Deploying CR-Units!"), true);
            }

            // VICTORY: Timer hits 0
            if (ritual.ticksRemaining <= 0) {
                ritual.level.playSound(null, ritual.center, SoundEvents.PLAYER_LEVELUP, SoundSource.AMBIENT, 1.0F, 0.5F);
                ritual.level.sendParticles(ParticleTypes.END_ROD, ritual.center.getX(), ritual.center.getY() + 1, ritual.center.getZ(), 200, 2, 2, 2, 0.1);

                // Assign the spirit to her free slot: the second, or (with the Catalyst bound) the third (docs/37)
                Object slot = Westcott.resonance(ritual.player.getData(DateALiveMod.SPIRIT_TYPE), ritual.player.getData(DateALiveMod.SECONDARY_SPIRIT_TYPE),
                        ritual.player.getData(DateALiveMod.TERTIARY_SPIRIT_TYPE), ritual.secondarySpirit, !ritual.player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty(),
                        ritual.player.getData(DateALiveMod.IS_INVERSE), WestcottService.gifts(ritual.player));
                if (slot instanceof String refusal) {                       // things changed during the trial: the crystal comes back
                    ritual.player.displayClientMessage(Component.literal("§c" + refusal), false);
                    net.minecraft.world.item.Item crystal = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                            net.minecraft.resources.ResourceLocation.tryParse(CrystalRelease.crystalId(ritual.secondarySpirit)));
                    if (crystal != net.minecraft.world.item.Items.AIR)
                        net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(ritual.player, new net.minecraft.world.item.ItemStack(crystal));
                    iterator.remove();
                    continue;
                }
                boolean third = slot == Westcott.Slot.TERTIARY;
                ritual.player.setData(third ? DateALiveMod.TERTIARY_SPIRIT_TYPE : DateALiveMod.SECONDARY_SPIRIT_TYPE, ritual.secondarySpirit);
                if (third && ritual.player instanceof net.minecraft.server.level.ServerPlayer sp3) ModAdvancements.award(sp3, "third_sephira");

                // Instantly apply the combined stats and reset their health/mana
                SpiritStats.updateShidoStats(ritual.player);
                ReiryokuPool.fill(ritual.player);                                   // or her magicules, with Tensura (docs/41)

                ritual.player.sendSystemMessage(Component.literal(third ? "§d[SUCCESS] Resonance complete! The Catalyst holds a third Angel!"
                        : "§d[SUCCESS] Resonance complete! You now dual-wield Angels!"));

                // Broadcast success to the server
                ritual.level.getServer().getPlayerList().broadcastSystemMessage(
                        Component.literal("§d[System] A new Dual-Spirit has been born..."), false
                );

                iterator.remove();
            }
        }
    }

    // FIX: this static list survived leaving a singleplayer world. Forget the rituals when the server stops.
    @SubscribeEvent
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        RITUALS.clear();
    }
}