package datealive;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleFunction;

/**
 * The full-body third-person animations, written out for the Player Animation Library from {@link SpiritWeaponBody} (so there
 * is one set of numbers for everything: change a stance there and the animations change with it). Each is sampled every tick
 * into an animation file in the library's format (the GeckoLib / Bedrock one), which {@code PalFullBodyAnimations} loads when
 * the game starts. Plain Java (no Minecraft), so the tests can read what it makes.
 *
 * <p>Every animation blends in from the pose you were in over its first {@link #BLEND_IN} ticks and back out over its last
 * few, so looking up or down (which the arms follow between swings) doesn't jump.
 */
public final class SpiritWeaponAnimations {
    private SpiritWeaponAnimations() {}

    /** Letting the charged slash go, and casting Halvanhelev. */
    public static final String CHARGED = "charged_release", CAST = "halvanhelev_cast";
    /** The attacks of a combo, in order. */
    static final String[] ATTACKS = {"slash", "reverse_slash", "slam"};
    /** Blending in from the pose you were in, and back out at the end (ticks). */
    public static final int BLEND_IN = 3, BLEND_OUT = 5;
    /** An attack that follows straight on from the last one cross-fades into it over this many ticks. */
    public static final int CHAIN_FADE = 4;
    /** The melee weapons that swing these attacks. */
    static final SpiritWeaponStyle[] MELEE = {SpiritWeaponStyle.GREATSWORD, SpiritWeaponStyle.HALBERD, SpiritWeaponStyle.DARK_SWORD, SpiritWeaponStyle.KEY, SpiritWeaponStyle.LANCE};
    /** Michael's Key's attacks instead. */
    static final String[] KEY_ATTACKS = {"thrust_right", "thrust_left", "lunge"};
    /** Raphael's lance's. */
    static final String[] LANCE_ATTACKS = {"thrust", "second_thrust", "lunge"};

    /** The name of attack {@code combo} with this weapon, e.g. "greatsword_slash" or "key_thrust_right". */
    public static String attackKey(SpiritWeaponStyle s, int combo) {
        return s.name().toLowerCase(Locale.ROOT) + "_" + (s == SpiritWeaponStyle.KEY ? KEY_ATTACKS : s == SpiritWeaponStyle.LANCE ? LANCE_ATTACKS : ATTACKS)[Math.floorMod(combo, SpiritWeaponStyle.COMBO)];
    }

    /** One animation: its name, length (ticks), and the whole player at each tick. */
    record Anim(String key, int ticks, DoubleFunction<SpiritWeaponBody.Pose> pose) {}

    /** Every animation there is. */
    static List<Anim> all() {
        List<Anim> out = new ArrayList<>();
        for (SpiritWeaponStyle s : MELEE) {
            for (int c = 0; c < SpiritWeaponStyle.COMBO; c++) {
                int combo = c;
                out.add(new Anim(attackKey(s, c), s.ticks, t -> SpiritWeaponBody.attack(s, combo, t / s.ticks)));
            }
        }
        out.add(new Anim(CHARGED, SpiritWeaponBody.RELEASE_TICKS, SpiritWeaponBody::release));
        out.add(new Anim(CAST, SpiritWeaponBody.CAST_TICKS, SpiritWeaponBody::cast));
        return out;
    }

    /** How long an animation is (ticks), or 0 if there's no such animation. */
    public static int ticks(String key) {
        for (Anim a : all()) if (a.key.equals(key)) return a.ticks;
        return 0;
    }

    /** All the animations as one animation file (JSON). */
    public static String json() {
        StringBuilder b = new StringBuilder(1 << 18);
        b.append("{\"format_version\":\"1.8.0\",\"animations\":{");
        List<Anim> all = all();
        for (int i = 0; i < all.size(); i++) {
            if (i > 0) b.append(',');
            write(b, all.get(i));
        }
        return b.append("}}").toString();
    }

    /** The parts animated, and whether each one's turn is (the head's is where you look, left alone). */
    static final String[] BONES = {"torso", "head", "right_arm", "left_arm", "right_leg", "left_leg"};

    static void write(StringBuilder b, Anim a) {
        int n = a.ticks;
        SpiritWeaponBody.Pose[] poses = new SpiritWeaponBody.Pose[n + 1];
        for (int t = 0; t <= n; t++) poses[t] = a.pose.apply(t);
        b.append('"').append(a.key).append("\":{\"animation_length\":").append(num(n / 20.0)).append(",\"loop\":false,\"bones\":{");
        for (int bone = 0; bone < BONES.length; bone++) {
            if (bone > 0) b.append(',');
            b.append('"').append(BONES[bone]).append("\":{");
            if (bone != 1) {
                b.append("\"rotation\":{");
                for (int t = 0; t <= n; t++) {
                    SpiritWeaponBody.Part p = part(poses[t], bone);
                    if (t > 0) b.append(',');
                    b.append('"').append(time(t)).append("\":[").append(num(Math.toDegrees(p.xRot()))).append(',')
                            .append(num(Math.toDegrees(p.yRot()))).append(',').append(num(Math.toDegrees(p.zRot()))).append(']');
                }
                b.append("},");
            }
            b.append("\"position\":{");
            for (int t = 0; t <= n; t++) {
                SpiritWeaponBody.Part p = part(poses[t], bone);
                if (t > 0) b.append(',');
                // the library's positions: x as the model's, y up (the model's is down), z as the model's
                b.append('"').append(time(t)).append("\":[").append(num(p.x())).append(',').append(num(-p.y())).append(',').append(num(p.z())).append(']');
            }
            b.append("}}");
        }
        b.append("},\"player_animation_library\":{\"name\":\"").append(a.key).append("\",\"beginTick\":").append(BLEND_IN)
                .append(",\"endTick\":").append(n - BLEND_OUT).append("}}");
    }

    static SpiritWeaponBody.Part part(SpiritWeaponBody.Pose p, int bone) {
        return switch (bone) {
            case 0 -> p.torso();
            case 1 -> p.head();
            case 2 -> p.rightArm();
            case 3 -> p.leftArm();
            case 4 -> p.rightLeg();
            default -> p.leftLeg();
        };
    }

    /** A tick as the file's time (seconds). */
    static String time(int tick) {
        return String.format(Locale.ROOT, "%.2f", tick / 20.0);
    }

    static String num(double v) {
        if (Math.abs(v) < 5e-5) return "0";
        String s = String.format(Locale.ROOT, "%.4f", v);
        s = s.replaceAll("0+$", "");
        return s.endsWith(".") ? s.substring(0, s.length() - 1) : s;
    }
}
