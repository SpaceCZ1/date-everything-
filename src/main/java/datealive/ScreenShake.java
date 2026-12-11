package datealive;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * A short shake of the view: when a heavy blow lands, an Energy Slash is let loose, Halvanhelev strikes. It only turns the
 * camera a little (it never moves where you aim). [weapons] screenShake = false turns it off. CLIENT ONLY.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID, value = Dist.CLIENT)
public final class ScreenShake {
    private ScreenShake() {}

    /** The strongest shake there is (degrees), however many come at once. */
    static final float MAX_STRENGTH = 4.0F;

    private static float strength, length, age;

    /** Shakes the view by up to {@code strength} degrees, dying down over {@code ticks}; a stronger shake takes over a weaker one. */
    public static void start(float strength, int ticks) {
        if (!DateALiveConfig.weaponsScreenShake() || ticks <= 0) return;
        float now = ScreenShake.strength * remaining(age, length);
        if (strength >= now) {
            ScreenShake.strength = Math.min(MAX_STRENGTH, strength);
            ScreenShake.length = ticks;
            ScreenShake.age = 0;
        }
    }

    /** What's left of a shake {@code age} ticks into its {@code length} (1 at the start, 0 at the end, dying down smoothly). */
    static float remaining(float age, float length) {
        if (length <= 0 || age >= length || age < 0) return 0;
        float k = 1 - age / length;
        return k * k;
    }

    /** The camera turn (pitch, yaw, roll in degrees) for a shake of {@code strength}, {@code age} ticks into {@code length}. */
    static float[] offset(float strength, float age, float length) {
        float k = strength * remaining(age, length);
        return new float[]{k * 0.6F * (float) Math.sin(age * 3.3 + 1.0), k * 0.35F * (float) Math.sin(age * 2.1 + 2.0), k * (float) Math.sin(age * 2.7)};
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (age < length) age++;
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        if (age >= length || Minecraft.getInstance().isPaused()) return;
        float[] o = offset(strength, age + (float) event.getPartialTick(), length);
        event.setPitch(event.getPitch() + o[0]);
        event.setYaw(event.getYaw() + o[1]);
        event.setRoll(event.getRoll() + o[2]);
    }
}
