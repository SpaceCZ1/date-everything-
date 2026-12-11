package datealive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * A scene of her story (docs/45). Her lines come one at a time (click, Space or Enter for the next); the lines so far stay
 * above, newest at the bottom. Then your answers, if there are any: pick one and what follows it plays out. Reading to the
 * end of a scene without answers, or picking one, tells the server (the token says which scene). Escape closes it; the dating
 * menu's "Her Story" plays it again. A scene that arrives while one is showing waits its turn. CLIENT only.
 */
public class SceneScreen extends Screen {
    static final int W = 360, H = 210, HEADER = 18, LINE = 10, OPT_H = 20, GAP = 4;
    static final int PANEL = 0xF0141019, BORDER = 0xFF8A4FA8, PINK = 0xFFFF8AD8, WHITE = 0xFFFFFFFF, GREY = 0xFFA0A0A0, DARK = 0xFF606060,
            BUTTON = 0xA0302038, OVER = 0xC06A3A80, NAME = 0xFFFFD24A, NARRATION = 0xFFB8B8C8;

    static final String YOU = "You";

    /** One line as shown: who says it ("" for narration) and what. */
    record Shown(String speaker, String text) {}

    final OpenScenePayload scene;
    final List<Shown> shown = new ArrayList<>();
    /** The lines still to come (her lines first; after an answer, what follows it). */
    final List<Shown> coming = new ArrayList<>();
    int picked = -1;
    boolean answered;
    /** A scene the server sent while this one was showing. */
    OpenScenePayload next;

    SceneScreen(OpenScenePayload scene) {
        super(Component.literal(scene.title()));
        this.scene = scene;
        for (int i = 0; i < scene.texts().size(); i++) coming.add(new Shown(i < scene.speakers().size() ? scene.speakers().get(i) : "", scene.texts().get(i)));
        step();
    }

    /** From the server: show it now, or after the one that's showing. */
    public static void show(OpenScenePayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof SceneScreen s) {
            s.next = p;                                                  // one waits for "Click to go on"; a newer one replaces it (the server sends the scene she's at)
            return;
        }
        mc.setScreen(new SceneScreen(p));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ================================================================================================================ state
    boolean choosing() { return coming.isEmpty() && picked < 0 && !scene.options().isEmpty(); }

    /** Everything's been read (and answered, if there was a question). */
    boolean finished() { return coming.isEmpty() && (scene.options().isEmpty() || picked >= 0); }

    /** The next line. */
    void step() {
        if (!coming.isEmpty()) shown.add(coming.remove(0));
    }

    /** A click on the text, Space or Enter: the next line; at the end, done. */
    void advance() {
        if (choosing()) return;
        if (!coming.isEmpty()) {
            step();
            return;
        }
        done();
    }

    /** At the end: tell the server (a scene without answers), then the waiting scene, or close. */
    void done() {
        if (scene.options().isEmpty() && !answered && scene.token() != 0) {
            answered = true;
            PacketDistributor.sendToServer(new SceneChoicePayload(scene.entityId(), scene.token(), -1));
        }
        Minecraft mc = Minecraft.getInstance();
        if (next != null) mc.setScreen(new SceneScreen(next));
        else this.onClose();
    }

    /** Your answer: sent, shown, and what follows it lined up. */
    void pick(int i) {
        if (!choosing() || i < 0 || i >= scene.options().size()) return;
        picked = i;
        answered = true;
        PacketDistributor.sendToServer(new SceneChoicePayload(scene.entityId(), scene.token(), i));
        shown.add(new Shown(YOU, scene.options().get(i)));
        for (int k = 0; k < scene.replyOf().size(); k++) {
            if (scene.replyOf().get(k) == i && k < scene.replyTexts().size()) coming.add(new Shown(k < scene.replySpeakers().size() ? scene.replySpeakers().get(k) : "", scene.replyTexts().get(k)));
        }
        step();
    }

    // ================================================================================================================ layout
    int panelW() { return Math.min(W, this.width - 16); }
    int panelH() { return Math.min(H, this.height - 16); }
    int left() { return (this.width - panelW()) / 2; }
    int top() { return (this.height - panelH()) / 2; }
    int bottom() { return top() + panelH(); }

    int optionX() { return left() + 10; }
    int optionW() { return panelW() - 20; }

    /** An answer's lines (two at most), wrapped to its button. */
    List<FormattedCharSequence> optionLines(int i) {
        List<FormattedCharSequence> l = this.font.split(Component.literal((i + 1) + ". " + scene.options().get(i)), optionW() - 12);
        return l.size() > 2 ? l.subList(0, 2) : l;
    }

    /** An answer's button: as tall as its lines. */
    int optionH(int i) { return optionLines(i).size() * LINE + OPT_H - LINE; }

    /** The answers' buttons, stacked from the bottom up. */
    int optionY(int i) {
        int y = bottom() - 8;
        for (int k = scene.options().size() - 1; k >= i; k--) y -= optionH(k) + (k < scene.options().size() - 1 ? GAP : 0);
        return y;
    }

    /** Where the text ends: above the answers, or above the "continue" line. */
    int textBottom() { return choosing() ? optionY(0) - 6 : bottom() - 20; }

    static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ================================================================================================================ drawing
    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x = left(), y = top(), w = panelW(), h = panelH();
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, BORDER);
        g.fill(x, y, x + w, y + h, PANEL);
        g.drawString(this.font, this.title.getString(), x + 8, y + 5, PINK, false);
        g.fill(x + 1, y + HEADER - 1, x + w - 1, y + HEADER, 0x60FFFFFF);

        // the lines so far, newest at the bottom, as many as fit
        int wrap = w - 24, bottom = textBottom(), top = y + HEADER + 4;
        List<List<FormattedCharSequence>> blocks = new ArrayList<>();
        int total = 0, from = shown.size();
        while (from > 0) {
            Shown s = shown.get(from - 1);
            List<FormattedCharSequence> lines = this.font.split(Component.literal(s.text()), wrap);
            int bh = lines.size() * LINE + (s.speaker().isEmpty() ? 0 : LINE) + 6;
            if (total + bh > bottom - top && from < shown.size()) break;
            blocks.add(0, lines);
            total += bh;
            from--;
        }
        int ty = bottom - total;
        for (int b = 0; b < blocks.size(); b++) {
            Shown s = shown.get(from + b);
            boolean newest = from + b == shown.size() - 1;
            if (!s.speaker().isEmpty()) {
                g.drawString(this.font, s.speaker(), x + 12, ty, newest ? NAME : DARK, false);
                ty += LINE;
            }
            for (FormattedCharSequence l : blocks.get(b)) {
                g.drawString(this.font, l, x + 12, ty, !newest ? GREY : s.speaker().isEmpty() ? NARRATION : WHITE, false);
                ty += LINE;
            }
            ty += 6;
        }

        if (choosing()) {
            for (int i = 0; i < scene.options().size(); i++) {
                int oy = optionY(i), oh = optionH(i);
                boolean over = inside(mouseX, mouseY, optionX(), oy, optionW(), oh);
                g.fill(optionX(), oy, optionX() + optionW(), oy + oh, over ? OVER : BUTTON);
                int ly = oy + 6;
                for (FormattedCharSequence l : optionLines(i)) {
                    g.drawString(this.font, l, optionX() + 6, ly, WHITE, false);
                    ly += LINE;
                }
            }
        } else {
            String hint = coming.isEmpty() ? (next != null ? "Click to go on" : "Click to close") : "Click to continue";
            g.drawString(this.font, hint, x + w - 10 - this.font.width(hint), y + h - 14, DARK, false);
        }
    }

    // ================================================================================================================ input
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        if (choosing()) {
            for (int i = 0; i < scene.options().size(); i++) {
                if (inside(mx, my, optionX(), optionY(i), optionW(), optionH(i))) {
                    pick(i);
                    return true;
                }
            }
            return true;
        }
        if (inside(mx, my, left(), top(), panelW(), panelH())) {
            advance();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_SPACE || keyCode == GLFW.GLFW_KEY_ENTER) {
            advance();
            return true;
        }
        if (choosing() && keyCode >= GLFW.GLFW_KEY_1 && keyCode < GLFW.GLFW_KEY_1 + scene.options().size()) {
            pick(keyCode - GLFW.GLFW_KEY_1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
