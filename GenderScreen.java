package datealive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Your gender and body (docs/43, docs/44): on your first join, and with /datealive gender. Two tabs:
 *
 * <ul>
 *   <li><b>You:</b> Male, Female or Other; Other picks a feminine or masculine body. With changing switched off on the server,
 *       a choice already made is locked here.</li>
 *   <li><b>Shape</b> (a feminine body): eight sliders, Size, Separation, Height, Depth, Rotation, Bounce, Floppiness and
 *       Firmness, and Reset.</li>
 * </ul>
 *
 * Your model on the left shows it all as you change it (move the mouse to turn it). Done sends it (the server checks it);
 * Later (the first time) or Cancel closes it, and the first time you're asked again next join. CLIENT only.
 */
public class GenderScreen extends Screen {
    static final int W = 300, H = 196, PREVIEW_W = 84;
    static final int PANEL = 0xF0141019, BORDER = 0xFF8A4FA8, PINK = 0xFFFF8AD8, WHITE = 0xFFFFFFFF, GREY = 0xFFA0A0A0, DARK = 0xFF606060,
            BUTTON = 0xFF2A2433, OVER = 0xFF443A55, PICKED = 0xFF8A3FA8, FILL = 0xFF3C3A8C, FILL_OVER = 0xFF4C4AA8, DIM = 0xA0000000;
    static final int BW = 58, BH = 16, GAP = 4, TAB_W = 46, TAB_H = 12, SH = 16, ROW = 21;
    static final int YOU = 0, SHAPE = 1;

    final boolean first;
    String gender, body;
    BodyShape.Shape shape;
    int page = YOU;
    int dragging = -1;

    GenderScreen(boolean first, String gender, String body, BodyShape.Shape shape) {
        super(Component.literal(first ? "Who are you?" : "Gender and body"));
        this.first = first;
        this.gender = PlayerGender.chosen(gender) ? gender : null;
        this.body = PlayerGender.body(gender, body);
        this.shape = shape;
    }

    /** From the server: your choice so far, or the Female Gender Mod's if you haven't chosen here (its menu is yours too). */
    public static void open(boolean first) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        String gender = p.getData(DateALiveMod.GENDER), body = p.getData(DateALiveMod.BODY);
        if (!PlayerGender.chosen(gender)) {
            String[] fgm = PlayerGender.fromFgm(FgmBridge.gender(p.getUUID()));
            if (fgm != null) {
                gender = fgm[0];
                body = fgm[1];
            }
        }
        mc.setScreen(new GenderScreen(first, gender, body, BodyShape.shape(p.getData(DateALiveMod.CHEST), p.getData(DateALiveMod.SHAPE))));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        BodyRender.preview = previewNow();
    }

    boolean feminine() {
        return gender != null && PlayerGender.FEMININE.equals(PlayerGender.body(gender, body));
    }

    BodyRender.Preview previewNow() {
        return gender == null ? null : new BodyRender.Preview(feminine(), shape);
    }

    /** Your choice is already made and the server won't let it change (the sliders still move). */
    boolean locked() {
        Minecraft mc = Minecraft.getInstance();
        return !DateALiveConfig.genderRules().allowChange() && mc.player != null && PlayerGender.chosen(mc.player.getData(DateALiveMod.GENDER));
    }

    // ================================================================================================================ layout
    int panelW() { return Math.min(W, this.width - 16); }
    int panelH() { return Math.min(H, this.height - 16); }
    int left() { return (this.width - panelW()) / 2; }
    int top() { return (this.height - panelH()) / 2; }
    int col() { return left() + PREVIEW_W + 10; }
    int right() { return left() + panelW() - 10; }

    /** The two tabs, at the title's height on the right. */
    int tabX(int i) { return right() - (2 - i) * TAB_W - (1 - i) * GAP; }
    int tabY() { return top() + 4; }

    /** You: the three genders' buttons, then Other's two bodies. */
    int genderY() { return top() + 44; }                          // below the title and the first time's line
    int genderX(int i) { return col() + i * (BW + GAP); }
    boolean showBody() { return "other".equals(gender); }
    int bodyY() { return genderY() + BH + 18; }
    int bodyX(int i) { return col() + i * (BW + 22 + GAP); }

    /** Shape: eight sliders, two to a row, then Reset. */
    int sliderW() { return (right() - col() - GAP) / 2; }
    int sliderX(int i) { return col() + (i % 2) * (sliderW() + GAP); }
    int sliderY(int i) { return top() + 34 + (i / 2) * ROW; }
    int resetY() { return sliderY(BodyShape.COUNT - 1) + ROW + 2; }

    int footY() { return top() + panelH() - BH - 8; }
    int doneX() { return right() - 2 * BW - GAP; }
    int laterX() { return right() - BW; }

    static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    static final String[] GENDERS = {"male", "female", "other"}, BODIES = {PlayerGender.FEMININE, PlayerGender.MASCULINE};

    // ================================================================================================================ drawing
    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);                  // the background, once
        if (page == SHAPE && !feminine()) page = YOU;
        int x = left(), y = top(), w = panelW(), h = panelH();
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, BORDER);
        g.fill(x, y, x + w, y + h, PANEL);
        g.drawString(this.font, this.title.getString(), x + 8, y + 7, PINK, false);
        if (first) g.drawString(this.font, "Change it later with /datealive gender.", x + 8, y + 18, GREY, false);
        tab(g, "You", 0, true, mouseX, mouseY);
        tab(g, "Shape", 1, feminine(), mouseX, mouseY);

        // your model, as you choose
        LocalPlayer p = Minecraft.getInstance().player;
        g.fill(x + 6, y + 30, x + PREVIEW_W, y + h - 8, 0xFF0C0A10);
        if (p != null) InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 6, y + 30, x + PREVIEW_W, y + h - 8, 48, 0.0625F, mouseX, mouseY, p);

        if (page == YOU) you(g, mouseX, mouseY);
        else sliders(g, mouseX, mouseY);

        button(g, "Done", doneX(), footY(), BW, false, gender == null ? -1 : mouseX, mouseY);
        if (gender == null) g.fill(doneX(), footY(), doneX() + BW, footY() + BH, DIM);
        button(g, first ? "Later" : "Cancel", laterX(), footY(), BW, false, mouseX, mouseY);
    }

    void you(GuiGraphics g, int mouseX, int mouseY) {
        boolean locked = locked();
        g.drawString(this.font, "Gender", col(), genderY() - 11, WHITE, false);
        for (int i = 0; i < 3; i++) button(g, PlayerGender.of(GENDERS[i]).label, genderX(i), genderY(), BW, GENDERS[i].equals(gender), locked ? -1 : mouseX, mouseY);
        if (showBody()) {
            g.drawString(this.font, "Body", col(), bodyY() - 11, WHITE, false);
            for (int i = 0; i < 2; i++) button(g, i == 0 ? "Feminine" : "Masculine", bodyX(i), bodyY(), BW + 22, BODIES[i].equals(body), locked ? -1 : mouseX, mouseY);
        }
        int below = (showBody() ? bodyY() : genderY()) + BH + 8;
        if (locked) {
            g.fill(col(), genderY(), genderX(2) + BW, (showBody() ? bodyY() : genderY()) + BH, DIM);
            g.drawString(this.font, "The server keeps your choice.", col(), below, GREY, false);
        } else if (feminine()) {
            g.drawString(this.font, "Shape it on the Shape tab.", col(), below, GREY, false);
        }
        if (DateALiveConfig.genderRules().spiritsAreGirls()) g.drawString(this.font, "A Spirit transformed is a girl.", col(), footY() - 14, DARK, false);
    }

    void sliders(GuiGraphics g, int mouseX, int mouseY) {
        for (int i = 0; i < BodyShape.COUNT; i++) {
            int sx = sliderX(i), sy = sliderY(i), sw = sliderW();
            boolean over = dragging == i || inside(mouseX, mouseY, sx, sy, sw, SH);
            g.fill(sx, sy, sx + sw, sy + SH, over ? OVER : BUTTON);
            int filled = Math.round(shape.get(i) / 100f * sw);
            g.fill(sx, sy, sx + filled, sy + SH, over ? FILL_OVER : FILL);
            g.fill(sx + Math.min(sw - 2, filled), sy, sx + Math.min(sw - 2, filled) + 2, sy + SH, PINK);
            g.drawCenteredString(this.font, BodyShape.label(i, shape.get(i)), sx + sw / 2, sy + 4, WHITE);
        }
        button(g, "Reset", col(), resetY(), BW, false, mouseX, mouseY);
        if (FgmBridge.loaded()) {
            g.drawString(this.font, "With the Female Gender Mod, it", col(), resetY() + BH + 6, GREY, false);
            g.drawString(this.font, "draws you; this is for players", col(), resetY() + BH + 15, GREY, false);
            g.drawString(this.font, "without it, and for dresses.", col(), resetY() + BH + 24, GREY, false);
        }
    }

    void tab(GuiGraphics g, String label, int i, boolean enabled, int mouseX, int mouseY) {
        int tx = tabX(i), ty = tabY();
        g.fill(tx, ty, tx + TAB_W, ty + TAB_H, page == i ? PICKED : enabled && inside(mouseX, mouseY, tx, ty, TAB_W, TAB_H) ? OVER : BUTTON);
        g.drawCenteredString(this.font, label, tx + TAB_W / 2, ty + 2, enabled ? WHITE : DARK);
    }

    void button(GuiGraphics g, String label, int x, int y, int w, boolean picked, int mouseX, int mouseY) {
        g.fill(x, y, x + w, y + BH, picked ? PICKED : inside(mouseX, mouseY, x, y, w, BH) ? OVER : BUTTON);
        g.drawCenteredString(this.font, label, x + w / 2, y + 4, WHITE);
    }

    // ================================================================================================================ input
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        if (inside(mx, my, tabX(0), tabY(), TAB_W, TAB_H)) {
            page = YOU;
            return true;
        }
        if (inside(mx, my, tabX(1), tabY(), TAB_W, TAB_H)) {
            if (feminine()) page = SHAPE;
            return true;
        }
        if (page == YOU && !locked()) {
            for (int i = 0; i < 3; i++) {
                if (inside(mx, my, genderX(i), genderY(), BW, BH)) {
                    gender = GENDERS[i];
                    if (!"other".equals(gender)) body = PlayerGender.body(gender, body);
                    BodyRender.preview = previewNow();
                    return true;
                }
            }
            if (showBody()) {
                for (int i = 0; i < 2; i++) {
                    if (inside(mx, my, bodyX(i), bodyY(), BW + 22, BH)) {
                        body = BODIES[i];
                        BodyRender.preview = previewNow();
                        return true;
                    }
                }
            }
        }
        if (page == SHAPE) {
            for (int i = 0; i < BodyShape.COUNT; i++) {
                if (inside(mx, my, sliderX(i), sliderY(i), sliderW(), SH)) {
                    dragging = i;
                    slide(mx);
                    return true;
                }
            }
            if (inside(mx, my, col(), resetY(), BW, BH)) {
                shape = BodyShape.Shape.DEFAULT;
                BodyRender.preview = previewNow();
                return true;
            }
        }
        if (inside(mx, my, doneX(), footY(), BW, BH) && gender != null) {
            PacketDistributor.sendToServer(new SetGenderPayload(gender, PlayerGender.body(gender, body), shape.size(), shape.rest()));
            this.onClose();
            return true;
        }
        if (inside(mx, my, laterX(), footY(), BW, BH)) {
            this.onClose();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    /** The slider being dragged follows the mouse (0 at its left end, 100 at its right). */
    void slide(double mx) {
        if (dragging < 0) return;
        int v = Math.round((float) ((mx - sliderX(dragging)) / Math.max(1, sliderW() - 1) * 100));
        shape = shape.with(dragging, v);
        BodyRender.preview = previewNow();
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging >= 0) {
            slide(mx);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = -1;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() {
        BodyRender.preview = null;                                      // your model is yours again
        super.removed();
    }
}
