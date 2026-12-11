package datealive;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Which spirit weapons attack and are held the heavy way ({@link SpiritWeaponStyle}). */
public final class SpiritWeapons {
    private SpiritWeapons() {}

    /** How this item is held and swung, or null for anything else. */
    public static SpiritWeaponStyle style(ItemStack stack) {
        return stack == null || stack.isEmpty() ? null : style(stack.getItem());
    }

    public static SpiritWeaponStyle style(Item item) {
        if (item == null) return null;
        if (item == DateALiveMod.SANDALPHON_SWORD.get()) return SpiritWeaponStyle.GREATSWORD;
        if (item == DateALiveMod.CAMAEL_HALBERD.get() || item == DateALiveMod.MICHAEL_HALBERD.get()) return SpiritWeaponStyle.HALBERD;
        if (item == DateALiveMod.NAHEMAH_SWORD.get() || item == DateALiveMod.LUCIFUGUS_SABER.get()) return SpiritWeaponStyle.DARK_SWORD;
        if (item == DateALiveMod.RAPHAEL_LANCE.get()) return SpiritWeaponStyle.LANCE;
        if (item == DateALiveMod.MICHAEL_KEY.get()) return SpiritWeaponStyle.KEY;
        if (item == DateALiveMod.ZAFKIEL_PISTOL.get()) return SpiritWeaponStyle.PISTOL;
        if (item == DateALiveMod.ZAFKIEL_MUSKET.get()) return SpiritWeaponStyle.MUSKET;
        return null;
    }

    /** The melee style of this item (swung in a combo), or null. */
    public static SpiritWeaponStyle melee(ItemStack stack) {
        SpiritWeaponStyle s = style(stack);
        return s != null && s.melee ? s : null;
    }
}
