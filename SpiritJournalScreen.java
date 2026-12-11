package datealive;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The Spirit Journal: every spirit you have met on the left, everything about the chosen one on the right, and a
 * Summon button for spirits sealed to you. A spirit with a Spirit Bed also shows her home and her 3 jobs (click a job to
 * switch it on or off) and a "Send home" button while she is out with you. Drawn by hand like the conversation window (super.render is never called,
 * because in 1.21 it would draw the blurred background a second time and crash).
 */
public class SpiritJournalScreen extends Screen {
    private static final int LIST_W = 130, ROW = 20, LINE = 12;
    private static final int PANEL = 0xF0141019, BORDER = 0xFF8A4FA8, WHITE = 0xFFFFFFFF, GREY = 0xFFA0A0A0, DARK = 0xFF606060;
    private static final int PINK = 0xFFFF8AD8, RED = 0xFFFF6060, PURPLE = 0xFFB060FF, GREEN = 0xFF6BE36B;

    private final List<JournalEntry.View> entries;
    private final String alert;
    private final int[] summonWait;
    private int selected, scroll;
    private int left, top, panelW, panelH;
    /** Job rows drawn this frame (clicked to switch the job). */
    private final List<JobRow> jobRows = new ArrayList<>();

    private record JobRow(int x, int y, int w, int h, String uuid, String job) {}

    public SpiritJournalScreen(List<JournalEntry.View> entries, String alert) {
        super(Component.literal("Spirit Journal"));
        this.entries = entries;
        this.alert = alert == null ? "" : alert;
        this.summonWait = new int[entries.size()];
        for (int i = 0; i < entries.size(); i++) summonWait[i] = entries.get(i).summonWait();
    }

    public List<JournalEntry.View> entries() { return entries; }
    public int selected() { return selected; }
    public int scroll() { return scroll; }

    /** The uuid of the spirit being looked at, or "". */
    public String selectedUuid() {
        return selected >= 0 && selected < entries.size() ? entries.get(selected).uuid() : "";
    }

    /** After a refresh: look at the same spirit again (if she is still in the journal). */
    public void keep(String uuid, int oldScroll) {
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).uuid().equals(uuid)) {
                selected = i;
                scroll = Math.max(0, Math.min(oldScroll, i));
                return;
            }
        }
    }

    @Override
    protected void init() {
        panelW = Math.min(420, this.width - 16);
        panelH = Math.min(250, this.height - 16);
        left = (this.width - panelW) / 2;
        top = (this.height - panelH) / 2;
    }

    @Override
    public void tick() {
        for (int i = 0; i < summonWait.length; i++) if (summonWait[i] > 0) summonWait[i]--;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // =================================================================================================================
    // DRAWING
    // =================================================================================================================

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        jobRows.clear();
        g.fill(left, top, left + panelW, top + panelH, PANEL);
        g.fill(left, top, left + panelW, top + 1, BORDER);
        g.fill(left, top + panelH - 1, left + panelW, top + panelH, BORDER);
        g.fill(left, top, left + 1, top + panelH, BORDER);
        g.fill(left + panelW - 1, top, left + panelW, top + panelH, BORDER);
        g.drawString(this.font, "Spirit Journal", left + 8, top + 6, PINK, false);
        g.drawString(this.font, entries.size() + (entries.size() == 1 ? " spirit met" : " spirits met"), left + 90, top + 6, GREY, false);
        boolean overClose = inside(mouseX, mouseY, left + panelW - 16, top + 3, 12, 12);
        g.drawString(this.font, "x", left + panelW - 12, top + 6, overClose ? WHITE : GREY, false);
        if (!alert.isEmpty()) {
            int color = alert.contains("hunted") ? RED : alert.contains("watched") ? 0xFFFFD050 : GREY;
            g.drawString(this.font, alert, left + panelW - 20 - this.font.width(alert), top + 6, color, false);
        }
        g.fill(left + 1, top + 18, left + panelW - 1, top + 19, 0x60FFFFFF);

        if (entries.isEmpty()) {
            g.drawCenteredString(this.font, "You haven't met any spirits yet.", left + panelW / 2, top + panelH / 2 - 4, GREY);
            return;
        }
        drawList(g, mouseX, mouseY);
        g.fill(left + LIST_W + 4, top + 19, left + LIST_W + 5, top + panelH - 1, 0x60FFFFFF);
        drawDetails(g, mouseX, mouseY);
    }

    private int listTop() { return top + 22; }
    private int visibleRows() { return Math.max(1, (panelH - 26) / ROW); }

    private void drawList(GuiGraphics g, int mouseX, int mouseY) {
        int rows = visibleRows();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, entries.size() - rows)));
        for (int r = 0; r < rows && scroll + r < entries.size(); r++) {
            int i = scroll + r;
            JournalEntry.View v = entries.get(i);
            int y = listTop() + r * ROW;
            boolean over = inside(mouseX, mouseY, left + 4, y, LIST_W - 4, ROW - 2);
            if (i == selected) g.fill(left + 4, y, left + LIST_W, y + ROW - 2, 0xC06A3A80);
            else if (over) g.fill(left + 4, y, left + LIST_W, y + ROW - 2, 0x60302038);
            g.drawString(this.font, v.name(), left + 8, y + 2, statusColor(v), false);
            g.drawString(this.font, v.power(), left + 8, y + 10, DARK, false);
        }
        if (entries.size() > rows) {
            g.drawString(this.font, (scroll + 1) + "-" + Math.min(entries.size(), scroll + rows) + "/" + entries.size(),
                    left + LIST_W - 40, top + panelH - 10, DARK, false);
        }
    }

    private void drawDetails(GuiGraphics g, int mouseX, int mouseY) {
        JournalEntry.View v = entries.get(selected);
        int x = left + LIST_W + 12, w = panelW - LIST_W - 20, y = top + 24;

        int nx = g.drawString(this.font, v.name(), x, y, PINK, false) + 6;
        g.drawString(this.font, this.font.plainSubstrByWidth(v.personality() + " · " + v.power(), Math.max(0, x + w - nx)), nx, y, GREY, false);
        y += LINE + 2;
        g.drawString(this.font, statusText(v) + "  ·  " + v.stage(), x, y, statusColor(v), false);
        y += LINE;

        int barW = Math.min(110, w - 40);
        g.fill(x, y + 1, x + barW, y + 7, 0xFF404040);
        int filled = (int) (Math.max(0, Math.min(100, v.affection())) / 100.0 * barW);
        g.fill(x, y + 1, x + filled, y + 7, v.affection() < 0 ? RED : 0xFFFF55FF);
        g.drawString(this.font, "Affection " + v.affection(), x + barW + 6, y, WHITE, false);
        y += LINE;

        g.drawString(this.font, "Where: " + v.where(), x, y, GREY, false);
        y += LINE;
        g.drawString(this.font, "Met on day " + v.metDay() + "  ·  last seen day " + v.seenDay(), x, y, GREY, false);
        y += LINE;
        String talks = "Talks: " + v.good() + " good · " + v.neutral() + " okay · " + v.bad() + " bad";
        if (v.walkouts() > 0) talks += " · walked out " + v.walkouts() + "x";
        g.drawString(this.font, this.font.plainSubstrByWidth(talks, w), x, y, WHITE, false);
        y += LINE;
        String gifts = "Gifts: " + v.gifts() + "  ·  " + (v.lovedGift().isEmpty() ? "favourite: ???" : "loves " + v.lovedGift());
        g.drawString(this.font, this.font.plainSubstrByWidth(gifts, w), x, y, WHITE, false);
        y += LINE;
        g.drawString(this.font, "Dates: " + v.dates() + (v.lastDatePlace().isEmpty() ? "" : "  ·  last: " + v.lastDatePlace()), x, y, WHITE, false);
        y += LINE;
        y = drawHome(g, v, x, y, w, mouseX, mouseY);
        if (!v.dateInfo().isEmpty()) {
            for (FormattedCharSequence l : this.font.split(Component.literal(v.dateInfo()), w)) {
                g.drawString(this.font, l, x, y, PINK, false);
                y += LINE - 2;
            }
            y += 2;
        }

        int buttonTop = top + panelH - 28;
        if (!v.memories().isEmpty() && y + LINE + 9 <= buttonTop - 2) {
            y += 2;
            g.drawString(this.font, "Memories:", x, y, PINK, false);
            y += LINE;
            outer:
            for (int i = v.memories().size() - 1; i >= 0; i--) {             // newest first
                for (FormattedCharSequence l : this.font.split(Component.literal("- " + v.memories().get(i)), w)) {
                    if (y + 9 > buttonTop - 2) break outer;
                    g.drawString(this.font, l, x, y, WHITE, false);
                    y += LINE - 2;
                }
            }
        }
        if (!v.notes().isEmpty() && y + LINE + 9 <= buttonTop - 2) {
            y += 2;
            g.drawString(this.font, "She remembers:", x, y, GREY, false);
            y += LINE;
            outer:
            for (String note : v.notes()) {
                for (FormattedCharSequence l : this.font.split(Component.literal("- " + note), w)) {
                    if (y + 9 > buttonTop - 2) break outer;
                    g.drawString(this.font, l, x, y, WHITE, false);
                    y += LINE - 2;
                }
            }
        }

        if (canSummon(v)) {
            int wait = summonWait[selected];
            String label = wait > 0 ? "Summon in " + clock(wait) : "Summon";
            boolean over = wait == 0 && inside(mouseX, mouseY, x, buttonTop, 100, 20);
            g.fill(x, buttonTop, x + 100, buttonTop + 20, wait > 0 ? 0xFF333333 : over ? 0xFFAA00AA : 0xFF550055);
            g.drawCenteredString(this.font, label, x + 50, buttonTop + 6, wait > 0 ? 0xFF888888 : WHITE);
        }
        if (v.canSendHome()) {
            boolean over = inside(mouseX, mouseY, x + 106, buttonTop, 90, 20);
            g.fill(x + 106, buttonTop, x + 196, buttonTop + 20, over ? 0xFFAA00AA : 0xFF550055);
            g.drawCenteredString(this.font, "Send home", x + 151, buttonTop + 6, WHITE);
        }
    }

    /** "Home: bed at ... · now: farming" and her 3 jobs, each with a box you click to switch it on or off. */
    private int drawHome(GuiGraphics g, JournalEntry.View v, int x, int y, int w, int mouseX, int mouseY) {
        if (v.jobs().isEmpty()) return y;
        String home = v.home().isEmpty() ? "Home: none (give her a Spirit Bed)" : "Home: " + v.home();
        for (FormattedCharSequence l : this.font.split(Component.literal(home), w)) {
            g.drawString(this.font, l, x, y, GREY, false);
            y += LINE - 2;
        }
        y += 2;
        for (String line : v.jobs()) {
            String[] p = line.split("\\|", -1);
            if (p.length < 4) continue;
            boolean off = p[3].equals("1");
            List<FormattedCharSequence> text = this.font.split(Component.literal(p[1] + ": " + p[2]), Math.max(30, w - 12));   // wrapped, never cut
            int rowH = text.size() * (LINE - 2) + 1;
            boolean over = inside(mouseX, mouseY, x, y - 1, w, rowH);
            g.fill(x, y, x + 8, y + 8, over ? 0xFFFFFFFF : 0xFF808080);
            g.fill(x + 1, y + 1, x + 7, y + 7, off ? 0xFF202020 : GREEN);
            int color = off ? DARK : p[2].startsWith("✔") ? GREEN : p[2].startsWith("✘") ? 0xFFE08080 : GREY;
            for (int i = 0; i < text.size(); i++) g.drawString(this.font, text.get(i), x + 12, y + i * (LINE - 2), color, false);
            jobRows.add(new JobRow(x, y - 1, w, rowH, v.uuid(), p[0]));
            y += rowH;
        }
        return y + 1;
    }

    private static boolean canSummon(JournalEntry.View v) {
        return v.sealedByYou() && v.status().equals("sealed");
    }

    private static String statusText(JournalEntry.View v) {
        return switch (v.status()) {
            case "sealed" -> v.sealedByYou() ? "Sealed to you" : "Sealed to someone else";
            case "rogue" -> "Rogue";
            case "captured" -> "Held by the AST";
            case "demon king" -> "Demon King";
            case "gone" -> "Gone";
            default -> "Wild";
        };
    }

    private static int statusColor(JournalEntry.View v) {
        return switch (v.status()) {
            case "sealed" -> v.sealedByYou() ? PINK : GREY;
            case "rogue", "captured" -> RED;
            case "demon king" -> PURPLE;
            case "gone" -> DARK;
            default -> GREEN;
        };
    }

    static String clock(int ticks) {
        int secs = (ticks + 19) / 20;
        return secs / 60 + ":" + String.format("%02d", secs % 60);
    }

    // =================================================================================================================
    // INPUT
    // =================================================================================================================

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int mx = (int) mouseX, my = (int) mouseY;
        if (inside(mx, my, left + panelW - 16, top + 3, 12, 12)) {
            this.onClose();
            return true;
        }
        if (entries.isEmpty()) return false;
        int rows = visibleRows();
        for (int r = 0; r < rows && scroll + r < entries.size(); r++) {
            if (inside(mx, my, left + 4, listTop() + r * ROW, LIST_W - 4, ROW - 2)) {
                selected = scroll + r;
                return true;
            }
        }
        JournalEntry.View v = entries.get(selected);
        for (JobRow r : jobRows) {
            if (r.uuid().equals(v.uuid()) && inside(mx, my, r.x(), r.y(), r.w(), r.h())) {
                PacketDistributor.sendToServer(new JobTogglePayload(r.uuid(), r.job()));
                return true;
            }
        }
        if (v.canSendHome() && inside(mx, my, left + LIST_W + 12 + 106, top + panelH - 28, 90, 20)) {
            PacketDistributor.sendToServer(new SendHomePayload(v.uuid()));
            return true;
        }
        if (canSummon(v) && summonWait[selected] == 0 && inside(mx, my, left + LIST_W + 12, top + panelH - 28, 100, 20)) {
            PacketDistributor.sendToServer(new SummonSpiritPayload(v.uuid()));
            this.onClose();                                  // so you can watch her arrive
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!entries.isEmpty() && keyCode == GLFW.GLFW_KEY_DOWN) {
            selected = Math.min(entries.size() - 1, selected + 1);
            if (selected >= scroll + visibleRows()) scroll = selected - visibleRows() + 1;
            return true;
        }
        if (!entries.isEmpty() && keyCode == GLFW.GLFW_KEY_UP) {
            selected = Math.max(0, selected - 1);
            if (selected < scroll) scroll = selected;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= (int) Math.signum(scrollY);
        return true;
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
