package datealive;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.List;

/**
 * A CR-Unit piece, Mk I (Tactical, what the AST wear), Mk II (Assault) or Mk III (Elite), or one of DEM Industries' own: DEM Mk II
 * (Vanargand) or DEM Mk III (Pendragon). For a Wizard, the Wiring Suit (the chest piece) is the Realizer: its modules and
 * Bandwidth Coils are kept on it, and its model sets most of the bandwidth her CR-Unit can run; each other piece worn adds a
 * little more by its model (Wizards.suitBandwidth). A DEM Wiring Suit also hits harder and runs hot (Wizards.Dem).
 */
public class CrUnitArmorItem extends ArmorItem {
    private final int tier;
    private final boolean dem;

    public CrUnitArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        this(material, type, properties, 1);
    }

    public CrUnitArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties, int tier) {
        this(material, type, properties, tier, false);
    }

    /** A DEM piece (tier 2 or 3) when {@code dem}. */
    public CrUnitArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties, int tier, boolean dem) {
        super(material, type, properties
                // Inject the custom Realizer territory armor values
                .component(
                        net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,
                        createCrUnitAttributes(type, tier, dem)
                )
                // Make the tech unbreakable so soldiers don't lose it mid-fight
                .component(
                        net.minecraft.core.component.DataComponents.UNBREAKABLE,
                        new net.minecraft.world.item.component.Unbreakable(false)
                )
        );
        this.tier = Math.max(1, Math.min(3, tier));
        this.dem = dem && this.tier >= 2;
    }

    /** The Mk of a CR-Unit piece (0: it isn't one). */
    public static int tier(ItemStack stack) {
        return stack.getItem() instanceof CrUnitArmorItem c ? c.tier : 0;
    }

    public int tier() {
        return tier;
    }

    /** Its model (Wizards.MODELS): 1..3 the AST's Mk I..III, 4 DEM Mk II, 5 DEM Mk III. */
    public int model() {
        return Wizards.model(tier, dem);
    }

    public boolean dem() {
        return dem;
    }

    /** The model of a CR-Unit piece (0: it isn't one). */
    public static int model(ItemStack stack) {
        return stack.getItem() instanceof CrUnitArmorItem c ? c.model() : 0;
    }

    /** Armor by tier: Mk I 5/12/8/5 with 4 toughness (stronger than full netherite), each Mk a little more. */
    static int armor(Type type, int tier) {
        int[] values = switch (type) {
            case HELMET -> new int[]{5, 5, 6};
            case CHESTPLATE -> new int[]{12, 13, 14};
            case LEGGINGS -> new int[]{8, 9, 10};
            case BOOTS -> new int[]{5, 5, 6};
            default -> new int[]{0, 0, 0};
        };
        return values[Math.max(1, Math.min(3, tier)) - 1];
    }

    private static ItemAttributeModifiers createCrUnitAttributes(Type type, int tier, boolean dem) {
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        EquipmentSlotGroup slotGroup = switch (type) {
            case HELMET -> EquipmentSlotGroup.HEAD;
            case CHESTPLATE -> EquipmentSlotGroup.CHEST;
            case LEGGINGS -> EquipmentSlotGroup.LEGS;
            case BOOTS -> EquipmentSlotGroup.FEET;
            default -> EquipmentSlotGroup.ANY;
        };

        ResourceLocation modifierId = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "crunit_" + type.getName());

        builder.add(Attributes.ARMOR, new AttributeModifier(modifierId, armor(type, tier), AttributeModifier.Operation.ADD_VALUE), slotGroup);
        builder.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(modifierId, 3.0 + Math.max(1, Math.min(3, tier)) + (dem ? 1 : 0), AttributeModifier.Operation.ADD_VALUE), slotGroup);
        if (tier >= 2) {
            builder.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(modifierId, tier >= 3 ? 0.1 : 0.05, AttributeModifier.Operation.ADD_VALUE), slotGroup);
        }

        return builder.build();
    }

    @Override
    public Component getName(ItemStack stack) {
        String piece = switch (this.getType()) {
            case HELMET -> "Headgear";
            case CHESTPLATE -> "Wiring Suit";
            case LEGGINGS -> "Leg Guards";
            case BOOTS -> "Thruster Boots";
            default -> "Gear"; // Satisfies the compiler for any undocumented armor types!
        };
        // FIX: the colour code was damaged into " b", which showed up as a space and a stray "b" in the name.
        if (dem) {
            return tier >= 3 ? Component.literal("DEM Mk III Pendragon " + piece).withStyle(net.minecraft.ChatFormatting.GOLD)
                    : Component.literal("DEM Mk II Vanargand " + piece).withStyle(net.minecraft.ChatFormatting.RED);
        }
        return switch (tier) {
            case 2 -> Component.literal("CR-Unit Mk II Assault " + piece).withStyle(net.minecraft.ChatFormatting.BLUE);
            case 3 -> Component.literal("CR-Unit Mk III Elite " + piece).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE);
            default -> Component.literal("CR-Unit Tactical " + piece).withStyle(net.minecraft.ChatFormatting.AQUA);
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Wizards.Rules r = WizardProgress.clientRules;
        Wizards.Bandwidth b = r.bandwidth();
        int model = model();
        QualityItems.tooltip(stack, tooltip, this.getType() == Type.CHESTPLATE ? "armor and bandwidth" : "armor");
        if (this.getType() != Type.CHESTPLATE) {
            tooltip.add(Component.literal("§7" + Wizards.modelName(model) + " · +" + b.piece()[model - 1] + " Realizer Bandwidth"));
            return;
        }
        Loadout l = WizardSuit.loadout(stack);
        tooltip.add(Component.literal("§7" + Wizards.modelName(model) + " Realizer · " + b.suit()[model - 1] + " bandwidth"
                + (l.coils() > 0 ? " +" + l.coils() * b.coil() + " (coils)" : "")));
        if (dem) tooltip.add(Component.literal("§6DEM: +" + r.dem().damagePercent() + "% Realizer damage · §csheds heat at " + r.dem().coolingPercent() + "%"));
        boolean any = false;
        for (Wizards.Kind k : Wizards.Kind.values()) {
            int t = l.tier(k);
            if (t == 0) continue;
            any = true;
            tooltip.add(Component.literal("§b " + k.title + " " + Wizards.roman(t) + " §8(" + Wizards.moduleCost(k, t, b) + ")"));
        }
        tooltip.add(Component.literal(any ? "§8Modules use " + l.used(b) + " bandwidth" : "§8No modules (quick wheel: Loadout)"));
        tooltip.add(Component.literal("§8Coils " + l.coils() + "/" + Wizards.maxCoils(model, b)));
    }
}
