package datealive;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The conversation window: a chat with her lines on the left and yours on the right, like a messenger.
 * AI talks have a text box; scripted talks have three answers to pick from (or press 1, 2, 3).
 *
 * All the logic is in ConversationModel; this class only draws it and passes clicks and keys on.
 * The text box and button are drawn by hand (added with addWidget, not addRenderableWidget) and super.render is never
 * called: in 1.21 it draws the blurred background again, and drawing that twice in one frame crashes the game.
 */
public class ConversationScreen extends Screen {
    private static final int HEADER = 18;
    private static final int FOOTER = 70;
    private static final int LINE = 10;

    private static final int PANEL = 0xF0141019, BORDER = 0xFF8A4FA8, HER_BG = 0xE04A2A55, YOU_BG = 0xE0294A63;
    private static final int WHITE = 0xFFFFFFFF, GREY = 0xFFA0A0A0, DARK = 0xFF606060, PINK = 0xFFFF8AD8;
    private static final int GREEN = 0xFF6BE36B, RED = 0xFFFF6060, GOLD = 0xFFFFD24A;

    private final ConversationModel model;
    private EditBox input;
    private Button sendButton;
    private String draft = "";
    private int scroll;                  // pixels scrolled up from the newest line
    private int ticks;
    private int shownLines;

    private int left, top, panelW, panelH, logTop, logBottom, footerTop;
    private int fraxX = -1, fraxW;                // the "Ask Fraxinus" button in the header (-1: not shown)

    public ConversationScreen(ConversationModel model) {
        super(Component.literal("Conversation"));
        this.model = model;
    }

    public ConversationModel model() {
        return model;
    }

    @Override
    protected void init() {
        panelW = Math.min(400, this.width - 16);
        panelH = Math.min(260, this.height - 16);
        left = (this.width - panelW) / 2;
        top = (this.height - panelH) / 2;
        logTop = top + HEADER;
        footerTop = top + panelH - FOOTER;
        logBottom = footerTop - 4;

        if (model.info().ai()) {
            if (input != null) draft = input.getValue();     // init runs again when the window is resized
            input = new EditBox(this.font, left + 8, footerTop + 30, panelW - 16 - 56, 20, Component.literal("Message"));
            input.setMaxLength(Math.max(1, model.info().maxMessageLength()));
            input.setValue(draft);
            this.addWidget(input);
            sendButton = Button.builder(Component.literal("Send"), b -> sendTyped())
                    .bounds(left + panelW - 8 - 50, footerTop + 30, 50, 20).build();
            this.addWidget(sendButton);
            this.setInitialFocus(input);
        }
    }

    @Override
    public void tick() {
        ticks++;
        model.tick();
        if (input != null) input.setEditable(model.canAnswer());
        if (model.log().size() != shownLines) {          // something new appeared: jump to it
            shownLines = model.log().size();
            scroll = 0;
        }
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
        g.fill(left, top, left + panelW, top + panelH, PANEL);
        g.fill(left, top, left + panelW, top + 1, BORDER);
        g.fill(left, top + panelH - 1, left + panelW, top + panelH, BORDER);
        g.fill(left, top, left + 1, top + panelH, BORDER);
        g.fill(left + panelW - 1, top, left + panelW, top + panelH, BORDER);
        g.fill(left + 1, top + HEADER - 1, left + panelW - 1, top + HEADER, 0x60FFFFFF);
        g.fill(left + 1, footerTop - 1, left + panelW - 1, footerTop, 0x60FFFFFF);

        drawHeader(g, mouseX, mouseY);
        drawLog(g);
        drawFooter(g, mouseX, mouseY, partialTick);
    }

    private void drawHeader(GuiGraphics g, int mouseX, int mouseY) {
        ConversationModel.Info info = model.info();
        int x = left + 8, y = top + 5;
        x = g.drawString(this.font, info.name(), x, y, PINK, false) + 6;
        x = g.drawString(this.font, info.personality() + " · " + info.power(), x, y, GREY, false) + 10;
        int leftEnd = x;

        // right side: close, patience, score so far
        int rx = left + panelW - 8;
        boolean overClose = inside(mouseX, mouseY, rx - 8, top + 2, 10, 12);
        rx -= this.font.width("x");
        g.drawString(this.font, "x", rx, y, overClose ? WHITE : GREY, false);
        rx -= 10;
        for (int i = ConversationEngine.STRIKES - 1; i >= 0; i--) {
            rx -= this.font.width("♥") + 1;
            g.drawString(this.font, "♥", rx, y, i < model.patienceLeft() ? RED : DARK, false);
        }
        rx -= 8;
        String[] parts = {"Bad " + model.bad(), "  Okay " + model.neutral() + "  ", "Good " + model.good()};
        int[] colors = {RED, GREY, GREEN};
        for (int i = 0; i < parts.length; i++) {
            rx -= this.font.width(parts[i]);
            g.drawString(this.font, parts[i], rx, y, colors[i], false);
        }

        // Ask Fraxinus, between the two sides if there is room
        fraxX = -1;
        if (info.hints() > 0) {
            String label = model.hintsLeft() > 0 ? "✦ Ask Fraxinus" : "✦ Fraxinus";
            if (leftEnd + this.font.width(label) + 10 > rx) label = "✦";
            fraxW = this.font.width(label);
            if (leftEnd + fraxW + 6 <= rx) {
                fraxX = leftEnd;
                boolean can = model.canAskFraxinus();
                boolean over = can && inside(mouseX, mouseY, fraxX - 2, top + 2, fraxW + 4, 13);
                g.drawString(this.font, label, fraxX, y, can ? (over ? WHITE : 0xFF6FD3FF) : DARK, false);
            }
        }
    }

    /** A chat line laid out for drawing. */
    private record Block(ConversationModel.Entry entry, List<FormattedCharSequence> lines, int width, int height) {}

    private List<Block> layout() {
        int bubbleMax = (int) (panelW * 0.72);
        List<Block> blocks = new ArrayList<>();
        for (ConversationModel.Entry e : model.log()) {
            int wrap = e.who() == ConversationModel.Who.GAME ? panelW - 24 : bubbleMax - 8;
            List<FormattedCharSequence> lines = this.font.split(Component.literal(e.text()), wrap);
            int w = 0;
            for (FormattedCharSequence l : lines) w = Math.max(w, this.font.width(l));
            int h = lines.size() * LINE + (e.who() == ConversationModel.Who.GAME ? 2 : 6) + (e.feedback() >= 0 ? LINE : 0) + 4;
            blocks.add(new Block(e, lines, w, h));
        }
        return blocks;
    }

    private void drawLog(GuiGraphics g) {
        List<Block> blocks = layout();
        int total = 0;
        for (Block b : blocks) total += b.height();
        if (model.typing()) total += LINE + 10;
        int area = logBottom - logTop - 4;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, total - area)));
        int y = total <= area ? logTop + 4 : logBottom - total + scroll;

        g.enableScissor(left + 1, logTop, left + panelW - 1, logBottom);
        for (Block b : blocks) {
            if (y + b.height() >= logTop && y <= logBottom) drawBlock(g, b, y);
            y += b.height();
        }
        if (model.typing()) {
            String dots = ".".repeat(1 + (ticks / 8) % 3);
            g.fill(left + 8, y, left + 8 + 22, y + LINE + 6, HER_BG);
            g.drawString(this.font, dots, left + 12, y + 3, WHITE, false);
        }
        g.disableScissor();

        if (total > area && scroll < total - area) g.drawString(this.font, "▲", left + panelW - 12, logTop + 2, DARK, false);
    }

    private void drawBlock(GuiGraphics g, Block b, int y) {
        ConversationModel.Entry e = b.entry();
        if (e.who() == ConversationModel.Who.GAME) {
            for (FormattedCharSequence l : b.lines()) {
                g.drawString(this.font, l, left + (panelW - this.font.width(l)) / 2, y, GREY, false);
                y += LINE;
            }
            return;
        }
        if (e.feedback() >= 0) {                            // how she took your message
            String tag;
            int color;
            String pts = (e.points() > 0 ? "+" : "") + e.points();
            if (e.terrible()) { tag = "✖ That hurt her (" + pts + ")"; color = RED; }
            else if (e.feedback() == ConversationEngine.GOOD) { tag = "♥ She liked that (" + pts + ")"; color = GREEN; }
            else if (e.feedback() == ConversationEngine.NEUTRAL) { tag = "• Okay (" + pts + ")"; color = GREY; }
            else { tag = "✖ She didn't like that (" + pts + ")"; color = RED; }
            g.drawString(this.font, tag, left + 10, y, color, false);
            y += LINE;
        }
        boolean her = e.who() == ConversationModel.Who.HER;
        int w = b.width() + 8;
        int x = her ? left + 8 : left + panelW - 8 - w;
        int h = b.lines().size() * LINE + 6;
        g.fill(x, y, x + w, y + h, her ? HER_BG : YOU_BG);
        int ty = y + 3;
        for (FormattedCharSequence l : b.lines()) {
            g.drawString(this.font, l, x + 4, ty, WHITE, false);
            ty += LINE;
        }
    }

    private void drawFooter(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        ConversationModel.Summary s = model.summary();
        if (s != null) {
            drawSummary(g, s, mouseX, mouseY);
            return;
        }
        int x = left + 8;
        if (model.info().ai()) {
            String status = model.typing() ? model.info().name() + " is typing..."
                    : model.canAnswer() ? model.messagesLeft() + (model.messagesLeft() == 1 ? " message left" : " messages left") + "  ·  Enter to send"
                    : "";
            g.drawString(this.font, status, x, footerTop + 14, GREY, false);
            input.render(g, mouseX, mouseY, partialTick);
            if (input.getValue().isEmpty() && !input.isFocused() && model.canAnswer()) {
                g.drawString(this.font, "Say something...", input.getX() + 4, input.getY() + 6, DARK, false);
            }
            sendButton.active = model.canAnswer() && !input.getValue().isBlank();
            sendButton.render(g, mouseX, mouseY, partialTick);
            return;
        }
        List<String> answers = model.answers();
        boolean can = model.canAnswer();
        for (int i = 0; i < answers.size(); i++) {
            int by = footerTop + 3 + i * 22;
            int bw = panelW - 16;
            boolean over = can && inside(mouseX, mouseY, x, by, bw, 20);
            g.fill(x, by, x + bw, by + 20, !can ? 0x40303030 : over ? 0xC06A3A80 : 0xA0302038);
            String label = (i == model.hintSlot() ? "✦ " : "") + (i + 1) + ". " + answers.get(i);
            if (this.font.width(label) > bw - 10) label = this.font.plainSubstrByWidth(label, bw - 10 - this.font.width("...")) + "...";
            g.drawString(this.font, label, x + 5, by + 6, can ? WHITE : DARK, false);
        }
    }

    private void drawSummary(GuiGraphics g, ConversationModel.Summary s, int mouseX, int mouseY) {
        String title;
        int color;
        switch (s.mood()) {
            case PERFECT -> { title = "★ Perfect conversation!"; color = GOLD; }
            case GOOD -> { title = "♥ A good conversation"; color = GREEN; }
            case WALKED_OUT -> { title = "✖ " + model.info().name() + " walked away"; color = RED; }
            case INTERRUPTED -> { title = "Conversation interrupted"; color = GREY; }
            default -> { title = "Conversation over"; color = WHITE; }
        }
        int x = left + 8, y = footerTop + 3;
        g.drawString(this.font, title, x, y, color, false);
        g.drawString(this.font, "This talk:  " + s.good() + " good · " + s.neutral() + " okay · " + s.bad() + " bad", x, y + 13, WHITE, false);
        int d = s.delta();
        g.drawString(this.font, "Affection  " + s.affectionBefore() + " → " + s.affectionAfter() + "  (" + (d > 0 ? "+" : "") + d + ")"
                        + (s.dateBonus() > 0 ? "  incl. date +" + s.dateBonus() : ""),
                x, y + 25, d > 0 ? GREEN : d < 0 ? RED : GREY, false);
        g.drawString(this.font, "All talks:  " + s.lifeGood() + " good · " + s.lifeNeutral() + " okay · " + s.lifeBad() + " bad", x, y + 37, GREY, false);

        int bx = left + panelW - 8 - 60, by = footerTop + 44;
        boolean over = inside(mouseX, mouseY, bx, by, 60, 20);
        g.fill(bx, by, bx + 60, by + 20, over ? 0xC06A3A80 : 0xA0302038);
        g.drawCenteredString(this.font, "Close", bx + 30, by + 6, WHITE);
    }

    // =================================================================================================================
    // INPUT
    // =================================================================================================================

    private void sendTyped() {
        if (input != null && model.send(input.getValue())) {
            input.setValue("");
            scroll = 0;
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;      // the text box and the Send button
        if (button != 0) return false;
        int mx = (int) mouseX, my = (int) mouseY;
        if (inside(mx, my, left + panelW - 16, top + 2, 10, 12)) {
            this.onClose();
            return true;
        }
        if (fraxX >= 0 && inside(mx, my, fraxX - 2, top + 2, fraxW + 4, 13)) {
            return model.askFraxinus();
        }
        if (model.summary() != null) {
            if (inside(mx, my, left + panelW - 8 - 60, footerTop + 44, 60, 20)) {
                this.onClose();
                return true;
            }
            return false;
        }
        if (!model.info().ai()) {
            for (int i = 0; i < 3; i++) {
                if (inside(mx, my, left + 8, footerTop + 3 + i * 22, panelW - 16, 20)) return model.choose(i);
            }
        }
        if (inside(mx, my, left, logTop, panelW, logBottom - logTop) && model.typing()) {
            model.skip();                                                 // don't make me wait
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean enter = keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER;
        if (model.summary() != null && enter) {
            this.onClose();
            return true;
        }
        if (model.info().ai() && enter) {
            sendTyped();
            return true;
        }
        if (!model.info().ai() && keyCode >= GLFW.GLFW_KEY_1 && keyCode <= GLFW.GLFW_KEY_3) {
            if (model.choose(keyCode - GLFW.GLFW_KEY_1)) return true;
        }
        if (!model.info().ai() && keyCode == GLFW.GLFW_KEY_SPACE && model.typing()) {
            model.skip();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll += (int) (scrollY * 12);
        return true;
    }

    @Override
    public void onClose() {
        model.leave();
        super.onClose();
    }

    @Override
    public void removed() {
        model.leave();                                                    // also when the window is replaced or the game disconnects
        super.removed();
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
