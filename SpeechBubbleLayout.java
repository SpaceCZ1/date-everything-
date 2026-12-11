package datealive;

/**
 * The maths behind the speech bubbles (plain Java, so it can be tested): where a point in the world shows up on the screen,
 * how big a bubble is at that distance, and how it fades out.
 */
public final class SpeechBubbleLayout {
    private SpeechBubbleLayout() {}

    public static final double MAX_DISTANCE = 32.0;
    /** Bubbles closer than this are full size; at MAX_DISTANCE they are MIN_SCALE. */
    public static final double FULL_SIZE_DISTANCE = 6.0;
    public static final float MIN_SCALE = 0.6F;
    public static final int FADE_TICKS = 10;

    /**
     * Projects a point onto the screen.
     *
     * @param dx,dy,dz   the point minus the camera position (world axes)
     * @param qx,qy,qz,qw the camera's rotation (Minecraft's Camera.rotation(): camera space looks down -Z, +X is right)
     * @param proj       the projection matrix, column-major (as JOML's Matrix4f.get(float[]) writes it)
     * @param width      screen width (GUI pixels); height: screen height
     * @return {x, y, distance in front of the camera} in GUI pixels, or null when the point is behind the camera
     */
    public static double[] project(double dx, double dy, double dz, float qx, float qy, float qz, float qw, float[] proj, int width, int height) {
        // into camera space: rotate by the inverse (conjugate) of the camera rotation
        double[] v = rotate(dx, dy, dz, -qx, -qy, -qz, qw);
        double x = v[0], y = v[1], z = v[2];
        double cx = proj[0] * x + proj[4] * y + proj[8] * z + proj[12];
        double cy = proj[1] * x + proj[5] * y + proj[9] * z + proj[13];
        double cw = proj[3] * x + proj[7] * y + proj[11] * z + proj[15];
        if (cw <= 0.05) return null;
        double nx = cx / cw, ny = cy / cw;
        return new double[]{(nx + 1.0) * 0.5 * width, (1.0 - ny) * 0.5 * height, -z};
    }

    /** Rotates (x, y, z) by the unit quaternion (qx, qy, qz, qw). */
    static double[] rotate(double x, double y, double z, double qx, double qy, double qz, double qw) {
        // t = 2 * cross(q.xyz, v); v' = v + w * t + cross(q.xyz, t)
        double tx = 2 * (qy * z - qz * y), ty = 2 * (qz * x - qx * z), tz = 2 * (qx * y - qy * x);
        return new double[]{
                x + qw * tx + (qy * tz - qz * ty),
                y + qw * ty + (qz * tx - qx * tz),
                z + qw * tz + (qx * ty - qy * tx)};
    }

    /** Is the bubble's anchor on the screen (with a margin, so a bubble half off the edge still shows)? */
    public static boolean onScreen(double[] p, int width, int height) {
        return p != null && p[0] > -width * 0.25 && p[0] < width * 1.25 && p[1] > -height * 0.25 && p[1] < height * 1.25;
    }

    /** Full size up close, smaller further away. */
    public static float scale(double distance) {
        if (distance <= FULL_SIZE_DISTANCE) return 1.0F;
        double t = Math.min(1.0, (distance - FULL_SIZE_DISTANCE) / (MAX_DISTANCE - FULL_SIZE_DISTANCE));
        return (float) (1.0 - t * (1.0 - MIN_SCALE));
    }

    /** 0-255: the last FADE_TICKS fade out (never fully invisible while it still exists). */
    public static int alpha(int ticksLeft) {
        if (ticksLeft >= FADE_TICKS) return 255;
        return Math.max(40, 255 * Math.max(0, ticksLeft) / FADE_TICKS);
    }

    /** colour with this alpha (0-255) */
    public static int withAlpha(int rgb, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0xFFFFFF);
    }
}
