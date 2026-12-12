package datealive;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.function.Consumer;

/**
 * A piece of a custom CR-Unit (docs/33), built in the Zero-G Foundry. It counts as a Mk III piece wherever a CR-Unit's Mk
 * matters, but what it gives comes from its design ({@link CustomSuit.Design}, kept on the piece): its armour from its frame
 * (set on the stack when it's built), and for the Wiring Suit its reactor's bandwidth and heat and its Realizer Core's power,
 * for the boots their thrusters (WizardSuit asks). It's drawn as a GeckoLib model of its look, in its colours
 * (CustomCrUnitRenderer).
 */
public class CustomCrUnitItem extends CrUnitArmorItem implements GeoItem {
    public static final String DESIGN = "datealive_design";
    private final CustomSuit.Piece piece;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public CustomCrUnitItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties, 3);
        this.piece = piece(type);
    }

    public static CustomSuit.Piece piece(Type type) {
        return switch (type) {
            case HELMET -> CustomSuit.Piece.HELMET;
            case CHESTPLATE -> CustomSuit.Piece.SUIT;
            case LEGGINGS -> CustomSuit.Piece.LEGS;
            default -> CustomSuit.Piece.BOOTS;
        };
    }

    public CustomSuit.Piece piece() {
        return piece;
    }

    public static boolean is(ItemStack s) {
        return s != null && !s.isEmpty() && s.getItem() instanceof CustomCrUnitItem;
    }

    /** The design a piece was built to (the default for one that has none, such as one from the creative menu). */
    public static CustomSuit.Design design(ItemStack s) {
        CustomData d = s == null || s.isEmpty() ? null : s.get(DataComponents.CUSTOM_DATA);
        CustomSuit.Design out = d == null ? null : CustomSuit.Design.parse(d.copyTag().getString(DESIGN));
        return out == null ? CustomSuit.Design.DEFAULT : out;
    }

    /** Keeps the design on the piece; its armour follows its frame. */
    public static void setDesign(ItemStack s, CustomSuit.Design d) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, tag -> tag.putString(DESIGN, d.format()));
        if (s.getItem() instanceof CustomCrUnitItem c) s.set(DataComponents.ATTRIBUTE_MODIFIERS, attributes(c.piece, d.frame(), DateALiveConfig.suitRules()));
    }

    /** A new piece of this kind built to this design. */
    public static ItemStack make(CustomSuit.Piece p, CustomSuit.Design d) {
        ItemStack s = new ItemStack(switch (p) {
            case HELMET -> DateALiveMod.CUSTOM_HELMET.get();
            case SUIT -> DateALiveMod.CUSTOM_SUIT.get();
            case LEGS -> DateALiveMod.CUSTOM_LEGS.get();
            case BOOTS -> DateALiveMod.CUSTOM_BOOTS.get();
        });
        setDesign(s, d);
        return s;
    }

    /** Armour, toughness, knockback resistance and speed for a piece of this frame. */
    static ItemAttributeModifiers attributes(CustomSuit.Piece p, CustomSuit.Frame f, CustomSuit.SuitRules r) {
        EquipmentSlotGroup group = switch (p) {
            case HELMET -> EquipmentSlotGroup.HEAD;
            case SUIT -> EquipmentSlotGroup.CHEST;
            case LEGS -> EquipmentSlotGroup.LEGS;
            case BOOTS -> EquipmentSlotGroup.FEET;
        };
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "custom_cr_unit_" + p.name().toLowerCase(java.util.Locale.ROOT));
        ItemAttributeModifiers.Builder b = ItemAttributeModifiers.builder();
        b.add(Attributes.ARMOR, new AttributeModifier(id, CustomSuit.armor(p, f, r), AttributeModifier.Operation.ADD_VALUE), group);
        b.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, CustomSuit.toughness(f, r), AttributeModifier.Operation.ADD_VALUE), group);
        double kb = CustomSuit.knockback(f, r);
        if (kb > 0) b.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, kb, AttributeModifier.Operation.ADD_VALUE), group);
        double speed = CustomSuit.speed(f, r);
        if (speed != 0) b.add(Attributes.MOVEMENT_SPEED, new AttributeModifier(id, speed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), group);
        return b.build();
    }

    // ================================================================================================================ what she wears
    /** Her custom Wiring Suit's design, or null if her chest piece isn't one. */
    public static CustomSuit.Design suit(Player p) {
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        return is(chest) ? design(chest) : null;
    }

    /** Her custom boots' thrusters, or null if her boots aren't custom. */
    public static CustomSuit.Thrusters thrusters(Player p) {
        ItemStack feet = p.getItemBySlot(EquipmentSlot.FEET);
        return is(feet) ? design(feet).thrusters() : null;
    }

    /** How many of her headgear, leg guards and boots are custom pieces. */
    public static int others(Player p) {
        int n = 0;
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.LEGS, EquipmentSlot.FEET}) if (is(p.getItemBySlot(s))) n++;
        return n;
    }

    /** Whether all four pieces she wears are custom. */
    public static boolean full(Player p) {
        return suit(p) != null && others(p) == 3;
    }

    // ================================================================================================================ its name and tooltip
    @Override
    public Component getName(ItemStack stack) {
        return Component.literal("Custom CR-Unit " + piece.title).withStyle(net.minecraft.ChatFormatting.GOLD);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CustomSuit.Design d = design(stack);
        CustomSuit.SuitRules r = DateALiveConfig.suitRules();
        tooltip.add(Component.literal("§7" + d.frame().title + " frame · " + CustomSuit.armor(piece, d.frame(), r) + " armour"));
        switch (piece) {
            case SUIT -> {
                Loadout l = WizardSuit.loadout(stack);
                Wizards.Bandwidth b = WizardProgress.clientRules.bandwidth();
                tooltip.add(Component.literal("§7" + d.reactor().title + " Reactor · runs " + CustomSuit.bandwidth(d.reactor(), 0, 0, l.coils(),
                        b.coil(), Wizards.maxCoils(3, b), r) + " bandwidth by itself"));
                tooltip.add(Component.literal("§d" + d.core().title + " Core: " + d.core().power + " §8(quick wheel)"));
                boolean any = false;
                for (Wizards.Kind k : Wizards.Kind.values()) {
                    int t = l.tier(k);
                    if (t == 0) continue;
                    any = true;
                    tooltip.add(Component.literal("§b " + k.title + " " + Wizards.roman(t)));
                }
                tooltip.add(Component.literal(any ? "§8Modules in the Loadout" : "§8No modules (quick wheel: Loadout)"));
            }
            case BOOTS -> tooltip.add(Component.literal("§7" + d.thrusters().title + " Thrusters · flight " + CustomSuit.flightSpeedPercent(d.thrusters(), r)
                    + "% speed, " + CustomSuit.flightHeatPercent(d.thrusters(), r) + "% heat"));
            default -> { }
        }
        StringBuilder look = new StringBuilder();
        for (CustomSuit.Option o : CustomSuit.Option.on(piece)) {
            if (look.length() > 0) look.append(", ");
            look.append(o.title).append(": ").append(o.choices[d.look().choice(o)]);
        }
        tooltip.add(Component.literal("§8" + look));
        tooltip.add(Component.literal("§8" + CustomSuit.DYES[d.look().dye(CustomSuit.Colour.MAIN)] + " / " + CustomSuit.DYES[d.look().dye(CustomSuit.Colour.TRIM)]
                + " / " + CustomSuit.DYES[d.look().dye(CustomSuit.Colour.GLOW)] + " lights"));
    }

    // ================================================================================================================ GeckoLib
    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new CustomCrUnitRenderer.Provider());       // client only: GeckoLib asks for it when it first draws one
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
