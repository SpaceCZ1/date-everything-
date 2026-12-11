package datealive;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.List;

/**
 * A blueprint's quality, and what it gives what's made with it. A restored blueprint (or one found whole with gamerule
 * directBlueprints) is Common to Legendary; the CR-Unit Fabricator copies its quality onto what it makes:
 * <ul>
 *   <li>CR-Unit pieces: more armor and toughness (and a Wiring Suit runs more bandwidth, WizardSuit.suitBandwidth);</li>
 *   <li>Realizer weapons: more damage (AstWeaponItem, the laser blade in WizardSuit);</li>
 *   <li>modules (which go into a suit and don't keep it): a chance of a second one from the same craft.</li>
 * </ul>
 * The bonus for each quality is the config's [quality]; gamerule blueprintQuality false turns every bonus off.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class QualityItems {
    private QualityItems() {}

    static final String KEY = "datealive_quality";
    static final ResourceLocation ARMOR_ID = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "quality_armor"),
            TOUGHNESS_ID = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "quality_toughness");

    /** The quality on a stack (null: none, so no bonus). */
    public static Salvage.Quality get(ItemStack s) {
        if (s == null || s.isEmpty()) return null;
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        if (d == null) return null;
        var tag = d.copyTag();
        return tag.contains(KEY) ? Salvage.Quality.of(tag.getString(KEY)) : null;
    }

    public static void set(ItemStack s, Salvage.Quality q) {
        if (q == null) CustomData.update(DataComponents.CUSTOM_DATA, s, tag -> tag.remove(KEY));
        else CustomData.update(DataComponents.CUSTOM_DATA, s, tag -> tag.putString(KEY, q.name().toLowerCase(java.util.Locale.ROOT)));
    }

    public static Salvage.QualityRules rules() {
        return DateALiveConfig.qualityRules();
    }

    /** Whether qualities do anything in this world (gamerule blueprintQuality; on when there's no world to ask). */
    public static boolean on() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return true;
        try {
            return server.overworld().getGameRules().getBoolean(DateALiveMod.BLUEPRINT_QUALITY_RULE);
        } catch (RuntimeException notReady) {
            return true;
        }
    }

    /** The percent bonus a stack's quality gives (0: none, or qualities are off). */
    public static int bonus(ItemStack s) {
        Salvage.Quality q = get(s);
        return q == null || !on() ? 0 : Salvage.bonus(q, rules());
    }

    /** "Quality: Epic (+17% armor and bandwidth)" for a tooltip, if it has one. */
    public static void tooltip(ItemStack s, List<Component> tooltip, String what) {
        Salvage.Quality q = get(s);
        if (q == null) return;
        int b = Salvage.bonus(q, rules());
        tooltip.add(Component.literal("§7Quality: " + q.coloured() + (b > 0 ? " §7(+" + b + "% " + what + ")" : "")));
    }

    /** CR-Unit pieces of a quality: more armor and toughness, in proportion to the piece's own. */
    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        ItemStack s = event.getItemStack();
        if (!(s.getItem() instanceof CrUnitArmorItem armor)) return;
        int b = bonus(s);
        if (b <= 0) return;
        EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(armor.getEquipmentSlot());
        double plus = armor.getDefense() * b / 100.0, tough = Math.max(0.5, armor.getToughness()) * b / 100.0;
        event.addModifier(Attributes.ARMOR, new AttributeModifier(ARMOR_ID.withSuffix("_" + slot.getSerializedName()), plus, AttributeModifier.Operation.ADD_VALUE), slot);
        event.addModifier(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(TOUGHNESS_ID.withSuffix("_" + slot.getSerializedName()), tough, AttributeModifier.Operation.ADD_VALUE), slot);
    }

    /** What's made from a blueprint takes its quality (only the things that can use one). */
    public static void stamp(ItemStack made, ItemStack blueprint) {
        Salvage.Quality q = get(blueprint);
        if (q == null || q == Salvage.Quality.COMMON || made.isEmpty()) return;
        if (made.getItem() instanceof ArmorItem || made.getItem() instanceof AstWeaponItem || made.getItem() instanceof LaserBladeItem) set(made, q);
    }

    /** A module craft's chance of a second module, in percent (twice the quality's bonus). */
    public static int extraChance(ItemStack blueprint) {
        return Math.min(100, bonus(blueprint) * 2);
    }
}
