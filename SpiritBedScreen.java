package datealive;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * The Spirit Bed window: who lives here, how far she may wander, her jobs, and who could move in. Drawn by hand like the
 * Spirit Journal (super.render is never called: in 1.21 it would draw the blurred background a second time).
 */
public class SpiritBedScreen extends Screen {
    private static final int PANEL = 0xF0141019, BORDER = 0xFF8A4FA8, WHITE = 0xFFFFFFFF, GREY = 0xFFA0A0A0, DARK = 0xFF606060, PINK = 0xFFFF8AD8;
    private static final int GREEN = 0xFF6BE36B, RED = 0xFFFF6060, ROW = 14, VISIBLE = 6, PAD = 8, LINE = 10;

    private final OpenBedPayload data;
    private int left, top, panelW, panelH, scroll;
    private final List<Hit> hits = new ArrayList<>();

    private record Hit(int x, int y, int w, int h, Runnable action) {}

    public SpiritBedScreen(OpenBedPayload data) {
        super(Component.literal("Spirit Bed"));
        this.data = data;
    }

    public OpenBedPayload data() {
        return data;
    }

    @Override
    protected void init() {
        panelW = Math.min(300, this.width - 16);
        panelH = Math.min(this.height - 16, fixedHeight() + Math.min(VISIBLE, data.candidates().size()) * ROW);
        left = (this.width - panelW) / 2;
        top = (this.height - panelH) / 2;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // =================================================================================================================
    // LAYOUT: every text is wrapped to the panel, and the panel is as tall as what it shows
    // =================================================================================================================

    private static final String HINT = "Switch jobs on or off in the Spirit Journal (quick wheel: Journal).";
    private static final String SEAL_FIRST = "Seal a spirit first: only spirits sealed to you can live here.";
    private static final String WHO = "Who should live here?", OTHER = "Or let someone else move in:";

    private int textW() {
        return panelW - 2 * PAD;
    }

    private List<FormattedCharSequence> wrap(String s, int w) {
        return this.font.split(Component.literal(s), Math.max(30, w));
    }

    /** "Farming: ✔ 2 crops" wrapped (later lines indented by the caller). */
    private List<FormattedCharSequence> jobText(String line) {
        String[] p = line.split("\\|", -1);
        return p.length < 4 ? List.of() : wrap(p[1] + ": " + p[2], textW() - 6);
    }

    private boolean nameFits() {
        return this.font.width("Lives here: " + data.spiritName()) <= textW();
    }

    /** The height of everything but the list of spirits who could move in. */
    private int fixedHeight() {
        boolean lives = !data.spirit().isEmpty();
        int h = 22;
        h += lives ? (nameFits() ? LINE : 2 * LINE) + 4 + 14 + 6 : LINE + 6;
        h += 14 + 8;                                                   // the wander area row
        if (lives && !data.jobs().isEmpty()) {
            h += LINE + 2;
            for (String line : data.jobs()) h += jobText(line).size() * LINE + 1;
            h += wrap(HINT, textW()).size() * LINE + 6;
        }
        if (!data.candidates().isEmpty()) h += wrap(lives ? OTHER : WHO, textW()).size() * LINE + 2;
        else if (!lives) h += wrap(SEAL_FIRST, textW()).size() * LINE;
        return h + PAD;
    }

    /** Cut to fit, with "..." at the end. */
    private String fit(String s, int w) {
        if (this.font.width(s) <= w) return s;
        return this.font.plainSubstrByWidth(s, Math.max(0, w - this.font.width("..."))) + "...";
    }

    private int lines(GuiGraphics g, List<FormattedCharSequence> lines, int x, int y, int color) {
        for (FormattedCharSequence l : lines) {
            g.drawString(this.font, l, x, y, color, false);
            y += LINE;
        }
        return y;
    }

    // =================================================================================================================
    // DRAWING
    // =================================================================================================================

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        hits.clear();
        g.fill(left, top, left + panelW, top + panelH, PANEL);
        g.fill(left, top, left + panelW, top + 1, BORDER);
        g.fill(left, top + panelH - 1, left + panelW, top + panelH, BORDER);
        g.fill(left, top, left + 1, top + panelH, BORDER);
        g.fill(left + panelW - 1, top, left + panelW, top + panelH, BORDER);
        g.drawString(this.font, "Spirit Bed", left + PAD, top + 6, PINK, false);
        button(g, mouseX, mouseY, left + panelW - 14, top + 3, 10, 12, "x", true, this::onClose);

        int x = left + PAD, y = top + 22, w = textW();
        boolean lives = !data.spirit().isEmpty();
        if (lives) {
            int nx = g.drawString(this.font, "Lives here: ", x, y, GREY, false);
            if (nameFits()) {
                g.drawString(this.font, data.spiritName(), nx, y, PINK, false);
            } else {
                y += LINE;
                g.drawString(this.font, fit(data.spiritName(), w), x, y, PINK, false);
            }
            y += LINE + 4;
            int bx = button(g, mouseX, mouseY, x, y, 60, 14, "Move out", true, () -> send(SpiritHome.UNASSIGN, ""));
            if (data.canSendHome()) button(g, mouseX, mouseY, bx + 6, y, 90, 14, "Send her home", true, () -> send(SpiritHome.SEND_HOME, ""));
            y += 20;
        } else {
            g.drawString(this.font, "Nobody lives here yet.", x, y, GREY, false);
            y += LINE + 6;
        }

        // the wander area
        g.drawString(this.font, "Wander area:", x, y + 3, GREY, false);
        int rx = x + this.font.width("Wander area:") + 8;
        button(g, mouseX, mouseY, rx, y, 14, 14, "-", data.radius() > SpiritJobs.MIN_RADIUS, () -> send(SpiritHome.RADIUS_SET, String.valueOf(data.radius() - 2)));
        String r = data.radius() + " blocks";
        g.drawString(this.font, r, rx + 20, y + 3, WHITE, false);
        button(g, mouseX, mouseY, rx + 26 + this.font.width(r), y, 14, 14, "+", data.radius() < SpiritJobs.MAX_RADIUS,
                () -> send(SpiritHome.RADIUS_SET, String.valueOf(data.radius() + 2)));
        y += 22;

        if (lives && !data.jobs().isEmpty()) {
            g.drawString(this.font, "Her jobs here:", x, y, GREY, false);
            y += LINE + 2;
            for (String line : data.jobs()) {
                String[] p = line.split("\\|", -1);
                if (p.length < 4) continue;
                boolean off = p[3].equals("1");
                int color = off ? DARK : p[2].startsWith("✔") ? GREEN : RED;
                List<FormattedCharSequence> wrapped = jobText(line);
                for (int i = 0; i < wrapped.size(); i++) {
                    g.drawString(this.font, wrapped.get(i), x + 6 + (i > 0 ? 6 : 0), y, color, false);
                    y += LINE;
                }
                y += 1;
            }
            y = lines(g, wrap(HINT, w), x, y + 2, DARK) + 4;
        }

        // who could move in
        if (!data.candidates().isEmpty()) {
            y = lines(g, wrap(lives ? OTHER : WHO, w), x, y, GREY) + 2;
            int max = Math.max(1, Math.min(VISIBLE, (top + panelH - PAD - y) / ROW));
            scroll = Math.max(0, Math.min(scroll, Math.max(0, data.candidates().size() - max)));
            for (int i = scroll; i < data.candidates().size() && i < scroll + max; i++) {
                String[] c = data.candidates().get(i).split("\\|", 2);
                if (c.length < 2) continue;
                String id = c[0];
                button(g, mouseX, mouseY, x + 6, y, w - 12, ROW - 2, fit(c[1], w - 20), true, () -> send(SpiritHome.ASSIGN, id));
                y += ROW;
            }
            if (data.candidates().size() > max) {
                String more = (scroll + 1) + "-" + Math.min(data.candidates().size(), scroll + max) + " of " + data.candidates().size() + " (scroll)";
                g.drawString(this.font, more, left + panelW - PAD - this.font.width(more), top + 6, DARK, false);
            }
        } else if (!lives) {
            lines(g, wrap(SEAL_FIRST, w), x, y, DARK);
        }
    }

    /** A hand-drawn button. Returns its right edge. */
    private int button(GuiGraphics g, int mx, int my, int x, int y, int w, int h, String label, boolean active, Runnable action) {
        boolean over = active && mx >= x && mx < x + w && my >= y && my < y + h;
        g.fill(x, y, x + w, y + h, !active ? 0xFF333333 : over ? 0xFFAA00AA : 0xFF550055);
        g.drawCenteredString(this.font, label, x + w / 2, y + (h - 8) / 2, active ? WHITE : 0xFF888888);
        if (active) hits.add(new Hit(x, y, w, h, action));
        return x + w;
    }

    private void send(int action, String value) {
        PacketDistributor.sendToServer(new BedActionPayload(data.pos(), action, value));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        for (Hit h : new ArrayList<>(hits)) {
            if (mouseX >= h.x && mouseX < h.x + h.w && mouseY >= h.y && mouseY < h.y + h.h) {
                h.action.run();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= (int) Math.signum(scrollY);
        return true;
    }
}
