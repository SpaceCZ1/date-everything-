package datealive;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

/**
 * A piece of a spirit's astral dress (crown, top, bottom, shoes). Worn while she's transformed. Each piece carries the design
 * it shows ({@link #style}: 0..2, see {@link AstralDresses}); the spirits whose dresses have been made are drawn as GeckoLib
 * models of that design ({@link AstralDressRenderer}), the rest as plain armor. All three designs protect the same.
 */
public class AstralDressItem extends ArmorItem implements GeoItem {
    private final String dressName;
    private final boolean isInverse;
    private final int armor;
    private final double toughness;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public AstralDressItem(Holder<ArmorMaterial> material, Type type, Properties properties, String dressName, boolean isInverse, int customArmor, double customToughness) {
        super(material, type, properties
                // 1. Inject the custom armor and toughness values
                .component(
                        net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,
                        createCustomArmorAttributes(type, customArmor, customToughness)
                )
                // 2. Make the Spirit Dresses permanently unbreakable
                .component(
                        net.minecraft.core.component.DataComponents.UNBREAKABLE,
                        new net.minecraft.world.item.component.Unbreakable(false)
                ));
        this.dressName = dressName;
        this.isInverse = isInverse;
        this.armor = customArmor;
        this.toughness = customToughness;
    }

    private static ItemAttributeModifiers createCustomArmorAttributes(Type type, double armorValue, double toughnessValue) {
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();

        EquipmentSlotGroup slotGroup = switch (type) {
            case HELMET -> EquipmentSlotGroup.HEAD;
            case CHESTPLATE -> EquipmentSlotGroup.CHEST;
            case LEGGINGS -> EquipmentSlotGroup.LEGS; // FIXED: Changed LEGS to LEGGINGS
            case BOOTS -> EquipmentSlotGroup.FEET;
            default -> EquipmentSlotGroup.ANY;
        };

        ResourceLocation modifierId = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "dress_" + type.getName());

        builder.add(Attributes.ARMOR, new AttributeModifier(modifierId, armorValue, AttributeModifier.Operation.ADD_VALUE), slotGroup);
        builder.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(modifierId, toughnessValue, AttributeModifier.Operation.ADD_VALUE), slotGroup);

        return builder.build();
    }

    // 3. Override the item name to display the lore-accurate title (the design's name, for the dresses that have designs)
    @Override
    public Component getName(ItemStack stack) {
        String prefix = this.isInverse ? "§5Demon Dress: " : "§dAstral Dress: ";

        String piece = "";
        switch (this.getType()) {
            case HELMET -> piece = " (Crown)";
            case CHESTPLATE -> piece = " (Top)";
            case LEGGINGS -> piece = " (Bottom)"; // FIXED: Changed LEGS to LEGGINGS
            case BOOTS -> piece = " (Shoes)";
        }

        String spirit = spirit();
        String name = AstralDresses.designed(spirit) ? AstralDresses.name(spirit, style(stack)) : this.dressName;
        return Component.literal(prefix + name + piece);
    }

    // ================================================================================================================ whose, and which design
    /** Whose dress this is ("sandalphon" for sandalphon_helmet). */
    public String spirit() {
        return AstralDresses.spiritOf(BuiltInRegistries.ITEM.getKey(this).getPath());
    }

    static final String STYLE_KEY = "datealive_dress_style";

    /** The design this piece shows (0..2; 0, like her own, if it doesn't say). */
    public static int style(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return 0;
        int s = data.copyTag().getInt(STYLE_KEY);
        return s >= 0 && s < AstralDresses.STYLES ? s : 0;
    }

    /** Makes this piece show design {@code style}. */
    public static void setStyle(ItemStack stack, int style) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(STYLE_KEY, style));
    }

    /** A new piece showing design {@code style}. */
    public static ItemStack styled(Item item, int style) {
        ItemStack stack = new ItemStack(item);
        if (style != 0) setStyle(stack, style);
        return stack;
    }

    // ================================================================================================================ its tier
    static final String TIER_KEY = "datealive_dress_tier", TORN_KEY = "datealive_dress_torn", ARMOR_KEY = "datealive_dress_armor";

    /** The tier this piece is at (Progression.Tier; the high tier if it doesn't say: a spirit you meet, the picker's preview). */
    public static int tier(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.copyTag().contains(TIER_KEY)) return Progression.Tier.HIGH.ordinal();
        int t = data.copyTag().getInt(TIER_KEY);
        return t >= 0 && t < Progression.Tier.values().length ? t : Progression.Tier.HIGH.ordinal();
    }

    public static boolean torn(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBoolean(TORN_KEY);
    }

    /** Whether this piece shows in this slot: the dress itself always, shoes from the middle tier, the crown at the high tier;
     *  a torn dress only the dress itself (AstralDressRenderer hides the rest). */
    public static boolean shows(ItemStack stack, net.minecraft.world.entity.EquipmentSlot slot) {
        return Progression.shows(Progression.Tier.values()[tier(stack)], torn(stack), SpiritProgress.piece(slot));
    }

    /** Puts this piece at a tier: what it shows, and its armor (percent of the full piece's). Only changes what's different. */
    public void look(ItemStack stack, Progression.Tier tier, boolean torn, int armorPercent) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        net.minecraft.nbt.CompoundTag tag = data == null ? new net.minecraft.nbt.CompoundTag() : data.copyTag();
        if (tag.contains(TIER_KEY) && tag.getInt(TIER_KEY) == tier.ordinal() && tag.getBoolean(TORN_KEY) == torn && tag.getInt(ARMOR_KEY) == armorPercent) return;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> {
            t.putInt(TIER_KEY, tier.ordinal());
            t.putBoolean(TORN_KEY, torn);
            t.putInt(ARMOR_KEY, armorPercent);
        });
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, createCustomArmorAttributes(this.getType(), this.armor * armorPercent / 100.0, this.toughness * armorPercent / 100.0));
    }

    /** This spirit's dress: crown, top, bottom, shoes (null for anyone who isn't a spirit). */
    public static Item[] pieces(String spirit) {
        if (spirit == null) return null;
        return switch (spirit) {
            case "sandalphon" -> new Item[]{DateALiveMod.SANDALPHON_HELMET.get(), DateALiveMod.SANDALPHON_CHESTPLATE.get(), DateALiveMod.SANDALPHON_LEGGINGS.get(), DateALiveMod.SANDALPHON_BOOTS.get()};
            case "zafkiel" -> new Item[]{DateALiveMod.ZAFKIEL_HELMET.get(), DateALiveMod.ZAFKIEL_CHESTPLATE.get(), DateALiveMod.ZAFKIEL_LEGGINGS.get(), DateALiveMod.ZAFKIEL_BOOTS.get()};
            case "camael" -> new Item[]{DateALiveMod.CAMAEL_HELMET.get(), DateALiveMod.CAMAEL_CHESTPLATE.get(), DateALiveMod.CAMAEL_LEGGINGS.get(), DateALiveMod.CAMAEL_BOOTS.get()};
            case "zadkiel" -> new Item[]{DateALiveMod.ZADKIEL_HELMET.get(), DateALiveMod.ZADKIEL_CHESTPLATE.get(), DateALiveMod.ZADKIEL_LEGGINGS.get(), DateALiveMod.ZADKIEL_BOOTS.get()};
            case "raphael" -> new Item[]{DateALiveMod.RAPHAEL_HELMET.get(), DateALiveMod.RAPHAEL_CHESTPLATE.get(), DateALiveMod.RAPHAEL_LEGGINGS.get(), DateALiveMod.RAPHAEL_BOOTS.get()};
            case "gabriel" -> new Item[]{DateALiveMod.GABRIEL_HELMET.get(), DateALiveMod.GABRIEL_CHESTPLATE.get(), DateALiveMod.GABRIEL_LEGGINGS.get(), DateALiveMod.GABRIEL_BOOTS.get()};
            case "haniel" -> new Item[]{DateALiveMod.HANIEL_HELMET.get(), DateALiveMod.HANIEL_CHESTPLATE.get(), DateALiveMod.HANIEL_LEGGINGS.get(), DateALiveMod.HANIEL_BOOTS.get()};
            case "metatron" -> new Item[]{DateALiveMod.METATRON_HELMET.get(), DateALiveMod.METATRON_CHESTPLATE.get(), DateALiveMod.METATRON_LEGGINGS.get(), DateALiveMod.METATRON_BOOTS.get()};
            case "rasiel" -> new Item[]{DateALiveMod.RASIEL_HELMET.get(), DateALiveMod.RASIEL_CHESTPLATE.get(), DateALiveMod.RASIEL_LEGGINGS.get(), DateALiveMod.RASIEL_BOOTS.get()};
            case "michael" -> new Item[]{DateALiveMod.MICHAEL_HELMET.get(), DateALiveMod.MICHAEL_CHESTPLATE.get(), DateALiveMod.MICHAEL_LEGGINGS.get(), DateALiveMod.MICHAEL_BOOTS.get()};
            case "nahemah" -> new Item[]{DateALiveMod.NAHEMAH_HELMET.get(), DateALiveMod.NAHEMAH_CHESTPLATE.get(), DateALiveMod.NAHEMAH_LEGGINGS.get(), DateALiveMod.NAHEMAH_BOOTS.get()};
            case "satan" -> new Item[]{DateALiveMod.SATAN_HELMET.get(), DateALiveMod.SATAN_CHESTPLATE.get(), DateALiveMod.SATAN_LEGGINGS.get(), DateALiveMod.SATAN_BOOTS.get()};
            // FIX: these two weren't listed when transforming, so Beelzebub and Lucifugus never got their dress
            case "beelzebub" -> new Item[]{DateALiveMod.BEELZEBUB_HELMET.get(), DateALiveMod.BEELZEBUB_CHESTPLATE.get(), DateALiveMod.BEELZEBUB_LEGGINGS.get(), DateALiveMod.BEELZEBUB_BOOTS.get()};
            case "lucifugus" -> new Item[]{DateALiveMod.LUCIFUGUS_HELMET.get(), DateALiveMod.LUCIFUGUS_CHESTPLATE.get(), DateALiveMod.LUCIFUGUS_LEGGINGS.get(), DateALiveMod.LUCIFUGUS_BOOTS.get()};
            default -> null;
        };
    }

    // ================================================================================================================ GeckoLib
    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new AstralDressRenderer.Provider());     // client only: GeckoLib asks for it when it first draws one
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
