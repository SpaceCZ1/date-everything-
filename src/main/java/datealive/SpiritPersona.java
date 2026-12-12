package datealive;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

/**
 * A spirit's name and personality, saved on her (see SpiritPersonas for the lists).
 *
 * She gets them the first time anything asks: when she appears, or, for spirits from older worlds, the first time she is
 * named or talked to. Every place that shows her name goes through refreshName, so her name tag always reads like
 * "Akane (Sandalphon)", "Akane (Rogue Sandalphon)", "Akane (Sealed Sandalphon)" or "Akane (Demon King Nahemah)".
 */
public final class SpiritPersona {
    private SpiritPersona() {}

    public static final String NAME = "persona_name";
    public static final String PERSONALITY = "persona_trait";
    public static final String TWIN = "persona_twin";
    public static final String PUPPET = "persona_puppet";

    /** Her persona, picking one now if she has none yet. */
    public static SpiritPersonas.Persona ensure(LivingEntity spirit) {
        var data = spirit.getPersistentData();
        if (data.getString(NAME).isEmpty()) {
            SpiritPersonas.Persona p = SpiritPersonas.random(bound -> spirit.getRandom().nextInt(bound));
            data.putString(NAME, p.name());
            data.putString(PERSONALITY, p.personality());
            data.putString(TWIN, p.twin());
            data.putString(PUPPET, p.puppet());
            return p;
        }
        return new SpiritPersonas.Persona(data.getString(NAME), data.getString(PERSONALITY), data.getString(TWIN), data.getString(PUPPET));
    }

    public static String name(LivingEntity spirit) {
        return ensure(spirit).name();
    }

    /** Sets her name tag from her name, her power and her state (Demon King, sealed, rogue). */
    public static void refreshName(LivingEntity spirit) {
        var data = spirit.getPersistentData();
        String name = ensure(spirit).name();
        String power = SpiritPersonas.powerLabel(data.getString("spirit_identity"));
        String text;
        if (data.getBoolean("is_inverse")) text = "§5" + name + " (Demon King " + power + ")";
        else if (data.getBoolean("is_sealed")) text = "§d" + name + " (Sealed " + power + ")";
        else if (data.getBoolean("is_rogue")) text = "§c" + name + " (Rogue " + power + ")";
        else text = "§d" + name + " (" + power + ")";
        spirit.setCustomName(Component.literal(text));
        spirit.setCustomNameVisible(true);
    }
}
