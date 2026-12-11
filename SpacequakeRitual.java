package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The spacequake ritual: a Blank Ritual with full Reiryoku Containers on the spots two blocks out (Reiryoku.RING), and a Spirit
 * Formula used on it. The containers pour their Reiryoku into it and come back to the player (emptied by what the ritual took), the
 * formula is used up, and a spacequake starts there after the config's countdown. Gamerule spacequakeRituals turns it off; the config
 * [ritual] says how many containers, how much from each, how far other players must be and the cooldown.
 */
public final class SpacequakeRitual {
    private SpacequakeRitual() {}

    /** When this player may start the next one (game time), in their persistent data (the old Spirit Formula's key). */
    public static final String COOLDOWN_KEY = "spirit_formula_cooldown";

    static Reiryoku.Rules rules() {
        return DateALiveConfig.reiryokuRules();
    }

    public static boolean enabled(Level level) {
        return level.getGameRules().getBoolean(DateALiveMod.SPACEQUAKE_RITUAL_RULE);
    }

    /** The containers on the ring around the ritual, by spot (null: none there). */
    public static ReiryokuContainerBlockEntity[] ring(Level level, BlockPos pos) {
        ReiryokuContainerBlockEntity[] out = new ReiryokuContainerBlockEntity[Reiryoku.RING.length];
        for (int i = 0; i < out.length; i++) {
            BlockPos at = pos.offset(Reiryoku.RING[i][0], 0, Reiryoku.RING[i][1]);
            if (level.getBlockEntity(at) instanceof ReiryokuContainerBlockEntity c) out[i] = c;
        }
        return out;
    }

    /** Which spots hold a container with at least what the ritual takes from each. */
    public static boolean[] full(ReiryokuContainerBlockEntity[] ring, int need) {
        boolean[] out = new boolean[ring.length];
        for (int i = 0; i < ring.length; i++) out[i] = ring[i] != null && ring[i].amount() >= need;
        return out;
    }

    static int count(boolean[] full) {
        int n = 0;
        for (boolean f : full) if (f) n++;
        return n;
    }

    /** Ticks before this player may start another (0: now; never for creative players). */
    public static long cooldownLeft(Player p, long now) {
        if (p.isCreative()) return 0;
        return Math.max(0, p.getPersistentData().getLong(COOLDOWN_KEY) - now);
    }

    /** Another player (not a spectator) within the config's clearRadius of the ritual. */
    public static boolean crowded(Level level, Player player, BlockPos pos, int radius) {
        if (radius <= 0) return false;
        double r2 = (double) radius * radius;
        for (Player p : level.players()) {
            if (p != player && !p.isSpectator() && p.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) <= r2) return true;
        }
        return false;
    }

    /** Whether the ritual at {@code pos} could start now for {@code player} (holding a formula or not). */
    public static Reiryoku.RitualStatus check(Level level, BlockPos pos, Player player, boolean formula) {
        Reiryoku.Rules r = rules();
        int full = count(full(ring(level, pos), r.ritualNeed()));
        return Reiryoku.ritual(enabled(level), formula, full, r, cooldownLeft(player, level.getGameTime()), crowded(level, player, pos, r.ritual().clearRadius()),
                SpacequakeEvents.comingNear(level, pos, SpacequakeEvents.BUSY_RANGE));
    }

    /**
     * A lit circle whose spacequake is gone (spacequakes aren't saved: the server restarted during the countdown) is just a circle
     * again.
     */
    static void unlightIfStale(Level level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        if (st.getBlock() instanceof BlankRitualBlock && st.getValue(BlankRitualBlock.ACTIVE) && !SpacequakeEvents.comingAt(level, pos)) {
            level.setBlock(pos, st.setValue(BlankRitualBlock.ACTIVE, false), 3);
        }
    }

    /** Right-click without a formula: how it stands, and the spots marked (green: a full container; smoke: still needed). */
    public static void describe(ServerLevel level, BlockPos pos, ServerPlayer player) {
        unlightIfStale(level, pos);
        Reiryoku.Rules r = rules();
        boolean[] full = full(ring(level, pos), r.ritualNeed());
        Reiryoku.RitualStatus st = check(level, pos, player, false);
        if (level.getBlockState(pos).getBlock() instanceof BlankRitualBlock && level.getBlockState(pos).getValue(BlankRitualBlock.ACTIVE)) {
            player.displayClientMessage(Component.literal("§d[Ritual] The ritual is underway. Get to a shelter!"), true);
            return;
        }
        mark(level, pos, full);
        player.displayClientMessage(Component.literal((st == Reiryoku.RitualStatus.NO_FORMULA ? "§d" : "§c") + "[Ritual] "
                + Reiryoku.text(st, count(full), r, cooldownLeft(player, level.getGameTime()))), true);
    }

    static void mark(ServerLevel level, BlockPos pos, boolean[] full) {
        for (int i = 0; i < full.length; i++) {
            BlockPos at = pos.offset(Reiryoku.RING[i][0], 0, Reiryoku.RING[i][1]);
            level.sendParticles(full[i] ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.SMOKE, at.getX() + 0.5, at.getY() + (full[i] ? 1.1 : 0.3), at.getZ() + 0.5,
                    full[i] ? 4 : 6, 0.2, 0.2, 0.2, 0.01);
        }
    }

    /**
     * The formula used on the ritual. If it's ready: the containers give their Reiryoku and come back to the player, the formula is
     * used up (not in creative), the cooldown starts and the spacequake is scheduled. Returns whether it started.
     */
    public static boolean start(ServerLevel level, BlockPos pos, ServerPlayer player, ItemStack formula) {
        unlightIfStale(level, pos);
        Reiryoku.Rules r = rules();
        ReiryokuContainerBlockEntity[] ring = ring(level, pos);
        int need = r.ritualNeed();
        boolean[] full = full(ring, need);
        long now = level.getGameTime();
        Reiryoku.RitualStatus st = check(level, pos, player, true);
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof BlankRitualBlock && state.getValue(BlankRitualBlock.ACTIVE)) st = Reiryoku.RitualStatus.BUSY;
        if (!st.ready()) {
            if (st == Reiryoku.RitualStatus.CONTAINERS) mark(level, pos, full);
            player.displayClientMessage(Component.literal("§c[Ritual] " + Reiryoku.text(st, count(full), r, cooldownLeft(player, now))), true);
            level.playSound(null, pos, SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 1.0F, 1.0F);
            return false;
        }

        // the containers pour into it, and come back to the player (they'd be lost in the crater)
        int[] drained = Reiryoku.drained(full, r.ritualContainers());
        boolean[] takes = new boolean[ring.length];
        for (int i : drained) takes[i] = true;
        for (int i = 0; i < ring.length; i++) {
            ReiryokuContainerBlockEntity c = ring[i];
            if (c == null) continue;
            BlockPos at = c.getBlockPos();
            ItemStack back = ReiryokuContainerItem.of(DateALiveMod.REIRYOKU_CONTAINER_ITEM.get(), c.amount() - (takes[i] ? need : 0), c.max());
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.getX() + 0.5, at.getY() + 0.6, at.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.05);
            level.removeBlock(at, false);
            if (!player.getInventory().add(back) && !back.isEmpty()) player.drop(back, false);
        }

        level.setBlock(pos, state.setValue(BlankRitualBlock.ACTIVE, true), 3);
        if (!player.isCreative()) {
            formula.shrink(1);
            if (r.ritual().cooldownMinutes() > 0) player.getPersistentData().putLong(COOLDOWN_KEY, now + r.ritual().cooldownMinutes() * 1200L);
        }
        int ticks = Math.max(1, r.quakes().countdownSeconds()) * 20;
        SpacequakeEvents.schedule(level, pos, ticks);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 120, 1.5, 1.0, 1.5, 0.1);
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.5F, 0.5F);
        level.playSound(null, pos, SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 0.6F, 1.6F);
        player.displayClientMessage(Component.literal("§d[Ritual] The Spirit Formula drinks in the Reiryoku... Spatial distortion beginning! Spacequake in "
                + SpacequakeWarning.clock(ticks) + "."), true);
        ModAdvancements.award(player, "spacequake_ritual");
        return true;
    }

    /** The ritual block was broken while active: its spacequake is called off (the Reiryoku is gone). */
    public static void collapse(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel sl) || SpacequakeEvents.cancelAt(level, pos) == 0) return;
        sl.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 40, 1.0, 0.3, 1.0, 0.02);
        sl.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.5F, 0.6F);
        for (ServerPlayer p : sl.players()) {
            if (p.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) <= SpacequakeWarning.BAR_RANGE * SpacequakeWarning.BAR_RANGE) {
                p.displayClientMessage(Component.literal("§7[Ritual] The ritual collapsed. The distortion fades: no spacequake."), false);
            }
        }
    }
}
