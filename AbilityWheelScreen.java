package datealive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The quick wheel (R): everything spirit-related from one key.
 *  - Around it, your skills (when you're transformed, or a Shido): left click binds one to the first cast key, right click to
 *    the second; the summons are cast at once. Scroll for more pages.
 *  - In the middle, the hub: Transform / Detransform, the Spirit Journal, the Spirit Tree and the Astral Dress picker (they
 *    used to have keys of their own; those keys are still in Controls, unbound, for anyone who wants them).
 * It opens for everyone (the Journal is for anyone who has met a spirit). Press R again to close it. Where everything goes is
 * WheelLayout's. CLIENT only.
 */
public class AbilityWheelScreen extends Screen {

    private final List<String> abilities;
    private final String slot1Ability;
    private final String slot2Ability;
    private int selectedIndex = -1;
    private WheelLayout.Hub hovered;
    private boolean rKeyReleased = false;

    private int currentPage = 0;

    // === NEW: CACHE COLORS TO PREVENT LAG ===
    private final Map<String, Integer> colorCache = new HashMap<>();
    /** A use's tooltip lines: at most this many characters. */
    static final int TOOLTIP_WRAP = 40;

    public AbilityWheelScreen(List<String> abilities, String slot1, String slot2) {
        super(Component.literal("Ability Wheel"));
        this.abilities = abilities;
        this.slot1Ability = slot1;
        this.slot2Ability = slot2;
    }

    /** Opens the wheel: your skills around it if you can use them now, the hub always. */
    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;
        List<String> skills = SpiritAbilities.isSpiritUser(player) ? SpiritAbilities.getAvailableAbilities(player)
                : WizardProgress.isWizard(player) ? WizardTechniques.available(player) : List.of();
        mc.setScreen(new AbilityWheelScreen(skills, player.getData(DateALiveMod.ABILITY_SLOT_1), player.getData(DateALiveMod.ABILITY_SLOT_2)));
    }

    // === NEW: SPIRIT THEME COLOR MATCHER ===
    private int getAbilityColor(String ability) {
        AngelUses.Use use = AngelUses.find(ability);   // a non-combat use: its Angel's colour (it's marked ✧ too)
        if (use != null && !SpiritAbilities.getAbilities(use.spirit).isEmpty()) return getAbilityColor(SpiritAbilities.getAbilities(use.spirit).get(0));
        if (SpiritAbilities.getAbilities("sandalphon").contains(ability)) return 0xAA00AA; // Tohka (Purple)
        if (SpiritAbilities.getAbilities("zafkiel").contains(ability)) return 0xFF3333; // Kurumi (Red)
        if (SpiritAbilities.getAbilities("camael").contains(ability)) return 0xFF5500; // Kotori (Orange)
        if (SpiritAbilities.getAbilities("zadkiel").contains(ability)) return 0x55FFFF; // Yoshino (Aqua)
        if (SpiritAbilities.getAbilities("raphael").contains(ability)) return 0x55FF55; // Yamai (Light Green)
        if (SpiritAbilities.getAbilities("gabriel").contains(ability)) return 0xFFFF55; // Miku (Yellow)
        if (SpiritAbilities.getAbilities("michael").contains(ability)) return 0xFFAA00; // Mukuro (Gold)
        if (SpiritAbilities.getAbilities("metatron").contains(ability)) return 0xFFFFFF; // Origami (White)
        if (SpiritAbilities.getAbilities("rasiel").contains(ability)) return 0xAAAAAA; // Nia (Gray)
        if (SpiritAbilities.getAbilities("haniel").contains(ability)) return 0x00AA00; // Natsumi (Dark Green)
        if (SpiritAbilities.getAbilities("nahemah").contains(ability)) return 0x550055; // Tenka (Dark Purple)
        if (SpiritAbilities.getAbilities("satan").contains(ability)) return 0x333333; // Inverse Origami (Dark Gray)
        if (Wizards.Technique.of(ability) != null) return 0x55CCFF; // a Wizard's techniques (Realizer blue)
        if (CustomSuit.Core.ofPower(ability) != null) return 0xFFB347; // a custom CR-Unit's Realizer Core power (gold)
        if (Implants.Implant.ofPower(ability) != null) return 0xC89BFF;   // a special implant's power (violet)
        return 0xAAAAAA; // Default
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private WheelLayout layout() {
        return new WheelLayout(this.width, this.height);
    }

    private int totalPages() {
        return Math.max(1, (int) Math.ceil((double) abilities.size() / WheelLayout.ITEMS_PER_PAGE));
    }

    private List<String> page() {
        int start = currentPage * WheelLayout.ITEMS_PER_PAGE;
        return abilities.subList(Math.min(start, abilities.size()), Math.min(start + WheelLayout.ITEMS_PER_PAGE, abilities.size()));
    }

    // ================================================================================================================ the hub
    /** What a hub button says now. */
    static String hubLabel(WheelLayout.Hub hub, Player player) {
        if (WizardProgress.isWizard(player)) {
            // a Wizard's hub: her CR-Unit's loadout instead of transforming, her Wizard Tree instead of a Spirit Tree
            if (hub == WheelLayout.Hub.TRANSFORM) return "Loadout";
            if (hub == WheelLayout.Hub.TREE) return "Wizard Tree";
        }
        return switch (hub) {
            case TRANSFORM -> player.getData(DateALiveMod.IS_TRANSFORMED) ? "Detransform" : "Transform";
            case JOURNAL -> "Journal";
            case TREE -> "Spirit Tree";
            case DRESS -> AstralDresses.kind(player.getData(DateALiveMod.SPIRIT_TYPE)).equals("Demon Dress") ? "Demon Dress" : "Astral Dress";
            case INVERT -> QliphaService.inverted(player) ? "Qlipha " + Qlipha.clock(player.getData(DateALiveMod.QLIPHA_LEFT)) : "Invert";
        };
    }

    /**
     * Whether it has anything for you (the rest are drawn dim; clicking one says why it doesn't). A Shido never transforms:
     * he draws on his spirits through the Corridors (the server tells him so).
     */
    static boolean hubUseful(WheelLayout.Hub hub, Player player) {
        if (WizardProgress.isWizard(player) && (hub == WheelLayout.Hub.TRANSFORM || hub == WheelLayout.Hub.TREE)) return true;
        return switch (hub) {
            case TRANSFORM -> !player.getData(DateALiveMod.SPIRIT_TYPE).equals("none");
            case JOURNAL -> true;
            case TREE -> !SpiritProgress.powers(player).isEmpty();
            case DRESS -> AstralDresses.designed(player.getData(DateALiveMod.SPIRIT_TYPE));
            case INVERT -> !WizardProgress.isWizard(player) && QliphaService.refusal(player) == null;
        };
    }

    /** The line under the hub when there are no skills around it: what would put some there. */
    static String emptyHint(Player player) {
        if (WizardProgress.isWizard(player)) return "§7Learn techniques in the Wizard Tree.";
        if (player.getData(DateALiveMod.SPIRIT_TYPE).equals("none") && player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty())
            return "§7Become a spirit, or seal one, to have skills here.";
        if (!SpiritAbilities.isSpiritUser(player)) return "§7Transform to use your skills here.";
        return "§7No skills yet.";
    }

    /** Does what the button says: what its key used to do. */
    void press(WheelLayout.Hub hub) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        this.onClose();
        if (WizardProgress.isWizard(player) && hub == WheelLayout.Hub.TRANSFORM) {
            PacketDistributor.sendToServer(new WizardActionPayload(WizardProgress.OPEN_LOADOUT, ""));
            return;
        }
        if (WizardProgress.isWizard(player) && hub == WheelLayout.Hub.TREE) {
            WizardTreeScreen.open();
            return;
        }
        switch (hub) {
            case TRANSFORM -> KeybindHandler.transform();
            case JOURNAL -> PacketDistributor.sendToServer(new OpenJournalPayload());
            case TREE -> SpiritTreeScreen.open();
            case DRESS -> AstralDressScreen.open(player.getData(DateALiveMod.SPIRIT_TYPE), false);
            case INVERT -> InvertScreen.open();
        }
    }

    // ================================================================================================================ drawing
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        if (this.minecraft.player == null) return;
        Player player = this.minecraft.player;
        WheelLayout l = layout();

        // the hub
        this.hovered = l.hubAt(mouseX, mouseY);
        for (int i = 0; i < WheelLayout.Hub.ALL.length; i++) {
            WheelLayout.Hub hub = WheelLayout.Hub.ALL[i];
            boolean useful = hubUseful(hub, player), over = hub == hovered;
            int x = l.hubX(), y = l.hubY(i);
            graphics.fill(x, y, x + WheelLayout.HUB_W, y + WheelLayout.HUB_H, over ? 0xFFAA00AA : useful ? 0xC0550055 : 0xC0333344);
            graphics.drawCenteredString(this.font, hubLabel(hub, player), l.cx, y + 3, useful || over ? 0xFFFFFF : 0x888899);
        }

        if (abilities.isEmpty()) {
            this.selectedIndex = -1;
            graphics.drawCenteredString(this.font, emptyHint(player), l.cx, l.emptyY(), 0xFFFFFF);
            return;
        }

        String activeSong = player.getData(DateALiveMod.ACTIVE_SONG);
        boolean rasielActive = player.getData(DateALiveMod.RASIEL_DODGE_ACTIVE);
        boolean hanielActive = player.getData(DateALiveMod.HANIEL_DODGE_ACTIVE);
        boolean cannonsOut = MetatronCannons.out(player);
        boolean darkCannonsOut = MetatronCannons.out(player, Angels.Kind.DARK_CANNON);
        boolean autoFire = MetatronCannons.autoFire(player);

        String bind1 = KeybindHandler.KeybindSetup.EXECUTE_KEY.getTranslatedKeyMessage().getString();
        String bind2 = KeybindHandler.KeybindSetup.EXECUTE_SLOT_2_KEY.getTranslatedKeyMessage().getString();
        graphics.drawCenteredString(this.font, "§7Left Click: Bind to [" + bind1 + "]   |   Right Click: Bind to [" + bind2 + "]", l.cx, l.bottomHintY(), 0xFFFFFF);

        int totalPages = totalPages();
        currentPage = Math.min(currentPage, totalPages - 1);
        List<String> currentAbilities = page();
        if (totalPages > 1) {
            graphics.drawCenteredString(this.font, "§eScroll Mouse Wheel to change pages (" + (currentPage + 1) + "/" + totalPages + ")", l.cx, l.topHintY(), 0xFFFFFF);
        }

        this.selectedIndex = hovered == null ? l.ringAt(mouseX, mouseY, currentAbilities.size()) : -1;
        String fullName = null;
        AngelUses.Use hoveredUse = null;

        for (int i = 0; i < currentAbilities.size(); i++) {
            String ability = currentAbilities.get(i);
            String displayText = ability;

            boolean isActive = false;
            if (ability.equals(activeSong)) isActive = true;
            if (ability.equals("Future Entry (Dodge)") && rasielActive) isActive = true;
            if (ability.equals("Mirror Shield (Dodge)") && hanielActive) isActive = true;
            if (ability.equals("Summon Cannons") && cannonsOut) isActive = true;
            if (ability.equals("Summon Dark Cannons") && darkCannonsOut) isActive = true;
            if (ability.equals("Cannon Auto-Fire") && autoFire) isActive = true;
            if (ability.equals(Wizards.Technique.OVERDRIVE.title) && WizardSuit.overdrive(player)) isActive = true;

            if (isActive) {
                displayText = "§a[ON] §r" + displayText;
            }
            AngelUses.Use use = AngelUses.find(ability);
            if (use != null) {
                displayText = AngelUses.MARK + displayText;
                if (i == selectedIndex) hoveredUse = use;
            }

            if (ability.equals(slot1Ability)) displayText = "§b[" + bind1 + "] §r" + displayText;
            if (ability.equals(slot2Ability)) displayText = "§c[" + bind2 + "] §r" + displayText;

            // long names are shortened so they never cover the hub or run off the screen (pointing at one shows it whole)
            int max = l.labelMax();
            if (this.font.width(displayText) > max) {
                displayText = this.font.plainSubstrByWidth(displayText, max - this.font.width("…")) + "…";
                if (i == selectedIndex) fullName = ability;
            }
            int textWidth = this.font.width(displayText);
            int[] at = l.label(i, currentAbilities.size(), textWidth);

            // === FIXED: APPLY DYNAMIC COLORS ===
            int baseColor = colorCache.computeIfAbsent(ability, this::getAbilityColor);

            // If selected, turn bright white! If active, turn bright green! Otherwise, use the Spirit's Theme Color.
            int color = (i == selectedIndex) ? 0xFFFFFF : (isActive ? 0x00FF00 : baseColor);
            graphics.drawString(this.font, displayText, at[0], at[1], color);
        }

        if (hoveredUse != null) {
            // a use: what it does, what it costs
            List<Component> lines = new java.util.ArrayList<>();
            AngelUses.Rules ur = DateALiveConfig.angelUseRules();
            for (String line : AngelUses.tooltip(hoveredUse, AngelUseService.costFor(player, hoveredUse, ur), AngelUseService.cooldownFor(player, hoveredUse, ur), ur, TOOLTIP_WRAP))
                lines.add(Component.literal(line));
            graphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        } else if (fullName != null) {
            graphics.renderTooltip(this.font, Component.literal(fullName), mouseX, mouseY);
        }
    }

    // ================================================================================================================ input
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int totalPages = totalPages();
        if (totalPages > 1) {
            if (scrollY > 0) {
                currentPage = (currentPage - 1 + totalPages) % totalPages; // Scroll Up (Previous Page)
            } else if (scrollY < 0) {
                currentPage = (currentPage + 1) % totalPages; // Scroll Down (Next Page)
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (KeybindHandler.KeybindSetup.ABILITY_MENU_KEY.matches(keyCode, scanCode)) {
            this.rKeyReleased = true;
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (KeybindHandler.KeybindSetup.ABILITY_MENU_KEY.matches(keyCode, scanCode)) {
            if (this.rKeyReleased) this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        WheelLayout l = layout();
        WheelLayout.Hub hub = l.hubAt((int) mouseX, (int) mouseY);
        if (hub != null) {
            if (button == 0) press(hub);
            return true;
        }

        List<String> currentAbilities = page();
        int index = l.ringAt((int) mouseX, (int) mouseY, currentAbilities.size());
        if ((button == 0 || button == 1) && index >= 0 && index < currentAbilities.size()) {
            int targetSlot = (button == 0) ? 1 : 2;
            int actualIndex = currentPage * WheelLayout.ITEMS_PER_PAGE + index;

            PacketDistributor.sendToServer(new SelectAbilityPayload(abilities.get(actualIndex), targetSlot));
            this.minecraft.setScreen(null);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
