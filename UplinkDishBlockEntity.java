package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * The Uplink Dish (docs/35): the Earth end of the Earth–orbit uplink. On Earth, under open sky, with an Uplink Array of its
 * owner's in orbit (UplinkData), it decrypts DEM Data Cores into Fabricator Blueprints (one at a time, from its input slot
 * into its output slot), scans the land around it (a map and what's on it, sent to whoever asked: UplinkScanPayload) and calls
 * down orbital strikes (UplinkService lands them). Everything runs on its FE.
 */
public class UplinkDishBlockEntity extends PowerBlockEntity {
    public static final int IN = 0, OUT = 1;
    /** The window's numbers from 6: decrypting's percent and seconds left, the scan's and the strike's cooldowns (seconds). */
    public static final int PERCENT = 6, LEFT = 7, SCAN_LEFT = 8, STRIKE_LEFT = 9;

    boolean decrypting;
    int progress, total;
    long scanUntil, strikeUntil;
    boolean sky = true;
    Uplink.Status now = Uplink.Status.READY;

    public UplinkDishBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.UPLINK_DISH_BE.get(), pos, state, rules().capacity(), rules().maxInput(), 0, 2);
    }

    static Uplink.Rules rules() {
        return DateALiveConfig.uplinkRules();
    }

    @Override
    public List<SlotSpec> slots() {
        return List.of(new SlotSpec(IN, Uplink.Layout.IN_X, Uplink.Layout.IN_Y, false), new SlotSpec(OUT, Uplink.Layout.OUT_X, Uplink.Layout.OUT_Y, true));
    }

    @Override
    public boolean mayInsert(int slot, ItemStack stack) {
        return slot == IN && stack.is(DateALiveMod.DEM_DATA_CORE.get());
    }

    @Override
    public void use(ServerPlayer player) {
        if (owner == null) setOwner(player.getUUID());
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new UplinkMenu(id, inv, this, this.dataAccess), Component.literal("Uplink Dish")), this.worldPosition);
    }

    // ================================================================================================================ where it is
    public boolean earth() {
        return this.level != null && this.level.dimension() == Level.OVERWORLD;
    }

    public boolean linked() {
        return owner != null && this.level instanceof ServerLevel sl && sl.getServer() != null && UplinkData.get(sl.getServer()).has(owner);
    }

    /** Why it can't work at all now (null: it can). */
    public Uplink.Status blocked() {
        return Uplink.blocked(earth(), sky, linked());
    }

    long time() {
        return this.level == null ? 0 : this.level.getGameTime();
    }

    // ================================================================================================================ each tick: decrypting
    @Override
    protected void tick() {
        if (time() % 20 == 0 || time() < 2) sky = this.level.canSeeSky(this.worldPosition.above());
        Uplink.Status b = blocked();
        if (b != null) {
            now = b;
            active(false);
            return;
        }
        if (!decrypting) {
            ItemStack in = inventory.getStackInSlot(IN);
            if (in.isEmpty() || !inventory.getStackInSlot(OUT).isEmpty()) {
                now = inventory.getStackInSlot(OUT).isEmpty() ? Uplink.Status.READY : Uplink.Status.DONE;
                active(false);
                return;
            }
            in.shrink(1);                                                        // a core goes in: decrypting starts
            inventory.setStackInSlot(IN, in.isEmpty() ? ItemStack.EMPTY : in);
            decrypting = true;
            progress = 0;
            total = Math.max(1, rules().decryptSeconds() * 20);
            setChanged();
        }
        if (progress < total) {
            int fe = Math.max(0, rules().decryptFePerTick());
            if (energy.getEnergyStored() < fe) {
                now = Uplink.Status.NO_POWER;
                active(false);
                return;
            }
            energy.use(fe);
            progress++;
            now = Uplink.Status.DECRYPTING;
            active(true);
            setChanged();
            if (progress < total) return;
        }
        ItemStack made = decrypted();
        if (!fits(OUT, made)) {
            now = Uplink.Status.OUTPUT_FULL;
            active(false);
            return;
        }
        output(OUT, made);
        decrypting = false;
        progress = total = 0;
        now = Uplink.Status.DONE;
        active(false);
        setChanged();
        ServerPlayer p = ownerPlayer();
        if (p != null) {
            ModAdvancements.award(p, "uplink_decrypt");
            p.displayClientMessage(Component.literal("§bUplink Dish: §7a DEM Data Core decrypted: " + made.getHoverName().getString() + "."), false);
        }
    }

    /** What a decrypted core becomes: a Fabricator Blueprint of a family and quality rolled by the settings' weights. */
    ItemStack decrypted() {
        java.util.Random rnd = new java.util.Random(this.level == null ? 0 : this.level.getRandom().nextLong());
        FabricatorRecipes.Family f = FabricatorRecipes.Family.of(Uplink.pick(DateALiveConfig.uplinkFamilies(), rnd.nextDouble()));
        if (f == null) f = FabricatorRecipes.Family.MK2_SUIT;
        ItemStack s = FabricatorBlueprintItem.of(f);
        Salvage.Quality[] q = Salvage.Quality.values();
        QualityItems.set(s, q[Math.max(0, Math.min(q.length - 1, Uplink.quality(DateALiveConfig.uplinkQuality(), rnd.nextDouble())))]);
        return s;
    }

    void active(boolean on) {
        if (this.level == null) return;
        BlockState s = getBlockState();
        if (s.hasProperty(PowerMachineBlock.ACTIVE) && s.getValue(PowerMachineBlock.ACTIVE) != on) this.level.setBlock(this.worldPosition, s.setValue(PowerMachineBlock.ACTIVE, on), 3);
    }

    // ================================================================================================================ scanning
    /** Scans for her: null if it did (the map is on its way), else why not. */
    public String scan(ServerPlayer p) {
        Uplink.Rules r = rules();
        String why = Uplink.scanRefusal(earth(), sky, linked(), energy.getEnergyStored(), Uplink.left(time(), scanUntil), r);
        if (why != null) return why;
        energy.use(Math.max(0, r.scanFe()));
        scanUntil = time() + Math.max(0, r.scanCooldown()) * 20L;
        setChanged();
        UplinkScanPayload map = UplinkService.scan((ServerLevel) this.level, this.worldPosition, Math.max(1, r.scanRadius()), p);
        PacketDistributor.sendToPlayer(p, map);
        ModAdvancements.award(p, "uplink_scan");
        return null;
    }

    // ================================================================================================================ striking
    /** A strike {@code dx}, {@code dz} from the dish: null if it's on its way, else why not. */
    public String strike(ServerPlayer p, int dx, int dz) {
        Uplink.Rules r = rules();
        int x = this.worldPosition.getX() + dx, z = this.worldPosition.getZ() + dz;
        boolean reach = Uplink.inReach(dx, dz, Math.max(1, r.scanRadius()));
        boolean loaded = reach && this.level.isLoaded(new BlockPos(x, this.worldPosition.getY(), z));
        boolean allowed = this.level.getGameRules().getBoolean(DateALiveMod.ORBITAL_STRIKES_RULE);
        String why = Uplink.strikeRefusal(allowed, earth(), sky, linked(), energy.getEnergyStored(), Uplink.left(time(), strikeUntil), reach, loaded, r);
        if (why != null) return why;
        energy.use(Math.max(0, r.strikeFe()));
        strikeUntil = time() + Math.max(0, r.strikeCooldown()) * 20L;
        setChanged();
        int y = this.level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        UplinkService.schedule((ServerLevel) this.level, new BlockPos(x, y, z), owner, r, this.level.getGameRules().getBoolean(DateALiveMod.ORBITAL_CRATERS_RULE));
        ModAdvancements.award(p, "orbital_strike");
        return null;
    }

    // ================================================================================================================ the window, saving
    @Override
    protected int status() {
        return now.ordinal();
    }

    @Override
    protected int extra(int index) {
        return switch (index) {
            case PERCENT -> !decrypting || total <= 0 ? 0 : (int) Math.min(100, progress * 100L / total);
            case LEFT -> !decrypting || total <= 0 ? 0 : Math.max(0, (total - progress + 19) / 20);
            case SCAN_LEFT -> Math.min(Short.MAX_VALUE, Uplink.left(time(), scanUntil));     // the window's numbers travel as shorts
            case STRIKE_LEFT -> Math.min(Short.MAX_VALUE, Uplink.left(time(), strikeUntil));
            default -> 0;
        };
    }

    @Override
    protected void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("decrypting", decrypting);
        tag.putInt("progress", progress);
        tag.putInt("total", total);
        tag.putLong("scanUntil", scanUntil);
        tag.putLong("strikeUntil", strikeUntil);
    }

    @Override
    protected void load(CompoundTag tag, HolderLookup.Provider registries) {
        decrypting = tag.getBoolean("decrypting");
        progress = tag.getInt("progress");
        total = tag.getInt("total");
        scanUntil = tag.getLong("scanUntil");
        strikeUntil = tag.getLong("strikeUntil");
    }
}
