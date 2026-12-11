package datealive;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The settings screen (docs/40), opened with /datealive settings. Three tabs:
 * <ul>
 *   <li><b>Difficulty:</b> the four presets, and each category's share and its own adjustment.</li>
 *   <li><b>Other mods:</b> what the server found (power scaling, Tensura, each player's power) and the [compat] and [tensura]
 *       settings.</li>
 *   <li><b>All settings:</b> every server setting by section, with a search box.</li>
 * </ul>
 * A switch is clicked to flip, a choice clicked to go to the next one, anything else edited in place (Enter to save, Escape
 * to cancel); ↺ puts a setting back to its default. Hovering a setting shows its comment, default and range. Changes go to the
 * server (SettingsService), which checks them; only operators (and a single-player host) can change anything.
 *
 * <p>Drawn with fills and text, like the mod's other windows. Client only.
 */
public class SettingsScreen extends net.minecraft.client.gui.screens.Screen {
    static final int W = 380, H = 216, ROW = 14, TOP = 30;
    static final int PANEL = 0xF00E1622, EDGE = 0xFF2FC4D8, PANE = 0xFF121D2B, TEXT = 0xFFDCE6F0, DIM = 0xFF8A9AAC, GOLD = 0xFFF0C060,
            GOOD = 0xFF7CE08A, BAD = 0xFFFF7070, CHANGED = 0xFFFFD27A, OVER = 0xFF1F4C5C, BUTTON = 0xFF16303C;
    static final float MIN_SCALE = 0.7F;

    enum Tab { DIFFICULTY("Difficulty"), MODS("Other mods"), ALL("All settings");
        final String label;
        Tab(String l) { label = l; }
    }

    /** Something to click: where, and what it does. */
    record ButtonAt(int x, int y, int w, int h, Runnable action) {}

    /** A setting's row on screen (for hover and clicks). */
    record RowAt(int x, int y, int w, ConfigEdit.Setting setting) {}

    final boolean canEdit;
    final List<String> status;
    Tab tab = Tab.DIFFICULTY;
    String section = "difficulty";
    int scroll, sectionScroll;
    int left, top;
    EditBox search, edit;
    /** The setting being edited in place, or null. */
    ConfigEdit.Setting editing;
    String message = "";
    /** Scroll the section list to the open section (when the tab opens), once. */
    boolean reveal = true;
    int messageColor = DIM;
    final List<ButtonAt> buttons = new ArrayList<>();
    final List<RowAt> rows = new ArrayList<>();

    public SettingsScreen(boolean canEdit, List<String> status) {
        super(Component.literal("Date A Live settings"));
        this.canEdit = canEdit;
        this.status = List.copyOf(status);
        this.message = canEdit ? "Changes are saved to datealive-server.toml and reach every player at once."
                : "Only operators can change settings: you can look.";
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        String was = search == null ? "" : search.getValue();
        search = new EditBox(font, left + 10, top + TOP, 118, 12, Component.literal("Search"));
        search.setHint(Component.literal("Search…"));
        search.setMaxLength(48);
        search.setValue(was);
        search.setResponder(s -> scroll = 0);
        addWidget(search);
        edit = new EditBox(font, -1000, -1000, 100, 12, Component.literal("Value"));
        edit.setMaxLength(SetSettingPayload.VALUE);
        edit.visible = false;
        addWidget(edit);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ================================================================================================================ drawing
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        buttons.clear();
        rows.clear();
        g.fill(left, top, left + W, top + H, PANEL);
        g.renderOutline(left, top, W, H, EDGE);
        g.drawString(font, Component.literal("RATATOSKR").withStyle(s -> s.withBold(true)), left + 10, top + 8, EDGE, false);
        g.drawString(font, "settings", left + 10 + font.width("RATATOSKR") + 8, top + 8, DIM, false);
        int x = left + W - 10;
        for (int i = Tab.values().length - 1; i >= 0; i--) {
            Tab t = Tab.values()[i];
            x = tabButton(g, mx, my, x, t) - 4;
        }
        search.visible = tab == Tab.ALL;
        switch (tab) {
            case DIFFICULTY -> difficulty(g, mx, my);
            case MODS -> mods(g, mx, my);
            case ALL -> all(g, mx, my);
        }
        fitted(g, message, false, left + 10, top + H - 14, W - 20, messageColor);
        // its two boxes by hand, not super.render: in 1.21 that draws the blurred background again, over the window
        search.render(g, mx, my, pt);
        edit.render(g, mx, my, pt);
        tooltips(g, mx, my);
    }

    int tabButton(GuiGraphics g, int mx, int my, int right, Tab t) {
        int w = font.width(t.label) + 10, x = right - w, y = top + 5;
        boolean over = mx >= x && mx < right && my >= y && my < y + 14, on = tab == t;
        g.fill(x, y, right, y + 14, on ? 0xFF2A6474 : over ? OVER : BUTTON);
        g.drawString(font, t.label, x + 5, y + 3, on ? 0xFFFFFFFF : TEXT, false);
        buttons.add(new ButtonAt(x, y, w, 14, () -> {
            tab = t;
            scroll = 0;
            reveal = true;
            stopEditing();
        }));
        return x;
    }

    /** A button with a label; returns its right edge. */
    int button(GuiGraphics g, int mx, int my, int x, int y, String label, boolean on, Runnable action) {
        int w = font.width(label) + 10;
        boolean over = mx >= x && mx < x + w && my >= y && my < y + 14;
        g.fill(x, y, x + w, y + 14, on ? 0xFF2A6474 : over ? OVER : BUTTON);
        g.drawString(font, label, x + 5, y + 3, on ? GOLD : TEXT, false);
        if (action != null) buttons.add(new ButtonAt(x, y, w, 14, action));
        return x + w;
    }

    void difficulty(GuiGraphics g, int mx, int my) {
        Difficulty.Rules r = DateALiveConfig.difficultyRules();
        int x = left + 10, y = top + TOP;
        g.drawString(font, Component.literal("Preset").withStyle(s -> s.withBold(true)), x, y + 3, GOLD, false);
        x += 50;
        for (Difficulty.Preset p : Difficulty.Preset.values()) {
            final Difficulty.Preset pick = p;
            x = button(g, mx, my, x, y, p.label(), r.preset() == p, canEdit ? () -> send("difficulty.preset", pick.name(), false) : null) + 4;
        }
        y += 22;
        int cName = left + 10, cPreset = left + 170, cAdjust = left + 236, cResult = left + 318;
        g.drawString(font, "Category", cName, y, DIM, false);
        g.drawString(font, "Preset", cPreset, y, DIM, false);
        g.drawString(font, "Your adjustment", cAdjust - 8, y, DIM, false);
        g.drawString(font, "In the end", cResult, y, DIM, false);
        y += 12;
        for (Difficulty.Category c : Difficulty.Category.values()) {
            ConfigEdit.Setting s = SettingsIndex.find("difficulty." + c.key);
            boolean over = mx >= left + 8 && mx < left + W - 8 && my >= y - 2 && my < y + ROW - 2;
            if (over) g.fill(left + 8, y - 2, left + W - 8, y + ROW - 2, 0x22FFFFFF);
            fitted(g, c.label, false, cName, y + 1, 150, TEXT);
            g.drawString(font, c.percent(r.preset()) + "%", cPreset, y + 1, TEXT, false);
            if (s != null) {
                value(g, mx, my, s, cAdjust, y, 60);
                rows.add(new RowAt(left + 8, y - 2, W - 16, s));
            }
            int end = Difficulty.percent(r, c);
            g.drawString(font, end + "%", cResult, y + 1, end == 100 ? TEXT : end > 100 == harder(c) ? BAD : GOOD, false);
            y += ROW;
        }
        g.drawString(font, Difficulty.neutral(r) ? "Nothing is changed: every other setting works as it says." : "Every other setting stays as it is; these shares apply on top.",
                left + 10, y + 4, DIM, false);
    }

    /** Whether more of this makes the game harder. */
    static boolean harder(Difficulty.Category c) {
        return c != Difficulty.Category.AFFECTION && c != Difficulty.Category.EXPERIENCE;
    }

    void mods(GuiGraphics g, int mx, int my) {
        int x = left + 10, y = top + TOP, half = (W - 30) / 2;
        g.drawString(font, Component.literal("What the server found").withStyle(s -> s.withBold(true)), x, y, GOLD, false);
        int ly = y + 12;
        for (String line : status) {
            for (FormattedCharSequence l : font.split(Component.literal(line), half)) {
                if (ly > top + H - 30) break;
                g.drawString(font, l, x, ly, line.startsWith("  ") ? DIM : TEXT, false);
                ly += 10;
            }
        }
        int rx = left + 20 + half;
        g.drawString(font, Component.literal("Settings").withStyle(s -> s.withBold(true)), rx, y, GOLD, false);
        List<ConfigEdit.Setting> list = new ArrayList<>(SettingsIndex.section("compat"));
        list.addAll(SettingsIndex.section("tensura"));
        settingRows(g, mx, my, list, rx, y + 12, half);
    }

    void all(GuiGraphics g, int mx, int my) {
        int x = left + 10, y = top + TOP + 16;
        boolean searching = search.getValue().trim().length() >= 2;
        List<String> sections = ConfigEdit.sections(SettingsIndex.all());
        int shown = (top + H - 22 - y) / 11;
        if (reveal) {                                            // the open section in view (it's often near the end: difficulty)
            int at = sections.indexOf(section);
            if (at >= 0 && (at < sectionScroll || at >= sectionScroll + shown)) sectionScroll = at - shown / 2;
            reveal = false;
        }
        sectionScroll = Math.max(0, Math.min(sectionScroll, Math.max(0, sections.size() - shown)));
        for (int i = sectionScroll; i < sections.size() && i < sectionScroll + shown; i++) {
            String s = sections.get(i);
            boolean on = !searching && s.equals(section), over = mx >= x && mx < x + 118 && my >= y && my < y + 11;
            if (on || over) g.fill(x - 2, y - 1, x + 118, y + 10, on ? 0xFF2A6474 : OVER);
            fitted(g, ConfigEdit.label(s), false, x, y + 1, 112, on ? GOLD : TEXT);
            buttons.add(new ButtonAt(x - 2, y - 1, 120, 11, () -> {
                section = s;
                scroll = 0;
                search.setValue("");
                stopEditing();
            }));
            y += 11;
        }
        int rx = left + 140, rw = W - 150;
        List<ConfigEdit.Setting> list = searching ? ConfigEdit.search(SettingsIndex.all(), search.getValue(), SettingsClient::label) : SettingsIndex.section(section);
        g.drawString(font, Component.literal(searching ? list.size() + " found" : ConfigEdit.label(section)).withStyle(s -> s.withBold(true)), rx, top + TOP, GOLD, false);
        settingRows(g, mx, my, list, rx, top + TOP + 14, rw);
    }

    /** Settings as rows, scrolled: its name on the left, its value on the right. */
    void settingRows(GuiGraphics g, int mx, int my, List<ConfigEdit.Setting> list, int x, int y, int w) {
        int shown = Math.max(1, (top + H - 24 - y) / ROW);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, list.size() - shown)));
        int valueW = Math.max(56, w / 3);                       // the name gets the room: values are short (the box scrolls)
        for (int i = scroll; i < list.size() && i < scroll + shown; i++) {
            ConfigEdit.Setting s = list.get(i);
            boolean over = mx >= x - 2 && mx < x + w && my >= y - 2 && my < y + ROW - 2;
            if (over) g.fill(x - 2, y - 2, x + w, y + ROW - 2, 0x22FFFFFF);
            boolean changed = !ConfigEdit.same(SettingsIndex.current(s.path()), s.defaultValue());
            String name = tab == Tab.ALL && search.getValue().trim().length() >= 2 ? ConfigEdit.label(s.section()) + " › " + SettingsClient.label(s) : SettingsClient.label(s);
            fitted(g, name, false, x, y + 1, w - valueW - 18, changed ? CHANGED : TEXT);
            value(g, mx, my, s, x + w - valueW - 14, y, valueW);
            rows.add(new RowAt(x - 2, y - 2, w + 2, s));
            y += ROW;
        }
        if (list.size() > shown) g.drawString(font, (scroll + 1) + "–" + Math.min(list.size(), scroll + shown) + " of " + list.size() + "  (scroll)",
                x, top + H - 24, DIM, false);
    }

    /** A setting's value: click a switch to flip it, a choice for the next one, anything else to type; ↺ for the default. */
    void value(GuiGraphics g, int mx, int my, ConfigEdit.Setting s, int x, int y, int w) {
        Object v = SettingsIndex.current(s.path());
        boolean isDefault = ConfigEdit.same(v, s.defaultValue());
        if (editing != null && editing.path().equals(s.path())) {
            edit.setX(x);
            edit.setY(y - 1);
            edit.setWidth(w);
            edit.visible = true;
        } else {
            boolean over = canEdit && mx >= x && mx < x + w && my >= y - 1 && my < y + 11;
            g.fill(x, y - 1, x + w, y + 11, over ? OVER : 0xFF0A121C);
            String shown = ConfigEdit.show(v);
            int color = s.kind() == ConfigEdit.Kind.BOOLEAN ? (Boolean.TRUE.equals(v) ? GOOD : BAD) : isDefault ? TEXT : CHANGED;
            fitted(g, shown, false, x + 3, y + 1, w - 6, color);
            if (canEdit) buttons.add(new ButtonAt(x, y - 1, w, 12, () -> click(s)));
        }
        if (canEdit && !isDefault) {
            int rx = x + w + 3;
            boolean over = mx >= rx && mx < rx + 10 && my >= y - 1 && my < y + 11;
            g.drawString(font, "↺", rx + 1, y + 1, over ? GOLD : DIM, false);
            buttons.add(new ButtonAt(rx, y - 1, 10, 12, () -> send(s.path(), "", true)));
        }
    }

    /** Clicking a value: flip a switch, next choice, or edit in place. */
    void click(ConfigEdit.Setting s) {
        Object v = SettingsIndex.current(s.path());
        switch (s.kind()) {
            case BOOLEAN -> send(s.path(), Boolean.TRUE.equals(v) ? "false" : "true", false);
            case ENUM -> {
                int i = v instanceof Enum<?> e ? s.choices().indexOf(e.name()) : -1;
                send(s.path(), s.choices().get((i + 1) % s.choices().size()), false);
            }
            default -> {
                editing = s;
                edit.setValue(ConfigEdit.edit(v));
                edit.visible = true;
                setFocused(edit);
            }
        }
    }

    void stopEditing() {
        editing = null;
        edit.visible = false;
        edit.setX(-1000);
        edit.setY(-1000);
        if (getFocused() == edit) setFocused(null);
    }

    /** Asks the server to change a setting (it checks; the answer comes back as a SettingChangedPayload). */
    void send(String path, String value, boolean reset) {
        if (!canEdit) return;
        ConfigEdit.Setting s = SettingsIndex.find(path);
        if (s != null && !reset) {
            ConfigEdit.Result r = ConfigEdit.parse(s, value);
            if (!r.ok()) {
                say(SettingsClient.label(s) + ": " + r.error() + ".", BAD);
                return;
            }
        }
        SettingsClient.send(path, value, reset);
        stopEditing();
    }

    void say(String m, int color) {
        message = m;
        messageColor = color;
    }

    /** The server's answer: a change (anyone's), or why hers couldn't be made. */
    void changed(SettingChangedPayload p) {
        if (p.failed()) {
            say(p.error(), BAD);
            return;
        }
        ConfigEdit.Setting s = SettingsIndex.find(p.path());
        String name = s == null ? p.path() : SettingsClient.label(s);
        say(p.by() + " set " + name + " to " + (s == null ? p.value() : ConfigEdit.show(SettingsIndex.current(p.path()))) + ".", GOOD);
    }

    void tooltips(GuiGraphics g, int mx, int my) {
        for (RowAt r : rows) {
            if (mx < r.x() || mx >= r.x() + r.w() || my < r.y() || my >= r.y() + ROW) continue;
            ConfigEdit.Setting s = r.setting();
            List<FormattedCharSequence> tip = new ArrayList<>(font.split(Component.literal(SettingsClient.label(s)).withStyle(st -> st.withColor(GOLD)), 220));
            for (String line : s.comment().split("\n"))
                if (!line.isBlank()) tip.addAll(font.split(Component.literal(line.trim()), 220));
            String more = "Default: " + ConfigEdit.show(s.defaultValue());
            if (s.min() != null && s.max() != null && s.max() < 1e15)
                more += ". Range: " + ConfigEdit.show(s.kind() == ConfigEdit.Kind.DOUBLE ? s.min() : (Object) s.min().longValue()) + " to "
                        + ConfigEdit.show(s.kind() == ConfigEdit.Kind.DOUBLE ? s.max() : (Object) s.max().longValue());
            if (!s.choices().isEmpty()) more += ". Choices: " + String.join(", ", s.choices());
            tip.addAll(font.split(Component.literal(more + ".").withStyle(st -> st.withColor(DIM)), 220));
            tip.addAll(font.split(Component.literal(s.path()).withStyle(st -> st.withColor(DIM)), 220));
            g.renderTooltip(font, tip, mx, my);
            return;
        }
    }

    /** Text in at most {@code width} pixels: smaller (down to 70%) if it's too wide, and cut if even that isn't enough. */
    void fitted(GuiGraphics g, String text, boolean bold, int x, int y, int width, int color) {
        Component c = bold ? Component.literal(text).withStyle(s -> s.withBold(true)) : Component.literal(text);
        int w = font.width(c);
        if (w <= width) {
            g.drawString(font, c, x, y, color, false);
            return;
        }
        float scale = Math.max(MIN_SCALE, width / (float) w);
        if (w * scale > width) {
            String cut = font.plainSubstrByWidth(text, (int) (width / scale) - font.width("…")) + "…";
            c = bold ? Component.literal(cut).withStyle(s -> s.withBold(true)) : Component.literal(cut);
        }
        g.pose().pushPose();
        g.pose().translate(x, y + (1 - scale) * 4, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, c, 0, 0, color, false);
        g.pose().popPose();
    }

    // ================================================================================================================ input
    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        if (editing != null && !(mx >= edit.getX() && mx < edit.getX() + edit.getWidth() && my >= edit.getY() && my < edit.getY() + edit.getHeight())) stopEditing();
        for (ButtonAt bt : List.copyOf(buttons))
            if (mx >= bt.x() && mx < bt.x() + bt.w() && my >= bt.y() && my < bt.y() + bt.h()) {
                bt.action().run();
                return true;
            }
        return super.mouseClicked(mx, my, b);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (editing != null) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                send(editing.path(), edit.getValue(), false);
                return true;
            }
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                stopEditing();
                return true;
            }
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int by = sy > 0 ? -1 : 1;
        if (tab == Tab.ALL && mx < left + 132) sectionScroll = Math.max(0, sectionScroll + 3 * by);
        else scroll = Math.max(0, scroll + by);
        stopEditing();
        return true;
    }
}
