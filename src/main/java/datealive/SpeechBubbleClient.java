package datealive;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Speech bubbles over spirits (and AST radio lines over soldiers). CLIENT ONLY.
 * They are drawn on the screen like a comic, at the speaker's head: a white bubble with a coloured border, her name and the
 * text, and a small tail pointing at her. Drawn as part of the HUD, so blocks, name tags and other entities can't cut parts
 * of them off. Farther away they get smaller; behind a wall (no line of sight) or out of range they are hidden.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID, value = Dist.CLIENT)
public final class SpeechBubbleClient {
    private SpeechBubbleClient() {}

    private static final int WRAP = 160;              // text width in GUI pixels before it wraps
    private static final int PAD = 4, LINE = 10, TAIL = 6;
    private static final int SPIRIT_ACCENT = 0xFF5FC8, AST_ACCENT = 0x4FA3FF, TEXT = 0x202020, BODY = 0xFFFFFF;

    static final class Bubble {
        final String text;
        int ticksLeft;
        boolean visible = true;
        List<FormattedCharSequence> lines;

        Bubble(String text, int ticks) {
            this.text = text;
            this.ticksLeft = ticks;
        }
    }

    private static final Map<Integer, Bubble> BUBBLES = new HashMap<>();
    /** The world's projection matrix this frame (copied while the world is drawn), column-major. */
    private static final float[] PROJECTION = new float[16];
    private static boolean haveProjection;

    public static void show(int entityId, String text, int ticks) {
        BUBBLES.put(entityId, new Bubble(text, Math.max(1, ticks)));
    }

    /** The bubble text over this entity right now (for tests and other screens), or null. */
    public static String current(int entityId) {
        Bubble b = BUBBLES.get(entityId);
        return b == null ? null : b.text;
    }

    /** For tests: is that bubble drawn (in range and in sight)? */
    static boolean visible(int entityId) {
        Bubble b = BUBBLES.get(entityId);
        return b != null && b.visible;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            BUBBLES.clear();
            return;
        }
        for (Iterator<Map.Entry<Integer, Bubble>> it = BUBBLES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Bubble> e = it.next();
            Bubble b = e.getValue();
            if (--b.ticksLeft <= 0) {
                it.remove();
                continue;
            }
            Entity speaker = mc.level.getEntity(e.getKey());
            b.visible = speaker != null && speaker.isAlive()
                    && mc.player.distanceToSqr(speaker) <= SpeechBubbleLayout.MAX_DISTANCE * SpeechBubbleLayout.MAX_DISTANCE
                    && mc.player.hasLineOfSight(speaker);
        }
    }

    /** Remembers where the world is on the screen this frame (the same at every stage, so any stage will do). */
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        event.getProjectionMatrix().get(PROJECTION);
        haveProjection = true;
    }

    /** Draws the bubbles under the HUD (the hotbar and chat stay on top). */
    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (BUBBLES.isEmpty() || !haveProjection || mc.level == null || mc.player == null || mc.options.hideGui) return;
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 cam = camera.getPosition();
        Quaternionf q = camera.rotation();
        float partialTick = mc.getTimer().getGameTimeDeltaPartialTick(true);
        int width = mc.getWindow().getGuiScaledWidth(), height = mc.getWindow().getGuiScaledHeight();

        List<Object[]> shown = new ArrayList<>();
        for (Map.Entry<Integer, Bubble> e : BUBBLES.entrySet()) {
            if (!e.getValue().visible) continue;
            Entity speaker = mc.level.getEntity(e.getKey());
            if (speaker == null) continue;
            Vec3 at = speaker.getPosition(partialTick);
            double[] p = SpeechBubbleLayout.project(at.x - cam.x, at.y + speaker.getBbHeight() + 0.6 - cam.y, at.z - cam.z,
                    q.x, q.y, q.z, q.w, PROJECTION, width, height);
            if (SpeechBubbleLayout.onScreen(p, width, height)) shown.add(new Object[]{e.getValue(), speaker, p});
        }
        shown.sort((a, b) -> Double.compare(((double[]) b[2])[2], ((double[]) a[2])[2]));     // far ones first, near ones on top
        for (Object[] s : shown) {
            Bubble bubble = (Bubble) s[0];
            Entity speaker = (Entity) s[1];
            double[] p = (double[]) s[2];
            draw(event.getGuiGraphics(), mc.font, bubble, nameOf(speaker), speaker instanceof AstSoldierEntity ? AST_ACCENT : SPIRIT_ACCENT,
                    p[0], p[1], SpeechBubbleLayout.scale(p[2]), SpeechBubbleLayout.alpha(bubble.ticksLeft));
        }
    }

    static String nameOf(Entity speaker) {
        String name = ChatFormatting.stripFormatting(speaker.getName().getString());
        return name == null || name.isBlank() ? null : name;
    }

    /** One bubble; its tail's tip is at (x, y). */
    static void draw(GuiGraphics g, Font font, Bubble bubble, String speaker, int accent, double x, double y, float scale, int alpha) {
        if (bubble.lines == null) bubble.lines = font.split(Component.literal(bubble.text), WRAP);
        int textW = 0;
        for (FormattedCharSequence l : bubble.lines) textW = Math.max(textW, font.width(l));
        if (speaker != null) textW = Math.max(textW, font.width(speaker));
        int boxW = textW + 2 * PAD, boxH = (speaker != null ? LINE : 0) + bubble.lines.size() * LINE + 2 * PAD - 2;
        int border = SpeechBubbleLayout.withAlpha(accent, alpha), body = SpeechBubbleLayout.withAlpha(BODY, alpha * 235 / 255);

        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate((float) x, (float) y, 0.0F);
        pose.scale(scale, scale, 1.0F);
        int x0 = -boxW / 2, x1 = x0 + boxW, y1 = -TAIL, y0 = y1 - boxH;
        g.fill(x0 + 1, y0, x1 - 1, y1, border);                          // the border, with rounded corners
        g.fill(x0, y0 + 1, x1, y1 - 1, border);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, body);
        for (int i = 0; i < TAIL; i++) {                                  // the tail, pointing down at her
            int half = TAIL - i;
            g.fill(-half, y1 - 1 + i, half, y1 + i, border);
            if (half > 1) g.fill(-half + 1, y1 - 1 + i, half - 1, y1 + i, body);
        }
        int ty = y0 + PAD;
        if (speaker != null) {
            g.drawString(font, speaker, -font.width(speaker) / 2, ty, SpeechBubbleLayout.withAlpha(accent, alpha), false);
            ty += LINE;
        }
        for (FormattedCharSequence line : bubble.lines) {
            g.drawString(font, line, -font.width(line) / 2, ty, SpeechBubbleLayout.withAlpha(TEXT, alpha), false);
            ty += LINE;
        }
        pose.popPose();
    }
}
