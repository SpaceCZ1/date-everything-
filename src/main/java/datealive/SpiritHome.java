package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A spirit's home: which bed she lives at, how far she wanders, her 3 jobs and which are switched off. The data lives
 * on her (so it travels with her); the owner's choices about jobs are also kept in his Spirit Journal.
 */
public final class SpiritHome {
    private SpiritHome() {}

    public static final int MODE_HOME = 2;                       // spirit_mode: 0 follows you, 1 stays, 2 lives at her bed
    public static final String X = "home_x", Y = "home_y", Z = "home_z", DIM = "home_dim", RADIUS = "home_radius";
    public static final String JOBS = "spirit_jobs", JOBS_OFF = "spirit_jobs_off", JOB_INFO = "home_job_info", STATUS = "home_status";

    // =================================================================================================================
    // HER DATA
    // =================================================================================================================

    public static boolean hasHome(LivingEntity spirit) {
        return !spirit.getPersistentData().getString(DIM).isEmpty();
    }

    public static BlockPos bed(LivingEntity spirit) {
        CompoundTag d = spirit.getPersistentData();
        return new BlockPos(d.getInt(X), d.getInt(Y), d.getInt(Z));
    }

    public static int radius(LivingEntity spirit) {
        return SpiritJobs.clampRadius(spirit.getPersistentData().getInt(RADIUS));
    }

    public static boolean atHome(LivingEntity spirit) {
        return hasHome(spirit) && spirit.getPersistentData().getInt("spirit_mode") == MODE_HOME
                && spirit.level().dimension().location().toString().equals(spirit.getPersistentData().getString(DIM));
    }

    /** Her 3 jobs (picked at random the first time anyone asks). */
    public static List<SpiritJobs.Job> jobs(LivingEntity spirit) {
        CompoundTag d = spirit.getPersistentData();
        List<SpiritJobs.Job> jobs = SpiritJobs.parse(d.getString(JOBS));
        if (jobs.size() != SpiritJobs.JOBS_PER_SPIRIT) {
            jobs = SpiritJobs.pick(bound -> spirit.getRandom().nextInt(bound));
            d.putString(JOBS, SpiritJobs.join(jobs));
        }
        return jobs;
    }

    public static Set<SpiritJobs.Job> jobsOff(LivingEntity spirit) {
        return SpiritJobs.parseSet(spirit.getPersistentData().getString(JOBS_OFF));
    }

    /** "bed at 120, 64, -30 · wanders 12 blocks", or "" without a bed. */
    public static String homeText(LivingEntity spirit) {
        if (!hasHome(spirit)) return "";
        BlockPos b = bed(spirit);
        int mode = spirit.getPersistentData().getInt("spirit_mode");
        String now = mode == 0 ? "out with you" : mode == 1 ? "staying where you left her" : spirit.getPersistentData().getString(STATUS);
        return "bed at " + b.getX() + ", " + b.getY() + ", " + b.getZ() + " · wanders " + radius(spirit) + " blocks"
                + (now.isEmpty() ? "" : " · now: " + now);
    }

    /** One line per job for the journal: "FARMING|Farming|✔ 12 crops|0" (the last part: 1 = switched off). */
    public static List<String> jobLines(LivingEntity spirit) {
        List<SpiritJobs.Job> jobs = jobs(spirit);
        Set<SpiritJobs.Job> off = jobsOff(spirit);
        ListTag info = spirit.getPersistentData().getList(JOB_INFO, Tag.TAG_STRING);
        List<String> out = new ArrayList<>();
        for (SpiritJobs.Job j : jobs) {
            String status = hasHome(spirit) ? "not checked yet" : "needs a Spirit Bed";
            for (int i = 0; i < info.size(); i++) {
                String line = info.getString(i);
                if (line.startsWith(j.name() + "|")) status = line.substring(j.name().length() + 1);
            }
            if (off.contains(j)) status = "switched off";
            out.add(j.name() + "|" + j.label + "|" + status + "|" + (off.contains(j) ? 1 : 0));
        }
        return out;
    }

    /** The bed's scan: what each of her jobs can do there. */
    static void storeJobInfo(LivingEntity spirit, SpiritJobs.Census census) {
        ListTag list = new ListTag();
        for (var e : SpiritJobs.describe(jobs(spirit), jobsOff(spirit), census).entrySet()) {
            list.add(StringTag.valueOf(e.getKey().name() + "|" + e.getValue()));
        }
        spirit.getPersistentData().put(JOB_INFO, list);
    }

    // =================================================================================================================
    // MOVING IN, MOVING OUT, GOING HOME
    // =================================================================================================================

    static void moveIn(SpiritBedBlockEntity bed, LivingEntity spirit) {
        CompoundTag d = spirit.getPersistentData();
        BlockPos p = bed.getBlockPos();
        d.putInt(X, p.getX());
        d.putInt(Y, p.getY());
        d.putInt(Z, p.getZ());
        d.putString(DIM, bed.getLevel().dimension().location().toString());
        d.putInt(RADIUS, bed.radius());
        jobs(spirit);
        goHome(spirit);
    }

    static void moveOut(LivingEntity spirit) {
        CompoundTag d = spirit.getPersistentData();
        for (String k : new String[]{X, Y, Z, DIM, RADIUS, JOB_INFO, STATUS}) d.remove(k);
        if (d.getInt("spirit_mode") == MODE_HOME) setMode(spirit, 0);
        if (spirit.isSleeping()) spirit.stopSleeping();
    }

    /** Back to her bed: walks if near, otherwise appears there. */
    static void goHome(LivingEntity spirit) {
        setMode(spirit, MODE_HOME);
        if (spirit instanceof Mob mob) mob.setTarget(null);
        BlockPos bed = bed(spirit);
        ServerLevel to = levelOf(spirit.getServer(), spirit.getPersistentData().getString(DIM));
        if (to == null) return;
        if (to != spirit.level() || spirit.distanceToSqr(bed.getX() + 0.5, bed.getY(), bed.getZ() + 0.5) > 48 * 48) {
            if (spirit.level() instanceof ServerLevel from) {
                from.sendParticles(ParticleTypes.PORTAL, spirit.getX(), spirit.getY() + 1, spirit.getZ(), 30, 0.5, 1, 0.5, 0.1);
            }
            spirit.teleportTo(to, bed.getX() + 1.5, bed.getY(), bed.getZ() + 0.5, Set.of(), spirit.getYRot(), 0);
            to.playSound(null, bed, SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
    }

    private static void setMode(LivingEntity spirit, int mode) {
        if (spirit instanceof SpiritEntity se) se.setSpiritMode(mode);
        else spirit.getPersistentData().putInt("spirit_mode", mode);
    }

    static ServerLevel levelOf(MinecraftServer server, String dimension) {
        ResourceLocation id = ResourceLocation.tryParse(dimension);
        return server == null || id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    // =================================================================================================================
    // THE BED WINDOW AND THE JOURNAL BUTTONS
    // =================================================================================================================

    public static final int ASSIGN = 0, UNASSIGN = 1, RADIUS_SET = 2, SEND_HOME = 3;

    /** Opens (or refreshes) the bed window for its owner. */
    static void openWindow(ServerPlayer player, SpiritBedBlockEntity bed) {
        List<String> candidates = new ArrayList<>();
        MinecraftServer server = player.getServer();
        if (server != null) {
            for (JournalEntry e : SpiritJournal.get(server).entries(player.getUUID())) {
                if (e.sealedByYou && e.status.equals("sealed") && !e.spirit.equals(bed.spirit())) candidates.add(e.spirit + "|" + e.name);
            }
        }
        List<String> jobs = new ArrayList<>();
        LivingEntity she = bed.spirit() == null ? null : JournalService.findLoaded(server, bed.spirit());
        if (she != null) jobs.addAll(jobLines(she));
        PacketDistributor.sendToPlayer(player, new OpenBedPayload(bed.getBlockPos(), bed.spirit() == null ? "" : bed.spirit().toString(),
                bed.spiritName(), bed.radius(), candidates, jobs, she != null && !atHome(she)));
    }

    /** A click in the bed window. */
    static void bedAction(ServerPlayer player, BlockPos pos, int action, String value) {
        if (!(player.level().getBlockEntity(pos) instanceof SpiritBedBlockEntity bed)) return;
        if (!player.getUUID().equals(bed.owner())) {
            player.displayClientMessage(Component.literal("§cThis is someone else's Spirit Bed."), true);
            return;
        }
        if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64) return;
        MinecraftServer server = player.getServer();
        switch (action) {
            case ASSIGN -> {
                UUID id;
                try {
                    id = UUID.fromString(value);
                } catch (IllegalArgumentException e) {
                    return;
                }
                JournalEntry entry = SpiritJournal.get(server).find(player.getUUID(), id);
                if (entry == null || !entry.sealedByYou || !entry.status.equals("sealed")) return;
                LivingEntity spirit = JournalService.findLoaded(server, id);
                if (spirit == null) {
                    player.displayClientMessage(Component.literal("§c" + entry.name + " is too far away. Summon her first (Spirit Journal)."), true);
                    return;
                }
                if (bed.spirit() != null && !bed.spirit().equals(id)) {
                    LivingEntity old = JournalService.findLoaded(server, bed.spirit());
                    if (old != null) moveOut(old);
                }
                if (hasHome(spirit) && !bed(spirit).equals(bed.getBlockPos())) {      // she had another bed: it is empty now
                    ServerLevel was = levelOf(server, spirit.getPersistentData().getString(DIM));
                    BlockPos wasPos = bed(spirit);
                    if (was != null && was.isLoaded(wasPos) && was.getBlockEntity(wasPos) instanceof SpiritBedBlockEntity old
                            && spirit.getUUID().equals(old.spirit())) old.assign(null);
                }
                bed.assign(spirit);
                moveIn(bed, spirit);
                player.displayClientMessage(Component.literal("§d" + entry.name + " moved into her Spirit Bed."), true);
                ModAdvancements.award(player, "spirit_bed");
                JournalService.record(player, spirit, null);
            }
            case UNASSIGN -> {
                if (bed.spirit() != null) {
                    LivingEntity old = JournalService.findLoaded(server, bed.spirit());
                    if (old != null) {
                        moveOut(old);
                        JournalService.record(player, old, null);
                    }
                }
                bed.assign(null);
            }
            case RADIUS_SET -> {
                int r;
                try {
                    r = Integer.parseInt(value);
                } catch (NumberFormatException e) {
                    return;
                }
                bed.setRadius(r);
                LivingEntity she = bed.spirit() == null ? null : JournalService.findLoaded(server, bed.spirit());
                if (she != null) {
                    she.getPersistentData().putInt(RADIUS, bed.radius());
                    if (atHome(she)) setMode(she, MODE_HOME);              // her wander area follows the new size
                }
                bed.rescanSoon();
            }
            case SEND_HOME -> {
                LivingEntity she = bed.spirit() == null ? null : JournalService.findLoaded(server, bed.spirit());
                if (she != null && hasHome(she)) goHome(she);
            }
            default -> { }
        }
        openWindow(player, bed);
    }

    /** Journal: switch one of her jobs on or off. */
    static void toggleJob(ServerPlayer player, UUID spirit, String job) {
        SpiritJobs.Job j = SpiritJobs.Job.of(job);
        MinecraftServer server = player.getServer();
        if (j == null || server == null) return;
        JournalEntry entry = SpiritJournal.get(server).find(player.getUUID(), spirit);
        if (entry == null || !entry.sealedByYou) return;
        if (!entry.jobsOff.remove(j.name())) entry.jobsOff.add(j.name());
        SpiritJournal.get(server).setDirty();
        LivingEntity she = JournalService.findLoaded(server, spirit);
        if (she != null) {
            she.getPersistentData().putString(JOBS_OFF, String.join(",", entry.jobsOff));
            JournalService.record(player, she, null);
        }
        JournalService.open(player);
    }

    /** Journal: send her back to her bed. */
    static void sendHome(ServerPlayer player, UUID spirit) {
        MinecraftServer server = player.getServer();
        LivingEntity she = server == null ? null : JournalService.findLoaded(server, spirit);
        if (she == null || !hasHome(she) || !player.getUUID().toString().equals(she.getPersistentData().getString("sealed_by"))) {
            player.displayClientMessage(Component.literal("§cShe can't go home from here (she has no bed, or she is too far away)."), true);
            return;
        }
        goHome(she);
        player.displayClientMessage(Component.literal("§d" + SpiritPersona.name(she) + " heads home."), true);
        JournalService.record(player, she, null);
        JournalService.open(player);
    }
}
