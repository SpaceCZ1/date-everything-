package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Spacequake Shelter's core: its HP, and the space it protects. Built into a bunker it protects everyone inside the
 * bunker's space (turned the way the bunker was built); placed on its own, everyone within a few blocks. Spacequakes,
 * explosions, raids and mining its bunker's walls wear its HP down; at 0 it protects nothing until it's repaired. Repairs:
 * materials in its slot (or used on it by hand), FE, and a slow self-repair.
 */
public class ShelterCoreBlockEntity extends PowerBlockEntity {
    public static final int REPAIR = 0;

    private int hp = -1;
    private int designHp;                    // its design's integrity when built (0: a lone core)
    private String design = "";
    private int[] zone;                      // the bunker's protected space in the world, or null
    private long lastHit;
    private long repairedAt = -100;

    public ShelterCoreBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.SHELTER_CORE_BE.get(), pos, state, rules().capacity(), rules().maxInput(), 0, 1);
    }

    static Bunker.CoreRules rules() {
        return DateALiveConfig.coreRules();
    }

    // ================================================================================================================ HP
    public int maxHp() {
        return Bunker.maxHp(designHp, rules());
    }

    public int hp() {
        int max = maxHp();
        if (hp < 0) hp = max;
        return Math.min(hp, max);
    }

    public boolean intact() {
        return Bunker.protects(hp());
    }

    public String design() {
        return design;
    }

    /** The bunker's space, or null for a lone core. */
    public int[] zone() {
        return zone == null ? null : zone.clone();
    }

    /** Made part of a bunker: its design and space, at full HP. */
    public void built(Bunker.Design d, int[] zone, UUID owner) {
        this.design = d.id();
        this.designHp = Math.max(1, d.integrity());
        this.zone = zone.clone();
        this.hp = maxHp();
        if (owner != null) setOwner(owner);
        setChanged();
    }

    /** Whether it keeps someone at (x, y, z) safe (it has HP, and they're in its bunker, or near a lone core). */
    public boolean protects(double x, double y, double z) {
        if (!intact()) return false;
        if (zone != null) return Bunker.inBox(zone, x, y, z);
        int r = Math.max(0, rules().standaloneRadius());
        BlockPos p = this.worldPosition;
        return Math.abs(x - (p.getX() + 0.5)) <= r + 0.5 && Math.abs(y - (p.getY() + 0.5)) <= r + 0.5 && Math.abs(z - (p.getZ() + 0.5)) <= r + 0.5;
    }

    /** Its space as a box (a lone core's: the cube it protects). */
    public int[] box() {
        if (zone != null) return zone.clone();
        int r = Math.max(0, rules().standaloneRadius());
        BlockPos p = this.worldPosition;
        return new int[]{p.getX() - r, p.getY() - r, p.getZ() - r, p.getX() + r, p.getY() + r, p.getZ() + r};
    }

    /** Damage (a spacequake, an explosion, a raid, a wall mined). Returns what it took. */
    public int hit(int damage, String why) {
        if (damage <= 0 || this.level == null || !BunkerService.damageOn(this.level)) return 0;
        int before = hp();
        if (before <= 0) return 0;
        hp = Math.max(0, before - damage);
        lastHit = this.level.getGameTime();
        setChanged();
        if (this.level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0, this.worldPosition.getZ() + 0.5,
                    8, 0.4, 0.4, 0.4, 0.15);
            if (hp == 0) {
                sl.playSound(null, this.worldPosition, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.5F, 0.6F);
                ServerPlayer o = ownerPlayer();
                if (o != null) o.sendSystemMessage(Component.literal("§c" + where() + " is broken (" + why + ")! It protects nothing until you repair it."));
            } else if (damage >= maxHp() / 10) {
                ServerPlayer o = ownerPlayer();
                if (o != null) o.displayClientMessage(Component.literal("§6" + where() + " took " + damage + " damage (" + why + "): " + hp + " / " + maxHp() + " HP"), true);
            }
        }
        return before - hp;
    }

    /** Repairs; returns what it gained. */
    public int repair(int amount) {
        if (amount <= 0) return 0;
        int before = hp(), max = maxHp();
        hp = Math.min(max, before + amount);
        if (hp > before) {
            if (this.level != null) repairedAt = this.level.getGameTime();
            setChanged();
            if (before == 0 && this.level instanceof ServerLevel sl) {
                sl.playSound(null, this.worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.2F);
                ServerPlayer o = ownerPlayer();
                if (o != null) o.displayClientMessage(Component.literal("§a" + where() + " is working again."), true);
            }
        }
        return hp - before;
    }

    String where() {
        Bunker.Design d = design.isEmpty() ? null : BunkerDesigns.get(design, false);
        return d == null ? "Your Spacequake Shelter" : "Your " + d.name();
    }

    /** HP a repair material gives, or 0. */
    public static int repairValue(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        Integer v = DateALiveConfig.repairMaterials().get(id);
        return v == null ? 0 : Math.max(0, v);
    }

    /** A player using a repair material on it: one, or (sneaking) as many as it needs. Returns HP gained. */
    public int repairWith(Player p, ItemStack stack, boolean many) {
        int per = repairValue(stack);
        int n = Bunker.itemsToUse(hp(), maxHp(), per, many ? stack.getCount() : 1);
        if (n <= 0) return 0;
        int gained = repair(n * per);
        if (!p.getAbilities().instabuild) stack.shrink(n);
        if (p instanceof ServerPlayer sp && gained > 0) ModAdvancements.award(sp, "bunker_repaired");
        return gained;
    }

    @Override
    protected void tick() {
        if (this.level == null || this.level.getGameTime() % 20 != 0) return;
        long now = this.level.getGameTime();
        int max = maxHp();
        if (hp() < max) {
            // a repair material from its slot (one a second)
            ItemStack s = inventory.getStackInSlot(REPAIR);
            int per = repairValue(s);
            if (Bunker.itemsToUse(hp(), max, per, s.getCount()) > 0) {
                repair(per);
                s.shrink(1);
                inventory.setStackInSlot(REPAIR, s);
            }
            // FE
            int[] fe = Bunker.feRepair(hp(), max, energy.getEnergyStored(), rules());
            if (fe[0] > 0) {
                energy.use(fe[1]);
                repair(fe[0]);
            }
            // the slow self-repair, once a minute
            if (now % 1200 == 0 && BunkerService.selfRepairOn(this.level)) {
                int next = Bunker.regen(hp(), max, (now - lastHit) / 1200, rules());
                if (next > hp()) repair(next - hp());
            }
        }
    }

    @Override
    public void placed(LivingEntity by) {
        if (by instanceof Player p) setOwner(p.getUUID());
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null && !this.level.isClientSide()) PowerIndex.add(BunkerService.SHELTERS, this.level, this.worldPosition);
    }

    @Override
    public void setRemoved() {
        if (this.level != null && !this.level.isClientSide()) PowerIndex.remove(BunkerService.SHELTERS, this.level, this.worldPosition);
        super.setRemoved();
    }

    @Override
    public void broken(Level level, BlockPos pos) {
        super.broken(level, pos);
        if (level instanceof ServerLevel sl) BunkerService.coreGone(sl, pos, owner, zone != null);
    }

    // ================================================================================================================ the window
    @Override
    public Kind kind() {
        return Kind.SHELTER;
    }

    @Override
    public List<SlotSpec> slots() {
        return List.of(new SlotSpec(REPAIR, 152, 20, false));
    }

    @Override
    public boolean mayInsert(int slot, ItemStack stack) {
        return slot == REPAIR && repairValue(stack) > 0;
    }

    @Override
    protected int status() {
        boolean repairing = this.level != null && this.level.getGameTime() - repairedAt <= 40;
        return Bunker.status(hp(), maxHp(), repairing).ordinal();
    }

    /**
     * 6-7 HP, 8-9 its max, 10-12 its bunker's size (0: a lone core), 13 a lone core's radius, 14 seconds until it mends itself
     * (0: it is, or it's whole), 15 HP a minute it mends, 16 its design's place in the list + 1.
     */
    @Override
    protected int extra(int index) {
        long now = this.level == null ? 0 : this.level.getGameTime();
        Bunker.CoreRules r = rules();
        return switch (index) {
            case 6 -> lo(hp());
            case 7 -> hi(hp());
            case 8 -> lo(maxHp());
            case 9 -> hi(maxHp());
            case 10 -> zone == null ? 0 : zone[3] - zone[0] + 1;
            case 11 -> zone == null ? 0 : zone[4] - zone[1] + 1;
            case 12 -> zone == null ? 0 : zone[5] - zone[2] + 1;
            case 13 -> r.standaloneRadius();
            case 14 -> hp() >= maxHp() || hp() <= 0 ? 0 : (int) Math.max(0, (lastHit + r.regenDelayMinutes() * 1200L - now + 19) / 20);
            case 15 -> this.level != null && BunkerService.selfRepairOn(this.level) ? r.regenPerMinute() : 0;
            case 16 -> BunkerDesigns.indexOf(design, false) + 1;
            default -> 0;
        };
    }

    // ================================================================================================================ saving
    @Override
    protected void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("hp", hp());
        tag.putInt("designHp", designHp);
        tag.putString("design", design);
        if (zone != null) tag.putIntArray("zone", zone);
        tag.putLong("lastHit", lastHit);
    }

    @Override
    protected void load(CompoundTag tag, HolderLookup.Provider registries) {
        designHp = tag.getInt("designHp");
        hp = tag.contains("hp") ? tag.getInt("hp") : -1;
        design = tag.getString("design");
        int[] z = tag.getIntArray("zone");
        zone = z.length == 6 ? z : null;
        lastHit = tag.getLong("lastHit");
    }

    /** For tests and the command: set its HP. */
    void setHp(int v) {
        hp = Math.max(0, Math.min(maxHp(), v));
        setChanged();
    }

    static Map<String, Integer> materials() {
        return DateALiveConfig.repairMaterials();
    }
}
