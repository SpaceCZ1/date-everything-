package datealive;

import java.util.ArrayList;
import java.util.List;

/**
 * The natural chest shape (docs/44), in plain Java: eight sliders, a smooth curved surface for each side (fuller below than
 * above, joined smoothly to the chest), drawn from a texture by projection (the player's skin, the jacket layer, an armor
 * texture or an Astral Dress's), its motion (jiggle physics: a spring each way, down, sideways and out), and gravity (how it
 * settles standing, crouching, swimming or lying down). BodyRender does the Minecraft side.
 *
 * <p>Units are model pixels (a player is 32 tall), in the body's own space: +x to the player's left as the game's models
 * have it, +y down, -z forward. The torso's front is at z = -2.
 */
public final class BodyShape {
    private BodyShape() {}

    // =================================================================================================================
    // THE SLIDERS
    // =================================================================================================================

    public static final String[] NAMES = {"Size", "Separation", "Height", "Depth", "Rotation", "Bounce", "Floppiness", "Firmness"};
    public static final int COUNT = NAMES.length, MIN = 0, MAX = 100;

    /** Each slider 0..100. Size is kept on its own (the round-40 attachment); the other seven travel as one string. */
    public record Shape(int size, int separation, int height, int depth, int rotation, int bounce, int floppiness, int firmness) {
        public static final Shape DEFAULT = new Shape(50, 30, 50, 50, 35, 50, 50, 50);

        public int get(int i) {
            return switch (i) {
                case 0 -> size; case 1 -> separation; case 2 -> height; case 3 -> depth;
                case 4 -> rotation; case 5 -> bounce; case 6 -> floppiness; case 7 -> firmness;
                default -> throw new IllegalArgumentException("no slider " + i);
            };
        }

        public Shape with(int i, int v) {
            int[] a = values();
            a[i] = clamp(v);
            return of(a);
        }

        int[] values() {
            int[] a = new int[COUNT];
            for (int i = 0; i < COUNT; i++) a[i] = get(i);
            return a;
        }

        /** The seven after size, as the attachment keeps them: "30,50,50,35,50,50,50". */
        public String rest() {
            StringBuilder b = new StringBuilder();
            for (int i = 1; i < COUNT; i++) b.append(i > 1 ? "," : "").append(get(i));
            return b.toString();
        }

        static Shape of(int[] a) {
            return new Shape(clamp(a[0]), clamp(a[1]), clamp(a[2]), clamp(a[3]), clamp(a[4]), clamp(a[5]), clamp(a[6]), clamp(a[7]));
        }
    }

    public static int clamp(int v) {
        return Math.max(MIN, Math.min(MAX, v));
    }

    /** The shape from the size and the other seven (anything missing or unreadable: its default; everything clamped). */
    public static Shape shape(int size, String rest) {
        int[] a = Shape.DEFAULT.values();
        a[0] = size;
        if (rest != null && !rest.isBlank()) {
            String[] parts = rest.split(",", -1);
            for (int i = 0; i < parts.length && i + 1 < COUNT; i++) {
                try {
                    a[i + 1] = Integer.parseInt(parts[i].trim());
                } catch (NumberFormatException e) {
                    // that one keeps its default
                }
            }
        }
        return Shape.of(a);
    }

    /** What a slider shows: "Size: 50", "Height: +10", "Rotation: 11°". */
    public static String label(int i, int v) {
        return NAMES[i] + ": " + switch (i) {
            case 2 -> (v > 50 ? "+" : "") + (v - 50);
            case 4 -> Math.round(v * MAX_TILT / 100f) + "°";
            default -> String.valueOf(v);
        };
    }

    // =================================================================================================================
    // WHAT IT'S DRAWN FROM
    // =================================================================================================================

    /**
     * A texture laid flat over the chest: the rectangle (x0..x1, y0..y1, pixels) shows u0..u1, v0..v1 (texels) of a texW x texH
     * texture; the surface it's drawn on is at zFront.
     */
    public record Projection(float x0, float x1, float y0, float y1, float u0, float v0, float u1, float v1, float texW, float texH, float zFront) {
        /** u (0..1) where x is, kept inside the rectangle's texels. */
        public float u(float x) {
            float t = Math.max(0, Math.min(1, (x - x0) / (x1 - x0)));
            return (u0 + t * (u1 - u0)) / texW;
        }

        public float v(float y) {
            float t = Math.max(0, Math.min(1, (y - y0) / (y1 - y0)));
            return (v0 + t * (v1 - v0)) / texH;
        }
    }

    /** The skin's torso front (8x12 at 20,20 of a 64x64 skin), the jacket's over it (16 lower, a quarter pixel out). */
    public static final Projection SKIN = new Projection(-4, 4, 0, 12, 20, 20, 28, 32, 64, 64, -2);
    public static final Projection JACKET = new Projection(-4.25f, 4.25f, -0.25f, 12.25f, 20, 36, 28, 48, 64, 64, -2.25f);
    /** A chestplate's armor texture (64x32: the body's front at 20,20, drawn a pixel out from the body all round). */
    public static final Projection ARMOR = new Projection(-5, 5, -1, 13, 20, 20, 28, 32, 64, 32, -3);

    /** How far each surface is grown beyond the skin's own shape (so the jacket, armor and dresses go over it). */
    public static float inflate(Projection p) {
        return p == SKIN ? 0 : p == JACKET ? 0.25f : p == ARMOR ? 0.6f : 0.35f;
    }

    // =================================================================================================================
    // THE SHAPE
    // =================================================================================================================

    public static final int GRID = 10;
    public static final float MAX_TILT = 30, MAX_SPLAY = 14, RIM = 0.02f;

    /** Gravity's hold on it: how far it droops (pixels), how much it stands out (a factor), how far apart it spreads. */
    public record Pull(float droop, float stand, float spread) {
        public static final Pull NONE = new Pull(0, 1, 0);
    }

    /** One side's measurements (pixels, degrees): width, height, top, how far it stands out at most, its angle, its centre. */
    public record Side(float width, float height, float top, float depth, float tilt, float centre) {}

    /** The two sides' measurements from the sliders and gravity: left (-x) first. */
    public static Side[] sides(Shape s, Pull g) {
        float z = s.size() / 100f;
        float w = 3.6f + 0.5f * z;
        float gap = s.separation() / 100f * 2.4f + g.spread();
        if (2 * w + gap > 9.2f) w = (9.2f - gap) / 2;                      // never wider than the chest and a bit
        float h = 3.4f + 1.8f * z;
        float top = 1.3f + (50 - s.height()) / 50f * 1.2f;
        float d = (0.5f + 2.9f * z) * (0.6f + 0.8f * s.depth() / 100f) * g.stand();
        float tilt = s.rotation() * MAX_TILT / 100f;
        float c = w / 2 + gap / 2;
        return new Side[]{new Side(w, h, top, d, tilt, -c), new Side(w, h, top, d, tilt, c)};
    }

    /**
     * How far out the surface stands (0 at its edge, 1 at the fullest), across (a: -1..1) and down (t: 0 top .. 1 bottom): an
     * egg shape, fullest below the middle (lower still as it droops), round underneath, with a gentler slope above where it
     * meets the chest.
     */
    public static float profile(float a, float t, float peak) {
        float b = t < peak ? (t - peak) / peak : (t - peak) / (1 - peak);
        float e = Math.max(0, 1 - a * a - b * b);
        return (float) Math.pow(e, t < peak ? 0.85 : 0.5);
    }

    /** Where the fullest part is (0..1 down): a little below the middle, lower as it droops. */
    public static float peak(Pull g) {
        return 0.55f + 0.2f * Math.max(0, Math.min(1, g.droop()));
    }

    /** One corner: where (pixels), its place on the texture (0..1), and which way it faces (smooth across the surface). */
    public record Vert(float x, float y, float z, float u, float v, float nx, float ny, float nz) {}

    /** One small face: four corners in the game's own order for a front face (so it faces out the same way). */
    public record Face(Vert[] corners) {}

    /**
     * Both sides' surfaces: GRID x GRID faces each. Their edges sit just inside the surface they're on (so no seam shows), the
     * texture is laid flat from the front (so the shirt carries on over them), and they move with the motion and gravity:
     * the further out a point is, the more it moves, so the edges stay put.
     */
    public static List<Face> mesh(Shape s, Projection p, Motion m, Pull g) {
        float inf = inflate(p);
        float peak = peak(g);
        List<Face> out = new ArrayList<>(2 * GRID * GRID);
        for (Side side : sides(s, g)) {
            float w = side.width() + 2 * inf, h = side.height() + 2 * inf, top = side.top() - inf, cx = side.centre();
            float tilt = (float) Math.toRadians(side.tilt());
            float splay = (float) Math.toRadians(s.separation() / 100f * MAX_SPLAY) * Math.signum(cx);   // apart, each points a little outward
            float[][][] pts = new float[GRID + 1][GRID + 1][];
            for (int i = 0; i <= GRID; i++) {
                for (int j = 0; j <= GRID; j++) {
                    float a = i / (float) GRID * 2 - 1, t = j / (float) GRID;
                    float f = profile(a, t, peak);
                    float bx = cx + a * w / 2, by = top + t * h;                // where it sits on the body (and its texture)
                    float d = side.depth() * f * (1 - 0.05f * m.down()) + m.out() * f * 0.5f;
                    float x = bx + (m.side() + (bx - cx) * 0.03f * m.down()) * f;
                    float y = by + (m.down() + g.droop()) * f;
                    // out along the angle: up and out with the slider (the edges stay on the body)
                    float dy = (float) -Math.sin(tilt) * d, dz = (float) -Math.cos(tilt) * d;
                    float dx = (float) Math.sin(splay) * -dz;
                    dz *= (float) Math.cos(splay);
                    pts[i][j] = new float[]{x + dx, y + dy, p.zFront() + RIM + dz, p.u(bx), p.v(by)};
                }
            }
            for (int i = 0; i < GRID; i++) {
                for (int j = 0; j < GRID; j++) {
                    out.add(new Face(new Vert[]{vert(pts, i + 1, j), vert(pts, i, j), vert(pts, i, j + 1), vert(pts, i + 1, j + 1)}));
                }
            }
        }
        return out;
    }

    /** A corner with its normal from its neighbours: across (+x) then down (+y) turns into the body, so outward is the other way
     *  (at its round underside that's down, at its top edge up). */
    static Vert vert(float[][][] pts, int i, int j) {
        float[] p = pts[i][j];
        float[] l = pts[Math.max(0, i - 1)][j], r = pts[Math.min(GRID, i + 1)][j], u = pts[i][Math.max(0, j - 1)], d = pts[i][Math.min(GRID, j + 1)];
        float ax = r[0] - l[0], ay = r[1] - l[1], az = r[2] - l[2];
        float bx = d[0] - u[0], by = d[1] - u[1], bz = d[2] - u[2];
        float nx = -(ay * bz - az * by), ny = -(az * bx - ax * bz), nz = -(ax * by - ay * bx);
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-6f) { nx = 0; ny = 0; nz = -1; len = 1; }
        return new Vert(p[0], p[1], p[2], p[3], p[4], nx / len, ny / len, nz / len);
    }

    // =================================================================================================================
    // WHAT'S OVER IT
    // =================================================================================================================

    /** What's on the chest: nothing (the skin's shape), an Astral Dress (its fabric), a chestplate, a rigid suit (no shape). */
    public enum Cover { NONE, DRESS, ARMOR, RIGID }

    /** How freely it moves (0..1): bare 1, a dress a little less, a chestplate less the heavier it is, none at defense 8. */
    public static float freedom(Cover c, int defense) {
        return switch (c) {
            case NONE -> 1f;
            case DRESS -> 0.85f;
            case ARMOR -> Math.max(0, 1 - defense / 8f) * 0.7f;
            case RIGID -> 0f;
        };
    }

    /** What's drawn on her chest: nothing, her skin's shape, a chestplate's or a dress's. */
    public enum Draw { NOTHING, SKIN, ARMOR, DRESS }

    /**
     * chestShape: her own setting; overArmor: the setting for chestplates and dresses; fgm: the Female Gender Mod is installed
     * (it draws the skin's and armor's itself; this mod still does the dresses, which it's told to leave alone).
     */
    public static Draw draw(boolean chestShape, boolean overArmor, boolean fgm, boolean feminine, boolean invisible, Cover cover) {
        if (!chestShape || !feminine || invisible) return Draw.NOTHING;
        return switch (cover) {
            case NONE -> fgm ? Draw.NOTHING : Draw.SKIN;
            case ARMOR -> fgm || !overArmor ? Draw.NOTHING : Draw.ARMOR;
            case DRESS -> overArmor ? Draw.DRESS : Draw.NOTHING;
            case RIGID -> Draw.NOTHING;
        };
    }

    // =================================================================================================================
    // GRAVITY
    // =================================================================================================================

    /**
     * How gravity holds it. pitch: how far the body is tipped forward (radians): 0 standing, about 0.5 crouching, pi/2 face
     * down (swimming, flying), -pi/2 on the back (lying in a bed). A softer and bigger shape gives more; held by armor, less.
     */
    public static Pull pull(double pitch, Shape s, float freedom) {
        float soft = 1 - s.firmness() / 100f * 0.8f;
        float mass = 0.4f + s.size() / 100f;
        float g = soft * mass * (0.2f + 0.8f * Math.max(0, Math.min(1, freedom)));
        float cos = (float) Math.cos(pitch), sin = (float) Math.sin(pitch);
        float droop = Math.max(0, cos) * 0.55f * g;
        float stand = sin >= 0 ? 1 + 0.25f * g * sin : 1 + 0.35f * g * sin;
        float spread = sin < 0 ? -sin * 0.9f * g : 0;
        return new Pull(droop, Math.max(0.4f, stand), spread);
    }

    // =================================================================================================================
    // MOTION
    // =================================================================================================================

    /** Where it's swung to (pixels: down, sideways, out) and how fast. */
    public record Motion(float down, float side, float out, float vDown, float vSide, float vOut) {
        public static final Motion REST = new Motion(0, 0, 0, 0, 0, 0);
    }

    /**
     * What the body did this tick. accelUp: the change in its upward speed (blocks/tick each tick: a jump or a landing push it
     * up, so the shape is pressed down; falling freely, it floats); speed:
     * how fast it's walking (blocks/tick) and walkPhase how far it has walked (the game's walkDist); yawRate: how fast it's
     * turning (degrees/tick); accelForward: the change in its forward speed; hit: it was just hurt; bendRate and twistRate: how
     * fast an animation bends the torso forward and twists it (radians/tick).
     */
    public record Input(double accelUp, double speed, double walkPhase, double yawRate, double accelForward, boolean hit, double bendRate, double twistRate) {
        public static final Input STILL = new Input(0, 0, 0, 0, 0, false, 0, 0);
    }

    public static final float MAX_DOWN = 1.2f, MAX_SIDE = 0.8f, MAX_OUT = 0.7f;

    /**
     * One tick: a spring each way. Bounce scales how hard it's pushed, Firmness how strongly it springs back, Floppiness how
     * long it keeps swinging; a bigger size swings further, and freedom (what's over it) lets it move less, or not at all.
     */
    public static Motion step(Motion m, Input in, Shape s, float freedom) {
        if (freedom <= 0) return Motion.REST;
        float amp = s.bounce() / 50f * (0.6f + s.size() / 100f * 0.8f) * Math.min(1, freedom);
        float k = 0.10f + 0.40f * s.firmness() / 100f;
        float damp = 0.62f + 0.30f * s.floppiness() / 100f;
        double bob = in.speed() * Math.cos(in.walkPhase() * Math.PI * 2) * 3;
        float pushDown = (float) (in.accelUp() * 2.5 + bob + (in.hit() ? 0.9 : 0) + in.bendRate() * 2);
        float pushSide = (float) (-in.yawRate() * 0.03 - in.twistRate() * 3);
        float pushOut = (float) (-in.accelForward() * 8 + (in.hit() ? -0.6 : 0) + in.bendRate() * 4);
        float[] d = spring(m.down(), m.vDown(), pushDown * amp, k, damp, MAX_DOWN);
        float[] x = spring(m.side(), m.vSide(), pushSide * amp, k, damp, MAX_SIDE);
        float[] o = spring(m.out(), m.vOut(), pushOut * amp, k, damp, MAX_OUT);
        Motion next = new Motion(d[0], x[0], o[0], d[1], x[1], o[1]);
        return settled(next) ? Motion.REST : next;
    }

    /** pos, vel after a tick: pulled back by k, pushed, slowed by damp; at a limit it stops and bounces back a little. */
    static float[] spring(float pos, float vel, float push, float k, float damp, float limit) {
        float v = (vel - k * pos + push) * damp;
        float p = pos + v;
        if (p > limit) { p = limit; v = -0.3f * Math.abs(v); }
        if (p < -limit) { p = -limit; v = 0.3f * Math.abs(v); }
        return new float[]{p, v};
    }

    static boolean settled(Motion m) {
        float e = 1e-3f;
        return Math.abs(m.down()) < e && Math.abs(m.side()) < e && Math.abs(m.out()) < e && Math.abs(m.vDown()) < e && Math.abs(m.vSide()) < e && Math.abs(m.vOut()) < e;
    }
}
