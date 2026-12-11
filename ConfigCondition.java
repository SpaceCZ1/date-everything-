package datealive;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.neoforged.neoforge.common.conditions.ICondition;

/**
 * A recipe condition that reads a switch in the config: {"type": "datealive:config", "option": "formulaCraftingRecipe"}.
 * The old Spirit Formula recipe uses it, so research is the only way to make one unless the config says otherwise.
 * (Recipes are read when a world loads, or on /reload.)
 */
public record ConfigCondition(String option) implements ICondition {
    public static final MapCodec<ConfigCondition> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Codec.STRING.fieldOf("option").forGetter(ConfigCondition::option)).apply(inst, ConfigCondition::new));

    @Override
    public boolean test(IContext context) {
        return enabled(option);
    }

    /** The switches a recipe can ask about (unknown ones are off). */
    public static boolean enabled(String option) {
        return switch (option) {
            case "formulaCraftingRecipe" -> DateALiveConfig.formulaCraftingRecipe();
            default -> false;
        };
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
