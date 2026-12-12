package datealive;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * The client's side of a Bunker Kit: which design is picked, where it goes (the block clicked), how it's turned and moved, and
 * whether its ghost preview is showing. Reopening the picker on the same block keeps the turns and moves; a new block starts
 * facing you again.
 */
public final class BunkerClient {
    private BunkerClient() {}

    static String design;
    static BlockPos anchor;
    static int turns, ox, oy, oz, hand, tier = 1, floor = -1;
    static long previewUntil;

    /** The server says a kit was used on a block. */
    public static void kitUsed(OpenBunkerKitPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (p.sneak() && previewing() && p.pos().equals(anchor)) {
            build();
            return;
        }
        if (!p.pos().equals(anchor)) {
            turns = p.turns();
            ox = oy = oz = 0;
        }
        anchor = p.pos();
        tier = p.tier();
        hand = p.hand();
        if (selected() == null) {
            List<Bunker.Design> all = BunkerDesigns.all(true);
            design = all.isEmpty() ? null : all.get(0).id();
            floor = -1;
        }
        mc.setScreen(new BunkerScreen());
    }

    public static Bunker.Design selected() {
        return design == null ? null : BunkerDesigns.get(design, true);
    }

    static long now() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getGameTime();
    }

    public static boolean previewing() {
        return anchor != null && selected() != null && now() < previewUntil && holdingKit();
    }

    static boolean holdingKit() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        for (ItemStack s : List.of(mc.player.getMainHandItem(), mc.player.getOffhandItem())) if (s.getItem() instanceof BunkerKitItem) return true;
        return false;
    }

    static void preview() {
        previewUntil = now() + Math.max(5, DateALiveConfig.buildRules().previewSeconds()) * 20L;
        Minecraft mc = Minecraft.getInstance();
        Bunker.Design d = selected();
        if (mc.player != null && d != null) {
            mc.player.displayClientMessage(Component.literal("§bPreview: the " + d.name() + ". §7Red: in the way. Sneak-use the kit to build."), true);
        }
    }

    static void build() {
        Bunker.Design d = selected();
        if (d == null || anchor == null) return;
        PacketDistributor.sendToServer(new BuildBunkerPayload(d.id(), anchor, turns, ox, oy, oz, hand));
        previewUntil = 0;
    }

    /** A picker button. */
    static void press(int id) {
        Bunker.BuildRules r = DateALiveConfig.buildRules();
        Bunker.Design d = selected();
        switch (id) {
            case Bunker.Picker.FLOOR_DOWN -> floor = Math.max(0, shownFloor() - 1);
            case Bunker.Picker.FLOOR_UP -> floor = d == null ? 0 : Math.min(d.height() - 1, shownFloor() + 1);
            case Bunker.Picker.TURN_LEFT -> turns = Math.floorMod(turns - 1, 4);
            case Bunker.Picker.TURN_RIGHT -> turns = Math.floorMod(turns + 1, 4);
            case Bunker.Picker.UP -> oy = Bunker.clampOffset(oy + 1, r);
            case Bunker.Picker.DOWN -> oy = Bunker.clampOffset(oy - 1, r);
            case Bunker.Picker.LEFT -> ox = Bunker.clampOffset(ox - 1, r);
            case Bunker.Picker.RIGHT -> ox = Bunker.clampOffset(ox + 1, r);
            case Bunker.Picker.FWD -> oz = Bunker.clampOffset(oz - 1, r);      // away from you (its front faces you)
            case Bunker.Picker.BACK -> oz = Bunker.clampOffset(oz + 1, r);     // toward you
            default -> {}
        }
        if (id >= Bunker.Picker.TURN_LEFT && id <= Bunker.Picker.BACK && previewUntil > now()) preview();
    }

    static void pick(String id) {
        if (id.equals(design)) return;
        design = id;
        floor = -1;
    }

    /** The floor the map shows: the core's, until another is picked. */
    static int shownFloor() {
        Bunker.Design d = selected();
        if (d == null) return 0;
        if (floor < 0 || floor >= d.height()) {
            int[] c = d.core();
            return c == null ? d.ground() : c[1];
        }
        return floor;
    }
}
