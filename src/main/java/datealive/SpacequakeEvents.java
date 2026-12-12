package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Spacequakes: started by the spacequake ritual (SpacequakeRitual). A countdown (SpacequakeWarnings shows it), then the blast: a
 * crater unless a Spacequake Shelter is near (or gamerule spacequakeCraters is off), a random spirit, an AST squad sent for it, and
 * now and then a new fissure where it struck. The numbers are the config's [spacequakes].
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public class SpacequakeEvents {
    /** A ritual can't start a spacequake this close to one already coming. */
    public static final double BUSY_RANGE = 64;

    public static class PendingSpacequake {
        int ticks;
        /** The whole countdown (the bar is measured against it). */
        final int total;
        BlockPos pos;
        ServerLevel level;
        /** Its ritual was broken: it's called off. */
        boolean cancelled;

        public PendingSpacequake(int ticks, BlockPos pos, ServerLevel level) {
            this(ticks, SpacequakeWarning.TOTAL_TICKS, pos, level);
        }

        public PendingSpacequake(int ticks, int total, BlockPos pos, ServerLevel level) {
            this.ticks = ticks;
            this.total = Math.max(1, total);
            this.pos = pos;
            this.level = level;
        }

        public int ticksLeft() { return ticks; }
        public BlockPos pos() { return pos; }
        public boolean cancelled() { return cancelled; }
    }

    public static final List<PendingSpacequake> activeQuakes = new ArrayList<>();

    static Reiryoku.QuakeRules rules() {
        return DateALiveConfig.reiryokuRules().quakes();
    }

    /** A spacequake at {@code pos} in {@code ticks}. */
    public static PendingSpacequake schedule(ServerLevel level, BlockPos pos, int ticks) {
        PendingSpacequake q = new PendingSpacequake(Math.max(1, ticks), Math.max(1, ticks), pos.immutable(), level);
        activeQuakes.add(q);
        return q;
    }

    /** Whether a spacequake is already coming within {@code range} of {@code pos}. */
    public static boolean comingNear(Level level, BlockPos pos, double range) {
        for (PendingSpacequake q : activeQuakes) {
            if (q.level == level && !q.cancelled && q.ticks > 0 && q.pos.distSqr(pos) <= range * range) return true;
        }
        return false;
    }

    /** Whether the spacequake a ritual at {@code pos} started is still coming. */
    public static boolean comingAt(Level level, BlockPos pos) {
        for (PendingSpacequake q : activeQuakes) {
            if (q.level == level && !q.cancelled && q.ticks > 0 && q.pos.equals(pos)) return true;
        }
        return false;
    }

    /** The ritual at {@code pos} was broken: its spacequake is called off (it goes on the next tick). Returns how many. */
    public static int cancelAt(Level level, BlockPos pos) {
        int n = 0;
        for (PendingSpacequake q : activeQuakes) {
            if (q.level == level && q.pos.equals(pos) && q.ticks > 0 && !q.cancelled) {
                q.cancelled = true;                           // not removed here: this can be called from inside the loop below
                n++;
            }
        }
        return n;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        Iterator<PendingSpacequake> iterator = activeQuakes.iterator();
        List<PendingSpacequake> due = new ArrayList<>();

        while (iterator.hasNext()) {
            PendingSpacequake quake = iterator.next();
            if (quake.cancelled) {
                SpacequakeWarnings.done(quake);
                iterator.remove();
                continue;
            }
            quake.ticks--;
            SpacequakeWarnings.tick(quake);                     // countdown bar, direction, blast-zone warning

            // the alarm: 30 seconds before (or at once, for a shorter countdown)
            if (quake.ticks > 0 && quake.ticks == Math.min(600, quake.total - 1)) {
                quake.level.getServer().getPlayerList().broadcastSystemMessage(
                        Component.literal("§4[EMERGENCY ALARM] Massive spatial distortion detected! Spacequake imminent in " + SpacequakeWarning.clock(quake.ticks)
                                + " near X: " + quake.pos.getX() + ", Z: " + quake.pos.getZ() + "! Seek shelter!"),
                        false
                );
                for (ServerPlayer p : quake.level.players()) {
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.RAID_HORN.value(), net.minecraft.sounds.SoundSource.HOSTILE, 10.0F, 0.8F);
                }
            }

            // the last ten seconds
            if (quake.ticks <= 200 && quake.ticks % 20 == 0 && quake.ticks > 0) {
                for (ServerPlayer p : quake.level.players()) {
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASEDRUM.value(), net.minecraft.sounds.SoundSource.HOSTILE, 2.0F, 1.5F);
                }
            }

            if (quake.ticks <= 0) {
                SpacequakeWarnings.done(quake);
                iterator.remove();
                due.add(quake);
            }
        }
        for (PendingSpacequake quake : due) detonate(quake);    // after the loop: breaking the ritual calls back in here
    }

    /** The blast. */
    public static void detonate(PendingSpacequake quake) {
        ServerLevel level = quake.level;
        BlockPos center = quake.pos;
        Reiryoku.QuakeRules r = rules();

        // the ritual that called it is used up
        if (level.getBlockState(center).is(DateALiveMod.BLANK_RITUAL.get())) level.removeBlock(center, false);
        AstRaidService.raiseNear(level, center, 96, AstAlert.Cause.SPACEQUAKE);   // everyone nearby gets the AST's attention

        int radius = Math.max(0, r.craterRadius());
        boolean craters = radius > 0 && level.getGameRules().getBoolean(DateALiveMod.SPACEQUAKE_CRATER_RULE);
        // Spacequake Shelters in reach: what's inside each (a bunker, or around a lone shelter) is spared, while its core has HP.
        // With wholeQuake on, any of them stops the whole crater and blast (the old way).
        BunkerService.Quake shelters = BunkerService.quakeAt(level, center, (int) Math.max(radius, SpacequakeWarning.BLAST_RADIUS));
        boolean sheltered = DateALiveConfig.wholeQuake() && shelters.any();
        boolean fissure = Reiryoku.leavesFissure(level.random.nextInt(100), r);

        if (craters && !sheltered) {
            // the crater, carved over several ticks from the middle outwards (BlockCarver), with a jagged scorched crust
            double maxDistSq = radius * radius;
            BlockCarver.schedule(level, center, radius, 1.2D, (pos, state, distSq, random) -> {
                if (state.getDestroySpeed(level, pos) < 0 || state.getBlock() == Blocks.BEDROCK) return null;
                if (shelters.safe(pos)) return null;                 // inside a shelter: untouched
                double noise = (random.nextDouble() - 0.5) * (radius * 1.5);
                double crustThreshold = maxDistSq - (radius * 3.5) + noise;
                if (distSq < crustThreshold) return Blocks.AIR.defaultBlockState();
                boolean isVegetation = state.is(net.minecraft.tags.BlockTags.LEAVES)
                        || state.is(net.minecraft.tags.BlockTags.LOGS)
                        || state.getBlock() instanceof net.minecraft.world.level.block.BushBlock;
                if (isVegetation) return Blocks.AIR.defaultBlockState();
                int randBlock = random.nextInt(10);
                if (randBlock < 2) return Blocks.MAGMA_BLOCK.defaultBlockState();
                if (randBlock < 4) return Blocks.OBSIDIAN.defaultBlockState();
                if (randBlock < 7) return Blocks.COARSE_DIRT.defaultBlockState();
                return Blocks.STONE.defaultBlockState();
            }, fissure ? () -> leaveFissure(level, center, radius + 8) : null);
        } else {
            if (sheltered) {
                level.getServer().getPlayerList().broadcastSystemMessage(
                        Component.literal("§b[AST] Realizer territory deployed! Spacequake destructive force successfully nullified!"), false);
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANTED_HIT, center.getX(), center.getY() + 10, center.getZ(), 500, 20.0, 20.0, 20.0, 0.5);
                level.playSound(null, center, net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE, net.minecraft.sounds.SoundSource.AMBIENT, 5.0F, 0.5F);
            }
            if (fissure) leaveFissure(level, center, 8);
        }
        if (!sheltered) {
            // the blast itself (entities and sound, never blocks); players next to their Spacequake Shelter aren't hurt by it
            SpacequakeWarnings.detonate(level, center,
                    () -> level.explode(null, center.getX(), center.getY(), center.getZ(), 25.0F, Level.ExplosionInteraction.NONE));
        }
        BunkerService.quakeHits(level, shelters);                     // every shelter it reached pays for it

        // the spirit (whether or not the ground held)
        SpiritEntity spiritMob = DateALiveMod.SPIRIT_MOB.get().create(level);
        if (spiritMob != null) {
            spiritMob.setPos(center.getX(), center.getY(), center.getZ());
            spiritMob.getPersistentData().putBoolean("is_spirit_ritual", true);
            String chosenIdentity = Reiryoku.spirit(level.random.nextInt(), r);
            spiritMob.getPersistentData().putString("spirit_identity", chosenIdentity);
            SpiritPersona.refreshName(spiritMob);       // a random name and personality: "Akane (Sandalphon)"

            String[] npcItems = {
                    "minecraft:bread", "minecraft:apple", "minecraft:cake", "minecraft:cookie", "minecraft:melon_slice",
                    "minecraft:diamond", "minecraft:gold_ingot", "minecraft:netherite_ingot",
                    "minecraft:dandelion", "minecraft:poppy", "minecraft:blue_orchid", "minecraft:allium"
            };
            spiritMob.getPersistentData().putString("npc_favorite_item", npcItems[level.random.nextInt(npcItems.length)]);
            spiritMob.getPersistentData().putInt("current_reiryoku", SpiritStats.get(chosenIdentity).maxReiryoku());

            spiritMob.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 60, 4, false, false));
            spiritMob.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 60, 0, false, false));
            spiritMob.equipAstralDress(chosenIdentity);
            level.addFreshEntity(spiritMob);
        }

        // the AST squad sent for it
        List<AstSoldierEntity> team = new ArrayList<>();
        for (int i = 0; i < Math.max(0, r.squadSize()); i++) {
            AstSoldierEntity ast = DateALiveMod.AST_SOLDIER.get().create(level);
            if (ast != null) {
                double offsetX = (level.random.nextDouble() - 0.5) * 15;
                double offsetZ = (level.random.nextDouble() - 0.5) * 15;
                ast.setPos(center.getX() + offsetX, center.getY() + 30, center.getZ() + offsetZ);
                ast.finalizeSpawn(level, level.getCurrentDifficultyAt(center), net.minecraft.world.entity.MobSpawnType.EVENT, null);
                ast.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 400, 0, false, false));
                ast.setCustomName(Component.literal("§bAST Wizard"));
                ast.setCustomNameVisible(true);
                ast.setTarget(spiritMob);
                level.addFreshEntity(ast);
                team.add(ast);
            }
        }
        if (spiritMob != null && !team.isEmpty()) {
            net.minecraft.world.entity.player.Player near = level.getNearestPlayer(center.getX(), center.getY(), center.getZ(), 128, false);
            int alert = near instanceof ServerPlayer sp ? AstRaidService.alertOf(sp) : 0;
            AstSquadService.form(level, team, spiritMob, null, null, alert);
        }
    }

    /**
     * The spacequake tore the ground open: a new fissure on the first solid ground at or below {@code start} (at most {@code depth}
     * down; never in bedrock or a block with contents). Returns where, or null.
     */
    public static BlockPos leaveFissure(ServerLevel level, BlockPos start, int depth) {
        for (int dy = 0; dy <= depth; dy++) {
            BlockPos at = start.below(dy);
            if (!level.isLoaded(at)) return null;
            BlockState st = level.getBlockState(at);
            if (st.isAir() || !st.getFluidState().isEmpty() || st.canBeReplaced()) continue;
            if (st.getDestroySpeed(level, at) < 0 || level.getBlockEntity(at) != null) return null;
            level.setBlock(at, DateALiveMod.SPACEQUAKE_FISSURE.get().defaultBlockState(), 3);
            FissureIndex.add(level, at);
            for (ServerPlayer p : level.players()) {
                if (p.distanceToSqr(at.getX() + 0.5, at.getY(), at.getZ() + 0.5) <= 96 * 96) {
                    p.displayClientMessage(Component.literal("§5The spacequake tore open a fissure. Raw Reiryoku seeps out of it."), false);
                }
            }
            return at;
        }
        return null;
    }

    // FIX: this static list survived leaving a singleplayer world, so the next world would have run the old world's pending
    // spacequakes. Forget them when the server stops.
    @SubscribeEvent
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        for (PendingSpacequake quake : activeQuakes) SpacequakeWarnings.done(quake);
        activeQuakes.clear();
    }
}
