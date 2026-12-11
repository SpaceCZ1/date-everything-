package datealive;

/**
 * Where everything on the quick wheel goes, for a screen of a given size: the hub in the middle (Transform, Journal, Spirit
 * Tree, Astral Dress: what used to have keys of their own; Invert, docs/42), the skills around it, the hints above and below, and what the
 * mouse is pointing at. Plain Java (no Minecraft), so it can be tested at every screen size.
 */
public final class WheelLayout {
    /** The hub's buttons, top to bottom. */
    public enum Hub {
        TRANSFORM, JOURNAL, TREE, DRESS, INVERT;

        public static final Hub[] ALL = values();
    }

    public static final int HUB_W = 78, HUB_H = 14, HUB_GAP = 3;
    public static final int ITEMS_PER_PAGE = 8;
    /** Space kept between a skill's name and the hub. */
    static final int CLEAR = 4;

    public final int width, height, cx, cy, radius;

    public WheelLayout(int width, int height) {
        this.width = width;
        this.height = height;
        this.cx = width / 2;
        this.cy = height / 2;
        this.radius = Math.max(64, Math.min(120, height / 2 - 34));
    }

    // ================================================================================================================ the hub
    public int hubHeight() {
        return Hub.ALL.length * HUB_H + (Hub.ALL.length - 1) * HUB_GAP;
    }

    public int hubX() {
        return cx - HUB_W / 2;
    }

    public int hubY(int i) {
        return cy - hubHeight() / 2 + i * (HUB_H + HUB_GAP);
    }

    /** The hub button under the mouse, or null. */
    public Hub hubAt(int mx, int my) {
        if (mx < hubX() || mx >= hubX() + HUB_W) return null;
        for (int i = 0; i < Hub.ALL.length; i++) if (my >= hubY(i) && my < hubY(i) + HUB_H) return Hub.ALL[i];
        return null;
    }

    /** How far from the middle the hub reaches: inside it, the mouse picks no skill. */
    public double reach() {
        return Math.hypot(HUB_W / 2.0, hubHeight() / 2.0) + 2;
    }

    // ================================================================================================================ the ring
    /** The skill (0..n-1) the mouse points at: the slice of the ring towards it, or -1 when it's over the hub. */
    public int ringAt(int mx, int my, int n) {
        if (n <= 0 || Math.hypot(mx - cx, my - cy) < reach()) return -1;
        double angle = Math.toDegrees(Math.atan2(my - cy, mx - cx));
        if (angle < 0) angle += 360;
        double slice = 360.0 / n;
        return (int) (((angle + slice / 2.0) % 360.0) / slice);
    }

    /** The widest a skill's name may be (longer ones are shortened), so it fits beside the hub. */
    public int labelMax() {
        return Math.max(40, Math.min(150, width / 2 - HUB_W / 2 - CLEAR - 2));
    }

    /**
     * Where skill i of n has its name (left edge, top): centred on the ring, but a name on the right half never reaches past
     * the middle and one on the left never past it from the other side (so two long names can't cross), one level with the
     * hub is pushed out beside it, and all of them stay on the screen.
     */
    public int[] label(int i, int n, int textWidth) {
        double a = Math.toRadians(i * 360.0 / n);
        double px = cx + Math.cos(a) * radius, py = cy + Math.sin(a) * radius;
        int x = (int) Math.round(px - textWidth / 2.0);
        int y = (int) Math.round(py) - 4;
        int top = cy - hubHeight() / 2, bottom = cy + hubHeight() / 2;
        boolean besideHub = y + 9 > top - CLEAR && y < bottom + CLEAR;
        boolean right = px > cx + 0.5, left = px < cx - 0.5;
        if (right) x = Math.max(x, cx + (besideHub ? HUB_W / 2 + CLEAR : CLEAR / 2));
        if (left) x = Math.min(x, cx - (besideHub ? HUB_W / 2 + CLEAR : CLEAR / 2) - textWidth);
        x = Math.max(2, Math.min(width - 2 - textWidth, x));
        return new int[]{x, y};
    }

    /** The line above the ring (pages) and below it (what the clicks do). */
    public int topHintY() {
        return Math.max(2, cy - radius - 20);
    }

    public int bottomHintY() {
        return Math.min(height - 10, cy + radius + 14);
    }

    /** Where the "no skills yet" line goes, under the hub. */
    public int emptyY() {
        return cy + hubHeight() / 2 + 8;
    }
}
