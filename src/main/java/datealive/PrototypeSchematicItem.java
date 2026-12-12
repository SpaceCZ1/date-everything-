package datealive;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * A Prototype Schematic: a whole DEM design file for one part, found in the wrecks instead of a logbook when gamerule
 * directBlueprints is on. Use it to learn the part at once (it's used up).
 */
public class PrototypeSchematicItem extends Item {
    static final String PART_KEY = "datealive_part";

    public PrototypeSchematicItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(Prototypes.Part p) {
        ItemStack s = new ItemStack(DateALiveMod.PROTOTYPE_SCHEMATIC.get());
        CustomData.update(DataComponents.CUSTOM_DATA, s, tag -> tag.putString(PART_KEY, p.id));
        return s;
    }

    public static Prototypes.Part part(ItemStack s) {
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d == null ? null : Prototypes.Part.of(d.copyTag().getString(PART_KEY));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Prototypes.Part p = part(stack);
        if (p == null || p.basic) return InteractionResultHolder.pass(stack);
        if (PrototypeResearch.of(player).solved(p)) {
            if (!level.isClientSide()) player.displayClientMessage(Component.literal("§7You already know the " + p.title + "."), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            PrototypeResearch.learn(sp, p);
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public Component getName(ItemStack stack) {
        Prototypes.Part p = part(stack);
        return Component.literal(p == null ? "Prototype Schematic" : "Prototype Schematic: " + p.title);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Prototypes.Part p = part(stack);
        if (p != null) tooltip.add(Component.literal("§8" + p.slot.title + (p.forge ? " · needs a Fusion Forge" : "")));
        tooltip.add(Component.literal("§7Use it to learn this part for your"));
        tooltip.add(Component.literal("§7Prototype Workshop designs."));
    }
}
