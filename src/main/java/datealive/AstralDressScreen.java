package datealive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The astral dress picker: your spirit's three designs side by side, each shown on you (turning to follow the mouse), with its
 * name and a line about it. Click one to wear it. It opens the first time you transform into a spirit whose dresses have
 * designs, and the quick wheel's Astral Dress button opens it any time, transformed or not. CLIENT only.
 */
public class AstralDressScreen extends Screen {
    private static final int PANEL = 0xC0101018, BORDER = 0xFF6A4C8C, PICKED = 0xFFE0B0FF, WHITE = 0xFFFFFFFF, GREY = 0xFFAAAAAA, PINK = 0xFFFF88DD;

    private final String spirit;
    private final boolean first;
    private final ItemStack[][] looks = new ItemStack[AstralDresses.STYLES][];
    private int worn;
    private int left, top, panelW, panelH, gap;

    /** Opens the picker for {@code spirit} (or says why not: you're not a spirit, or her dresses aren't made yet). */
    public static void open(String spirit, boolean first) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!AstralDresses.designed(spirit)) {
            boolean none = spirit == null || spirit.equals("none") || AstralDressItem.pieces(spirit) == null;
            mc.player.displayClientMessage(Component.literal(none ? "§7Only a spirit has an astral dress to change."
                    : "§7This spirit's astral dresses are still being made."), true);
            return;
        }
        mc.setScreen(new AstralDressScreen(spirit, first));
    }

    AstralDressScreen(String spirit, boolean first) {
        super(Component.literal("Astral Dress"));
        this.spirit = spirit;
        this.first = first;
        Item[] pieces = AstralDressItem.pieces(spirit);
        for (int s = 0; s < AstralDresses.STYLES; s++) {
            // in the order the inventory keeps armor: feet, legs, chest, head
            looks[s] = new ItemStack[]{AstralDressItem.styled(pieces[3], s), AstralDressItem.styled(pieces[2], s), AstralDressItem.styled(pieces[1], s), AstralDressItem.styled(pieces[0], s)};
        }
        LocalPlayer p = Minecraft.getInstance().player;
        this.worn = p == null ? 0 : AstralDresses.worn(p.getData(DateALiveMod.DRESS_STYLES), spirit);
    }

    @Override
    protected void init() {
        this.gap = 8;
        this.panelW = Math.min(150, (this.width - 24 - 2 * gap) / 3);
        this.panelH = Math.min(220, this.height - 70);
        this.left = (this.width - 3 * panelW - 2 * gap) / 2;
        this.top = 34;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int panelX(int s) {
        return left + s * (panelW + gap);
    }

    private int buttonY() {
        return top + panelH - 26;
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        String who = spirit.substring(0, 1).toUpperCase() + spirit.substring(1);
        g.drawCenteredString(this.font, who + "'s " + AstralDresses.kind(spirit), this.width / 2, 10, PINK);
        String hint = first ? "Choose how you appear as a spirit. Change it any time from the quick wheel ("
                + KeybindHandler.KeybindSetup.ABILITY_MENU_KEY.getTranslatedKeyMessage().getString() + ")." : "All three protect the same.";
        g.drawCenteredString(this.font, hint, this.width / 2, 21, GREY);
        for (int s = 0; s < AstralDresses.STYLES; s++) {
            int x = panelX(s);
            boolean picked = s == worn;
            g.fill(x, top, x + panelW, top + panelH, PANEL);
            int b = picked ? PICKED : BORDER;
            g.fill(x, top, x + panelW, top + 1, b);
            g.fill(x, top + panelH - 1, x + panelW, top + panelH, b);
            g.fill(x, top, x + 1, top + panelH, b);
            g.fill(x + panelW - 1, top, x + panelW, top + panelH, b);
            // you, in this design
            int textTop = top + panelH - 64;
            drawWearing(g, s, x + 6, top + 6, x + panelW - 6, textTop - 4, mouseX, mouseY);
            g.drawCenteredString(this.font, AstralDresses.name(spirit, s), x + panelW / 2, textTop, picked ? PICKED : WHITE);
            int y = textTop + 12;
            for (FormattedCharSequence line : this.font.split(Component.literal(AstralDresses.style(spirit, s).about()), panelW - 10)) {
                if (y > buttonY() - 9) break;
                g.drawCenteredString(this.font, line, x + panelW / 2, y, GREY);
                y += 9;
            }
            int bx = x + 10, bw = panelW - 20;
            boolean over = !picked && inside(mouseX, mouseY, bx, buttonY(), bw, 20);
            g.fill(bx, buttonY(), bx + bw, buttonY() + 20, picked ? 0xFF333344 : over ? 0xFFAA00AA : 0xFF550055);
            g.drawCenteredString(this.font, picked ? "Wearing" : "Wear this", bx + bw / 2, buttonY() + 6, picked ? GREY : WHITE);
        }
        int dy = top + panelH + 8;
        boolean overDone = inside(mouseX, mouseY, this.width / 2 - 40, dy, 80, 18);
        g.fill(this.width / 2 - 40, dy, this.width / 2 + 40, dy + 18, overDone ? 0xFFAA00AA : 0xFF550055);
        g.drawCenteredString(this.font, "Done", this.width / 2, dy + 5, WHITE);
    }

    /** You, wearing design {@code style}: your armor is swapped for it while you're drawn, then put back. */
    private void drawWearing(GuiGraphics g, int style, int x1, int y1, int x2, int y2, int mouseX, int mouseY) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || y2 - y1 < 20) return;
        NonNullList<ItemStack> armor = p.getInventory().armor;
        ItemStack[] saved = new ItemStack[armor.size()];
        for (int i = 0; i < saved.length; i++) saved[i] = armor.get(i);
        try {
            for (int i = 0; i < 4 && i < saved.length; i++) armor.set(i, looks[style][i]);
            int scale = Math.max(16, Math.min(60, (y2 - y1) * 2 / 5));
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, x1, y1, x2, y2, scale, 0.0625F, mouseX, mouseY, p);
        } finally {
            for (int i = 0; i < saved.length; i++) armor.set(i, saved[i]);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int mx = (int) mouseX, my = (int) mouseY;
        for (int s = 0; s < AstralDresses.STYLES; s++) {
            if (s != worn && inside(mx, my, panelX(s) + 10, buttonY(), panelW - 20, 20)) {
                worn = s;
                PacketDistributor.sendToServer(new ChooseDressPayload(s));
                return true;
            }
        }
        if (inside(mx, my, this.width / 2 - 40, top + panelH + 8, 80, 18)) {
            this.onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
