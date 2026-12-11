package datealive;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Locale;

/**
 * Opens the conversation window and passes the server's messages to it. CLIENT ONLY: the payloads call this with plain
 * data, so a dedicated server never loads the screen classes (the same rule as HanielClient).
 */
public final class ConversationClient {
    private ConversationClient() {}

    public static void open(OpenConversationPayload p) {
        Minecraft mc = Minecraft.getInstance();
        // the server replaced a talk (an AI talk that fell back to a scripted one): the old window must not report anything
        if (mc.screen instanceof ConversationScreen old) old.model().markReplaced();

        String playerName = mc.player != null ? mc.player.getName().getString() : "you";
        String favorite = itemName(p.favoriteItem());
        String name = p.name(), twin = p.twin(), puppet = p.puppet();
        ConversationModel.Info info = new ConversationModel.Info(p.targetEntityId(), p.ai(), name, p.personality(), p.power(),
                p.identity(), p.affection(), p.sealed(), p.seed(), p.avoidMask(), p.maxMessages(), p.maxMessageLength(),
                p.lifeGood(), p.lifeNeutral(), p.lifeBad(), p.notice(), p.dateBonus(), p.hints(), p.hintWrong());
        int target = p.targetEntityId();
        ConversationModel model = new ConversationModel(info,
                text -> text.replace("[PLAYER_NAME]", playerName).replace("[FAV_ITEM]", favorite)
                        .replace("[SPIRIT_NAME]", name).replace("[TWIN]", twin).replace("[PUPPET]", puppet),
                new ConversationModel.Sender() {
                    @Override
                    public void advice() {
                        if (Minecraft.getInstance().getConnection() != null) PacketDistributor.sendToServer(new AskFraxinusPayload(target));
                    }

                    @Override
                    public void chat(String text) {
                        if (Minecraft.getInstance().getConnection() != null) PacketDistributor.sendToServer(new ChatMessagePayload(target, text));
                    }

                    @Override
                    public void finish(int[] choices) {
                        if (Minecraft.getInstance().getConnection() == null) return;      // disconnected: nothing to tell
                        byte[] bytes = new byte[choices.length];
                        for (int i = 0; i < choices.length; i++) bytes[i] = (byte) choices[i];
                        PacketDistributor.sendToServer(new FinishConversationPayload(target, bytes));
                    }
                });
        mc.setScreen(new ConversationScreen(model));
    }

    public static void reply(ChatReplyPayload p) {
        if (Minecraft.getInstance().screen instanceof ConversationScreen screen && screen.model().info().targetId() == p.targetEntityId()) {
            screen.model().onReply(new ConversationModel.Reply(p.kind(), p.text(), p.role(), p.points(), p.terrible(), p.messagesLeft(),
                    p.patienceLeft(), p.good(), p.neutral(), p.bad(), p.endReason(), p.delta(), p.newAffection()));
        }
    }

    public static void advice(FraxinusAdvicePayload p) {
        if (Minecraft.getInstance().screen instanceof ConversationScreen screen && screen.model().info().targetId() == p.targetEntityId()) {
            screen.model().onAdvice(p.speaker(), p.text());
        }
    }

    /** Her favourite item as it reads in a sentence ("some cake"), or "something special" when unknown. */
    static String itemName(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id == null ? "" : id);
        if (rl == null) return "something special";
        Item item = BuiltInRegistries.ITEM.get(rl);
        if (item == Items.AIR) return "something special";
        return new ItemStack(item).getHoverName().getString().toLowerCase(Locale.ROOT);
    }
}
