package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.List;

/**
 * An Orbital Relay: power sent through DEM's old satellites, without cables, to the relays on the same channel (its owner's
 * own: nobody else's relays share it). A sending relay beams what it gets up to maxTransfer a tick; what arrives (less the
 * loss) is shared among the receiving relays on the channel, which pass it on to the blocks around them. Each needs a view of
 * the sky, and a sending one a little power for its uplink. Other dimensions only with crossDimension. Only its owner can change its channel.
 * The relays only reach each other while their chunks are loaded. Gamerule orbitalRelays false: they're off.
 */
public class RelayBlockEntity extends PowerBlockEntity {
    private int channel;
    private boolean sending = true, online, sky, skyChecked, awarded;
    private int partners, moved, movedSecond, shownMoved;
    private Power.RelayStatus status = Power.RelayStatus.NO_PARTNER;

    public RelayBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.RELAY_BE.get(), pos, state, rules().capacity(), rules().capacity(), 0, 0);
    }

    static Power.RelayRules rules() {
        return DateALiveConfig.relayRules();
    }

    public int channel() { return channel; }
    public boolean sending() { return sending; }
    public boolean online() { return online; }
    public Power.RelayStatus relayStatus() { return status; }

    public void setChannel(int c) {
        channel = Power.channel(c, rules());
        setChanged();
    }

    public void setSending(boolean s) {
        sending = s;
        setChanged();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        PowerIndex.add(PowerIndex.RELAYS, this.level, this.worldPosition);
    }

    @Override
    public void setRemoved() {
        PowerIndex.remove(PowerIndex.RELAYS, this.level, this.worldPosition);
        super.setRemoved();
    }

    @Override
    public void broken(Level level, BlockPos pos) {
        PowerIndex.remove(PowerIndex.RELAYS, level, pos);
        super.broken(level, pos);
    }

    /** The online relays on this one's channel (same owner) that receive, everywhere it reaches. */
    List<RelayBlockEntity> receivers(Power.RelayRules r) {
        List<RelayBlockEntity> out = new ArrayList<>();
        if (!(this.level instanceof ServerLevel sl) || owner == null) return out;
        for (ResourceKey<Level> dim : PowerIndex.dimensions(PowerIndex.RELAYS)) {
            if (!r.crossDimension() && !dim.equals(this.level.dimension())) continue;
            ServerLevel there = dim.equals(sl.dimension()) ? sl : sl.getServer() == null ? null : sl.getServer().getLevel(dim);
            if (there == null) continue;
            for (BlockPos p : PowerIndex.all(PowerIndex.RELAYS, dim)) {
                if (p.equals(this.worldPosition) && there == this.level) continue;
                if (!there.isLoaded(p) || !(there.getBlockEntity(p) instanceof RelayBlockEntity other)) continue;
                if (other.sending || !other.online || other.channel != channel || !owner.equals(other.owner)) continue;
                out.add(other);
            }
        }
        return out;
    }

    @Override
    protected void tick() {
        Power.RelayRules r = rules();
        boolean allowed = this.level.getGameRules().getBoolean(DateALiveMod.ORBITAL_RELAYS_RULE);
        if (!skyChecked || this.level.getGameTime() % 20 == 0) {
            sky = this.level.canSeeSky(this.worldPosition.above());
            skyChecked = true;
        }
        // the sender pays for the uplink; a receiver needs only the sky (it may stand at an outpost with no power of its own)
        int upkeep = sending ? Math.max(0, r.upkeep()) : 0;
        online = allowed && sky && energy.getEnergyStored() >= upkeep;
        if (online) energy.use(upkeep);
        moved = 0;
        if (online && sending) {
            List<RelayBlockEntity> to = receivers(r);
            partners = to.size();
            int sendable = Math.min(Math.max(0, r.maxTransfer()), energy.getEnergyStored());
            if (!to.isEmpty() && sendable > 0) {
                int[] rooms = new int[to.size()];
                long room = 0;
                for (int i = 0; i < rooms.length; i++) {
                    rooms[i] = to.get(i).energy.room();
                    room += rooms[i];
                }
                int arriving = (int) Math.min(Power.afterLoss(sendable, r), room);
                int[] share = Power.share(arriving, rooms);
                int delivered = 0;
                for (int i = 0; i < share.length; i++) {
                    if (share[i] <= 0) continue;
                    delivered += to.get(i).energy.add(share[i]);
                    to.get(i).movedSecond += share[i];                    // what it received, for its window
                }
                if (delivered > 0) {
                    int keep = 100 - Power.clamp(r.lossPercent(), 0, 100);
                    int cost = keep <= 0 ? sendable : (int) Math.min(sendable, ((long) delivered * 100 + keep - 1) / keep);
                    energy.use(cost);
                    moved = delivered;
                    if (!awarded) {
                        ServerPlayer p = ownerPlayer();
                        if (p != null) {
                            ModAdvancements.award(p, "orbital_relay");
                            awarded = true;
                        }
                    }
                }
            }
        }
        if (!sending) pushEnergy(Math.max(0, r.maxTransfer()));
        movedSecond += moved;
        if (!sending) partners = online ? countSenders(r) : 0;
        if (this.level.getGameTime() % 20 == 0) {
            shownMoved = movedSecond / 20;
            movedSecond = 0;
        }
        status = !allowed ? Power.RelayStatus.OFF : !sky ? Power.RelayStatus.NO_SKY : !online ? Power.RelayStatus.NO_POWER
                : partners == 0 ? Power.RelayStatus.NO_PARTNER : Power.RelayStatus.LINKED;
        boolean lit = status == Power.RelayStatus.LINKED;
        if (getBlockState().getValue(PowerMachineBlock.ACTIVE) != lit) this.level.setBlock(this.worldPosition, getBlockState().setValue(PowerMachineBlock.ACTIVE, lit), 3);
    }

    /** For a receiving relay: the sending relays on its channel. */
    int countSenders(Power.RelayRules r) {
        int n = 0;
        if (!(this.level instanceof ServerLevel sl) || owner == null) return 0;
        for (ResourceKey<Level> dim : PowerIndex.dimensions(PowerIndex.RELAYS)) {
            if (!r.crossDimension() && !dim.equals(this.level.dimension())) continue;
            ServerLevel there = dim.equals(sl.dimension()) ? sl : sl.getServer() == null ? null : sl.getServer().getLevel(dim);
            if (there == null) continue;
            for (BlockPos p : PowerIndex.all(PowerIndex.RELAYS, dim)) {
                if (there.isLoaded(p) && there.getBlockEntity(p) instanceof RelayBlockEntity o && o != this && o.sending && o.online && o.channel == channel && owner.equals(o.owner)) n++;
            }
        }
        return n;
    }

    @Override
    public void use(ServerPlayer player) {
        if (owner != null && !owner.equals(player.getUUID()) && !player.hasPermissions(2)) {
            player.displayClientMessage(Component.literal("§c[Orbital Relay] Only its owner can tune it."), true);
            return;
        }
        super.use(player);
    }

    @Override
    public boolean button(ServerPlayer player, int id) {
        if (owner != null && !owner.equals(player.getUUID()) && !player.hasPermissions(2)) return false;
        switch (id) {
            case 0 -> setChannel(channel - 10);
            case 1 -> setChannel(channel - 1);
            case 2 -> setChannel(channel + 1);
            case 3 -> setChannel(channel + 10);
            case 4 -> setSending(!sending);
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public IEnergyStorage energyFor(Direction side) {
        return energy;
    }

    @Override
    public Kind kind() {
        return Kind.RELAY;
    }

    @Override
    protected int status() {
        return status.ordinal();
    }

    @Override
    protected int extra(int i) {
        return switch (i) {
            case 6 -> channel;
            case 7 -> sending ? 0 : 1;
            case 8 -> partners;
            case 9 -> lo(shownMoved);
            case 10 -> hi(shownMoved);
            default -> 0;
        };
    }

    @Override
    protected void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("channel", channel);
        tag.putBoolean("sending", sending);
    }

    @Override
    protected void load(CompoundTag tag, HolderLookup.Provider registries) {
        channel = tag.getInt("channel");
        sending = !tag.contains("sending") || tag.getBoolean("sending");
    }
}
