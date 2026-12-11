package datealive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The confirm before inverting (the quick wheel's Invert; docs/42): what happens, with this server's numbers (Qlipha.warning),
 * and two buttons. Invert only works once it has been on the screen for ARM_TICKS, so a click meant for the wheel can't do it.
 * The server checks everything again. CLIENT only.
 */
public class InvertScreen extends Screen {
    static final int PANEL = 0xE0100814, BORDER = 0xFF8A1C3C, TITLE = 0xFFFF5577, WHITE = 0xFFFFFFFF, GREY = 0xFFAAAAAA,
            RED = 0xFF8A1030, RED_OVER = 0xFFC0204A, DIM = 0xFF333344, BUTTON = 0xFF2A2A3A, BUTTON_OVER = 0xFF44445A;
    /** How long Invert stays locked (ticks). */
    static final int ARM_TICKS = 40;
    /** The panel's widest, the buttons, a line, the space between paragraphs: it fits the smallest game window (320x240). */
    static final int W = 400, BUTTON_W = 110, BUTTON_H = 16, LINE = 9, GAP = 4, TEXT_TOP = 20;

    private int ticks;

    /** From the wheel: the screen, or why not. */
    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null) return;
        String why = WizardProgress.isWizard(p) ? "Only a Spirit can invert." : QliphaService.inverted(p)
                ? "Inverted: " + Qlipha.clock(p.getData(DateALiveMod.QLIPHA_LEFT)) + " left. An ally can reach you: right-click each other, then stay close."
                : QliphaService.refusal(p);
        if (why != null) {
            p.displayClientMessage(Component.literal("§5" + why), true);
            return;
        }
        mc.setScreen(new InvertScreen());
    }

    InvertScreen() {
        super(Component.literal("Invert?"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        ticks++;
    }

    boolean armed() {
        return ticks >= ARM_TICKS;
    }

    // ================================================================================================================ layout
    int panelW() {
        return Math.min(W, this.width - 20);
    }

    int left() {
        return (this.width - panelW()) / 2;
    }

    /** The text, a paragraph each: the warning (with this server's numbers), and the dress she'd wear. */
    List<String> paragraphs() {
        Player p = Minecraft.getInstance().player;
        Qlipha.Rules r = DateALiveConfig.qliphaRules();
        List<String> text = new ArrayList<>(Qlipha.warning(r));
        String spirit = p == null ? "none" : p.getData(DateALiveMod.SPIRIT_TYPE), demon = Qlipha.dress(spirit, true, r);
        if (!demon.equals(spirit)) text.add(text.size() - 1, "You'd wear " + SpiritProgress.name(demon) + "'s dress, " + SpiritProgress.name(spirit) + "'s Demon King.");
        return text;
    }

    /** Each paragraph wrapped to the panel. */
    List<List<FormattedCharSequence>> wrapped() {
        List<List<FormattedCharSequence>> out = new ArrayList<>();
        for (String para : paragraphs()) out.add(this.font.split(Component.literal(para), panelW() - 16));
        return out;
    }

    int textH() {
        List<List<FormattedCharSequence>> w = wrapped();
        int lines = 0;
        for (List<FormattedCharSequence> p : w) lines += p.size();
        return lines * LINE + Math.max(0, w.size() - 1) * GAP;
    }

    int panelH() {
        return TEXT_TOP + textH() + 8 + BUTTON_H + 6;
    }

    int top() {
        return Math.max(4, (this.height - panelH()) / 2);
    }

    int buttonsY() {
        return top() + panelH() - BUTTON_H - 6;
    }

    int invertX() {
        return this.width / 2 - BUTTON_W - 6;
    }

    int cancelX() {
        return this.width / 2 + 6;
    }

    static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ================================================================================================================ drawing
    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);                  // the background, once (1.21's Screen.render draws it)
        int x = left(), y = top(), w = panelW(), h = panelH();
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, BORDER);
        g.fill(x, y, x + w, y + h, PANEL);
        g.drawCenteredString(this.font, "Invert?", this.width / 2, y + 6, TITLE);
        int ly = y + TEXT_TOP;
        for (List<FormattedCharSequence> para : wrapped()) {
            for (FormattedCharSequence line : para) {
                g.drawString(this.font, line, x + 8, ly, WHITE, false);
                ly += LINE;
            }
            ly += GAP;
        }
        int by = buttonsY();
        boolean overInvert = armed() && inside(mouseX, mouseY, invertX(), by, BUTTON_W, BUTTON_H), overCancel = inside(mouseX, mouseY, cancelX(), by, BUTTON_W, BUTTON_H);
        g.fill(invertX(), by, invertX() + BUTTON_W, by + BUTTON_H, !armed() ? DIM : overInvert ? RED_OVER : RED);
        int left = (ARM_TICKS - ticks + 19) / 20;
        g.drawCenteredString(this.font, armed() ? "Invert" : "Invert (" + left + ")", invertX() + BUTTON_W / 2, by + 4, armed() ? WHITE : GREY);
        g.fill(cancelX(), by, cancelX() + BUTTON_W, by + BUTTON_H, overCancel ? BUTTON_OVER : BUTTON);
        g.drawCenteredString(this.font, "Not now", cancelX() + BUTTON_W / 2, by + 4, WHITE);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int by = buttonsY();
        if (inside(mouseX, mouseY, invertX(), by, BUTTON_W, BUTTON_H)) {
            if (!armed()) return true;
            PacketDistributor.sendToServer(new InvertPayload());
            this.onClose();
            return true;
        }
        if (inside(mouseX, mouseY, cancelX(), by, BUTTON_W, BUTTON_H)) {
            this.onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
