package datealive;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Puts Blank Formulas and Formula Blueprints into structure chests (data/datealive/loot_modifiers/research_loot.json, listed in
 * data/neoforge/loot_modifiers/global_loot_modifiers.json). Which chests, and how likely, is the config's [research.loot]
 * (ResearchLoot); gamerule formulaLoot switches it off per world.
 */
public class ResearchLootModifier extends LootModifier {
    public static final MapCodec<ResearchLootModifier> CODEC = RecordCodecBuilder.mapCodec(inst -> codecStart(inst).apply(inst, ResearchLootModifier::new));

    public ResearchLootModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        if (!context.getLevel().getGameRules().getBoolean(DateALiveMod.FORMULA_LOOT_RULE)) return generatedLoot;
        ResourceLocation table = context.getQueriedLootTableId();
        if (table == null) return generatedLoot;
        ResearchLoot.Rules rules = DateALiveConfig.researchRules().loot();
        ResearchLoot.Group group = ResearchLoot.group(table.toString(), rules);
        if (group == null) return generatedLoot;
        RandomSource random = context.getRandom();
        boolean[] drop = ResearchLoot.roll(group, rules, random.nextInt(10000), random.nextInt(10000));
        if (drop[0]) generatedLoot.add(new ItemStack(DateALiveMod.BLANK_FORMULA.get()));
        if (drop[1]) generatedLoot.add(new ItemStack(DateALiveMod.FORMULA_BLUEPRINT.get()));
        return generatedLoot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
