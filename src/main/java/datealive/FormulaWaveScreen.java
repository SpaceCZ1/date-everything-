package datealive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * The research minigame (FormulaWave), on the player's side. Hold SPACE or the left mouse button to raise the Reiryoku needle,
 * let go to lower it, and keep it inside the band until the formula is written. What the player does goes to the server every
 * half second (WaveRecorder); the server plays it again and says how it ended (WaveResultPayload). Esc asks first: leaving
 * gives the research up. CLIENT only.
 */
public class FormulaWaveScreen extends Screen {
    static final int PANEL_W = 260, PANEL_H = 150, GAUGE_W = 228, GAUGE_H = 26;

    private final BlockPos pos;
    private final WaveRecorder recorder;
    private boolean spaceDown, mouseDown, askedToLeave, quitSent;
    private int prevNeedle, prevBand, flash;
    private String result;
    private boolean success;

    public FormulaWaveScreen(BlockPos pos, long seed, FormulaWave.Rules rules) {
        super(Component.literal("Formula Research"));
        this.pos = pos;
        this.recorder = new WaveRecorder(new FormulaWave(seed, rules));
        this.prevNeedle = recorder.wave().needle();
        this.prevBand = recorder.wave().band();
    }

    public BlockPos pos() { return pos; }
    public FormulaWave wave() { return recorder.wave(); }
    public String result() { return result; }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    boolean holding() {
        return result == null && (spaceDown || mouseDown);
    }

    @Override
    public void tick() {
        FormulaWave w = recorder.wave();
        prevNeedle = w.needle();
        prevBand = w.band();
        if (flash > 0) flash--;
        if (result != null || w.over()) return;
        int[] step = recorder.tick(holding());
        int events = step[0];
        if ((events & FormulaWave.HEART_LOST) != 0) { play(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6F); flash = 8; }
        else if ((events & FormulaWave.ENTERED) != 0) play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F);
        if (step[1] == 1) send(false);
    }

    private void send(boolean quit) {
        WaveRecorder.Chunk c = recorder.take();
        if (c == null && !quit) return;
        int from = c == null ? recorder.wave().tick() : c.from(), to = c == null ? recorder.wave().tick() : c.to();
        PacketDistributor.sendToServer(new WaveInputPayload(pos, from, to, c == null ? new int[0] : c.toggles(), quit));
        if (quit) quitSent = true;
    }

    /** Closed before it ended (Esc twice, or anything else that closes it): the research is given up. */
    @Override
    public void removed() {
        super.removed();
        if (result == null && !quitSent && !recorder.wave().over()) send(true);
    }

    private void play(SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch));
    }

    /** The server's word on how it ended. */
    public void result(boolean success, String message) {
        this.result = message;
        this.success = success;
        play(success ? SoundEvents.PLAYER_LEVELUP : SoundEvents.GLASS_BREAK, success ? 1.2F : 0.8F);
    }

    // ================================================================================================================ input
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (result != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_SPACE) this.onClose();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (askedToLeave) {
                this.onClose();
            } else {
                askedToLeave = true;
            }
            return true;
        }
        askedToLeave = false;
        if (keyCode == GLFW.GLFW_KEY_SPACE) spaceDown = true;
        return true;
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_SPACE) spaceDown = false;
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (result != null) {
            this.onClose();
            return true;
        }
        askedToLeave = false;
        if (button == 0) mouseDown = true;
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) mouseDown = false;
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;                                       // Esc asks first (keyPressed)
    }

    // ================================================================================================================ drawing
    int panelX() { return (this.width - PANEL_W) / 2; }
    int panelY() { return (this.height - PANEL_H) / 2; }

    /** Gauge units (0..1000) to a screen x inside the gauge. */
    int gx(double units) {
        return panelX() + (PANEL_W - GAUGE_W) / 2 + (int) Math.round(units * GAUGE_W / FormulaWave.GAUGE);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        FormulaWave w = recorder.wave();
        int px = panelX(), py = panelY();
        g.fill(px - 1, py - 1, px + PANEL_W + 1, py + PANEL_H + 1, 0xFF7A3CFF);
        g.fill(px, py, px + PANEL_W, py + PANEL_H, 0xF0100818);
        g.drawString(this.font, "§dResearch: Spirit Formula", px + 8, py + 8, 0xFFFFFF);
        g.drawString(this.font, "§7Power " + w.powerPercent() + "%", px + PANEL_W - 8 - this.font.width("Power " + w.powerPercent() + "%"), py + 8, 0xFFFFFF);

        // the gauge: a wave of Reiryoku, the band, the needle
        int gx0 = gx(0), gx1 = gx(FormulaWave.GAUGE), gy = py + 30;
        g.fill(gx0 - 1, gy - 1, gx1 + 1, gy + GAUGE_H + 1, 0xFF3A2A4A);
        g.fill(gx0, gy, gx1, gy + GAUGE_H, flash > 0 ? 0xFF3A0E1A : 0xFF140C1E);
        float time = (w.tick() + partialTick) * 0.25F;
        for (int x = gx0; x < gx1; x += 2) {
            int wy = gy + GAUGE_H / 2 + (int) (Mth.sin(time + x * 0.12F) * 4 + Mth.sin(time * 0.6F + x * 0.05F) * 3);
            g.fill(x, wy, x + 2, wy + 1, 0x60B080FF);
        }
        double band = Mth.lerp(partialTick, prevBand, w.band());
        int half = w.width() / 2;
        int bx0 = gx(Math.max(0, band - half)), bx1 = gx(Math.min(FormulaWave.GAUGE, band + half));
        g.fill(bx0, gy + 2, bx1, gy + GAUGE_H - 2, w.inside() ? 0xC060E0FF : 0x9060A0FF);
        g.fill(bx0, gy + 2, bx0 + 1, gy + GAUGE_H - 2, 0xFFFFFFFF);
        g.fill(bx1 - 1, gy + 2, bx1, gy + GAUGE_H - 2, 0xFFFFFFFF);
        int nx = gx(Mth.lerp(partialTick, prevNeedle, w.needle()));
        g.fill(nx - 1, gy - 3, nx + 1, gy + GAUGE_H + 3, 0xFFFFFFFF);
        g.drawCenteredString(this.font, "▲", nx, gy + GAUGE_H + 3, w.inside() ? 0x80FFB0 : 0xFF6060);

        // progress and hearts
        int barY = gy + GAUGE_H + 18;
        g.drawString(this.font, "§7Formula", gx0, barY, 0xFFFFFF);
        int bar0 = gx0 + 48, bar1 = gx1 - 30;
        g.fill(bar0 - 1, barY - 1, bar1 + 1, barY + 8, 0xFF3A2A4A);
        g.fill(bar0, barY, bar1, barY + 7, 0xFF140C1E);
        int filled = (bar1 - bar0) * w.progressPercent() / 100;
        if (filled > 0) g.fill(bar0, barY, bar0 + filled, barY + 7, 0xFFD070FF);
        g.drawString(this.font, w.progressPercent() + "%", bar1 + 4, barY, 0xFFFFFF);
        StringBuilder hearts = new StringBuilder();
        for (int i = 0; i < w.rules().hearts(); i++) hearts.append(i < w.hearts() ? "§c♥" : "§8♥");
        g.drawString(this.font, "§7Stability " + hearts, gx0, barY + 14, 0xFFFFFF);
        if (!w.inside() && result == null && !w.over()) {
            int left = (w.rules().heartTicks() - w.outsideRun() + 19) / 20;
            g.drawString(this.font, "§cOutside the band! " + left + "s", gx0 + 118, barY + 14, 0xFFFFFF);
        }

        // the hint, the question, or how it ended
        String line;
        if (result != null) line = (success ? "§a" : "§c") + result;
        else if (w.over()) line = "§7Checking with the lab...";
        else if (askedToLeave) line = "§eLeave? The research fails. Esc again to leave, any other key to go on.";
        else line = "§7Hold SPACE or the mouse to raise the Reiryoku, let go to lower it.";
        var parts = this.font.split(Component.literal(line), PANEL_W - 16);
        int ly = py + PANEL_H - 6 - 10 * parts.size();
        for (var part : parts) {
            g.drawCenteredString(this.font, part, px + PANEL_W / 2, ly, 0xFFFFFF);
            ly += 10;
        }
        if (result != null) g.drawCenteredString(this.font, "§8(click or press Esc to close)", px + PANEL_W / 2, py + PANEL_H + 4, 0xFFFFFF);
    }
}
