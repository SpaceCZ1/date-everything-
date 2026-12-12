package datealive;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The dating menu: her affection, then a column of buttons: Give Gift, Communicate, Ask on a Date, Her Story (docs/45: her
 * next chapter, or carrying on with this one; greyed with why when it's not her time) and Seal Spirit (open only when the
 * server says so: her affection, and her story's good ending).
 */
public class DatingMainScreen extends Screen {
    private final int targetEntityId;
    private final int affection;
    private final boolean isPlayer;
    private final String targetName;
    private final String identity;
    private final String favoriteItem;
    private final boolean sealed;
    // How long until she will talk again / accept another gift (0 = ready). The server decides; this only tells the player.
    private final int talkWaitTicks;
    private final int giftWaitTicks;
    // Dates: DateService.MENU_* (0 ask, 1 on the way, 2 at the spot, 3 wait, 4 not possible) and a line about it
    private final int dateState;
    private final String dateInfo;
    // Her story (docs/45): a Route.Avail's ordinal and its line; and whether the server would seal her now
    private final int storyState;
    private final String storyInfo;
    private final boolean sealOpen;

    /** The rows, from the centre (each 20 tall, 26 apart). */
    static final int TITLE = -96, AFFECTION = -82, BAR = -72, GIFT = -54, TALK = -28, DATE = -2, STORY = 24, SEAL = 50, HINT = 76;
    static final int BW = 140, BH = 20;

    public DatingMainScreen(int targetEntityId, int affection, boolean isPlayer, String targetName, String identity, String favoriteItem, boolean sealed, int talkWaitTicks, int giftWaitTicks, int dateState, String dateInfo) {
        this(targetEntityId, affection, isPlayer, targetName, identity, favoriteItem, sealed, talkWaitTicks, giftWaitTicks, dateState, dateInfo,
                Route.Avail.NONE.ordinal(), "", !sealed && affection >= 100);
    }

    public DatingMainScreen(int targetEntityId, int affection, boolean isPlayer, String targetName, String identity, String favoriteItem, boolean sealed, int talkWaitTicks, int giftWaitTicks, int dateState, String dateInfo,
                            int storyState, String storyInfo, boolean sealOpen) {
        super(Component.literal("Dating Menu"));
        this.targetEntityId = targetEntityId;
        this.affection = affection;
        this.isPlayer = isPlayer;
        this.targetName = targetName;
        this.identity = identity;
        this.favoriteItem = favoriteItem;
        this.sealed = sealed;
        this.talkWaitTicks = talkWaitTicks;
        this.giftWaitTicks = giftWaitTicks;
        this.dateState = dateState;
        this.dateInfo = dateInfo == null ? "" : dateInfo;
        this.storyState = storyState;
        this.storyInfo = storyInfo == null ? "" : storyInfo;
        this.sealOpen = sealOpen;
    }

    Route.Avail story() {
        Route.Avail[] all = Route.Avail.values();
        return storyState >= 0 && storyState < all.length ? all[storyState] : Route.Avail.NONE;
    }

    boolean storyPressable() {
        return new Route.Menu(story(), storyInfo).pressable();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);

        int cx = this.width / 2;
        int cy = this.height / 2;
        int bx = cx - BW / 2;

        graphics.drawCenteredString(this.font, "Date: " + targetName, cx, cy + TITLE, 0xFFDD00);
        graphics.drawCenteredString(this.font, "Affection: " + affection + "/100", cx, cy + AFFECTION, 0xFFFFFF);
        graphics.fill(cx - 50, cy + BAR, cx + 50, cy + BAR + 8, 0xFF555555);
        int barWidth = (int) ((Math.min(affection, 100) / 100.0f) * 100);
        graphics.fill(cx - 50, cy + BAR, cx - 50 + barWidth, cy + BAR + 8, 0xFFFF55FF);

        // when she is not ready, say so here, before the player spends time on a gift or an answer that would be refused
        if (giftWaitTicks > 0) drawWaitingButton(graphics, bx, cy + GIFT, BW, BH, "Gift again in " + PayloadChecks.waitText(giftWaitTicks));
        else drawButton(graphics, mouseX, mouseY, bx, cy + GIFT, BW, BH, "Give Gift", 0xFF00AA00, 0xFF005500);
        if (talkWaitTicks > 0) drawWaitingButton(graphics, bx, cy + TALK, BW, BH, "Talk again in " + PayloadChecks.waitText(talkWaitTicks));
        else drawButton(graphics, mouseX, mouseY, bx, cy + TALK, BW, BH, "Communicate", 0xFF00AA00, 0xFF005500);

        String hint = "";
        // Dates (NPC spirits only)
        if (!isPlayer) {
            if (dateState == DateService.MENU_CAN_ASK) {
                drawButton(graphics, mouseX, mouseY, bx, cy + DATE, BW, BH, "Ask on a Date", 0xFFDD4488, 0xFF882255);
            } else if (dateState == DateService.MENU_GOING || dateState == DateService.MENU_ARRIVED) {
                graphics.drawCenteredString(this.font, "§d" + this.font.plainSubstrByWidth(dateInfo, this.width - 20), cx, cy + DATE + 6, 0xFFFFFF);
            } else {
                drawWaitingButton(graphics, bx, cy + DATE, BW, BH, dateState == DateService.MENU_WAIT ? dateInfo : "Ask on a Date");
                if (dateState != DateService.MENU_WAIT && !dateInfo.isEmpty() && isHovered(mouseX, mouseY, bx, cy + DATE, BW, BH)) hint = dateInfo;
            }
        }

        // Her story (docs/45)
        Route.Avail story = story();
        if (story != Route.Avail.NONE) {
            String label = switch (story) {
                case START -> "Her Story";
                case ACTIVE -> "Continue Her Story";
                case RETRY -> "Ask Her Again";
                default -> this.font.plainSubstrByWidth(storyInfo, BW - 8);
            };
            if (storyPressable()) drawButton(graphics, mouseX, mouseY, bx, cy + STORY, BW, BH, label, 0xFF4488DD, 0xFF224488);
            else drawWaitingButton(graphics, bx, cy + STORY, BW, BH, label);
            if (isHovered(mouseX, mouseY, bx, cy + STORY, BW, BH) && !storyInfo.isEmpty()) hint = storyInfo;
        }

        if (sealed) {
            graphics.drawCenteredString(this.font, "§dSealed - her power is yours", cx, cy + SEAL + 6, 0xFFFFFF);
        } else if (sealOpen) {
            drawButton(graphics, mouseX, mouseY, bx, cy + SEAL, BW, BH, "SEAL SPIRIT", 0xFFAA00AA, 0xFF550055);
        } else {
            drawButton(graphics, mouseX, mouseY, bx, cy + SEAL, BW, BH, "SEAL SPIRIT (Locked)", 0xFF555555, 0xFF333333);
            if (isHovered(mouseX, mouseY, bx, cy + SEAL, BW, BH) && story != Route.Avail.NONE && affection >= 100) hint = "Her story isn't finished";
        }
        if (!hint.isEmpty()) graphics.drawCenteredString(this.font, "§7" + this.font.plainSubstrByWidth(hint, this.width - 20), cx, cy + HINT, 0xFFFFFF);
    }

    private void drawButton(GuiGraphics graphics, int mouseX, int mouseY, int x, int y, int width, int height, String text, int hoverColor, int defaultColor) {
        boolean hovered = mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
        graphics.fill(x, y, x + width, y + height, hovered ? hoverColor : defaultColor);
        graphics.drawCenteredString(this.font, text, x + width / 2, y + (height - 8) / 2, 0xFFFFFF);
    }

    /** A greyed-out button: she is not ready yet. */
    private void drawWaitingButton(GuiGraphics graphics, int x, int y, int width, int height, String text) {
        graphics.fill(x, y, x + width, y + height, 0xFF333333);
        graphics.drawCenteredString(this.font, text, x + width / 2, y + (height - 8) / 2, 0xFF888888);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int cx = this.width / 2;
        int cy = this.height / 2;
        int bx = cx - BW / 2;

        if (giftWaitTicks <= 0 && isHovered(mouseX, mouseY, bx, cy + GIFT, BW, BH)) {
            PacketDistributor.sendToServer(new OpenGiftMenuPayload(targetEntityId));
            return true;
        }

        // === THE COMMUNICATION BRIDGE ===
        if (talkWaitTicks <= 0 && isHovered(mouseX, mouseY, bx, cy + TALK, BW, BH)) {
            if (isPlayer) {
                this.minecraft.setScreen(new PlayerChatSendScreen(targetEntityId, targetName));
            } else {
                // The server decides what kind of talk this is (AI or scripted) and opens the conversation window
                PacketDistributor.sendToServer(new StartConversationPayload(targetEntityId));
            }
            return true;
        }

        if (!isPlayer && dateState == DateService.MENU_CAN_ASK && isHovered(mouseX, mouseY, bx, cy + DATE, BW, BH)) {
            PacketDistributor.sendToServer(new AskDatePayload(targetEntityId));
            this.minecraft.setScreen(null);
            return true;
        }

        if (storyPressable() && isHovered(mouseX, mouseY, bx, cy + STORY, BW, BH)) {
            PacketDistributor.sendToServer(new StoryPayload(targetEntityId));
            this.minecraft.setScreen(null);
            return true;
        }

        if (!sealed && sealOpen && isHovered(mouseX, mouseY, bx, cy + SEAL, BW, BH)) {
            PacketDistributor.sendToServer(new SealSpiritPayload(targetEntityId));
            this.minecraft.setScreen(null);
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean isHovered(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }
}
