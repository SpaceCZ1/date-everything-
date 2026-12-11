package datealive;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.lwjgl.glfw.GLFW;

public class KeybindHandler {

    @EventBusSubscriber(modid = DateALiveMod.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static class NetworkSetup {
        @SubscribeEvent
        public static void registerPackets(RegisterPayloadHandlersEvent event) {
            final PayloadRegistrar registrar = event.registrar(DateALiveMod.MODID);
            registrar.playToServer(TransformPayload.TYPE, TransformPayload.STREAM_CODEC, TransformPayload::handleData);
            registrar.playToServer(SelectAbilityPayload.TYPE, SelectAbilityPayload.STREAM_CODEC, SelectAbilityPayload::handleData);
            registrar.playToServer(ExecuteAbilityPayload.TYPE, ExecuteAbilityPayload.STREAM_CODEC, ExecuteAbilityPayload::handleData);
            registrar.playToServer(ChangePowerPayload.TYPE, ChangePowerPayload.STREAM_CODEC, ChangePowerPayload::handleData);
            registrar.playToServer(DodgePayload.TYPE, DodgePayload.STREAM_CODEC, DodgePayload::handleData);
            registrar.playToServer(SpiritWeaponSwingPayload.TYPE, SpiritWeaponSwingPayload.STREAM_CODEC, SpiritWeaponSwingPayload::handleData);
            registrar.playToClient(SpiritWeaponSwingSyncPayload.TYPE, SpiritWeaponSwingSyncPayload.STREAM_CODEC, SpiritWeaponSwingSyncPayload::handleData);
            registrar.playToServer(SetFavoriteItemPayload.TYPE, SetFavoriteItemPayload.STREAM_CODEC, SetFavoriteItemPayload::handleData);
            registrar.playToServer(DateResponsePayload.TYPE, DateResponsePayload.STREAM_CODEC, DateResponsePayload::handleData);
            registrar.playToClient(OpenDateRequestPayload.TYPE, OpenDateRequestPayload.STREAM_CODEC, OpenDateRequestPayload::handleData);
            registrar.playToClient(OpenDatingMenuPayload.TYPE, OpenDatingMenuPayload.STREAM_CODEC, OpenDatingMenuPayload::handleData);
            registrar.playToServer(SealSpiritPayload.TYPE, SealSpiritPayload.STREAM_CODEC, SealSpiritPayload::handleData);
            registrar.playToServer(ZadkielActionPayload.TYPE, ZadkielActionPayload.STREAM_CODEC, ZadkielActionPayload::handleData);
            registrar.playToServer(HanielMagicSystem.HanielActionPayload.TYPE, HanielMagicSystem.HanielActionPayload.STREAM_CODEC, HanielMagicSystem.HanielActionPayload::handleData);
            registrar.playToClient(HanielMagicSystem.OpenHanielMenuPayload.TYPE, HanielMagicSystem.OpenHanielMenuPayload.STREAM_CODEC, HanielMagicSystem.OpenHanielMenuPayload::handleData);
            registrar.playToServer(OpenGiftMenuPayload.TYPE, OpenGiftMenuPayload.STREAM_CODEC, OpenGiftMenuPayload::handleData);
            registrar.playToServer(ProcessGiftPayload.TYPE, ProcessGiftPayload.STREAM_CODEC, ProcessGiftPayload::handleData);
            // Conversations with spirits (AI or scripted). These replace the old ProcessDialoguePayload.
            registrar.playToServer(StartConversationPayload.TYPE, StartConversationPayload.STREAM_CODEC, StartConversationPayload::handleData);
            registrar.playToClient(OpenConversationPayload.TYPE, OpenConversationPayload.STREAM_CODEC, OpenConversationPayload::handleData);
            registrar.playToServer(ChatMessagePayload.TYPE, ChatMessagePayload.STREAM_CODEC, ChatMessagePayload::handleData);
            registrar.playToClient(ChatReplyPayload.TYPE, ChatReplyPayload.STREAM_CODEC, ChatReplyPayload::handleData);
            registrar.playToServer(FinishConversationPayload.TYPE, FinishConversationPayload.STREAM_CODEC, FinishConversationPayload::handleData);
            // Speech bubbles, dates and the Spirit Journal
            registrar.playToClient(SpeechBubblePayload.TYPE, SpeechBubblePayload.STREAM_CODEC, SpeechBubblePayload::handleData);
            registrar.playToServer(AskDatePayload.TYPE, AskDatePayload.STREAM_CODEC, AskDatePayload::handleData);
            registrar.playToServer(OpenJournalPayload.TYPE, OpenJournalPayload.STREAM_CODEC, OpenJournalPayload::handleData);
            registrar.playToClient(JournalDataPayload.TYPE, JournalDataPayload.STREAM_CODEC, JournalDataPayload::handleData);
            registrar.playToServer(SummonSpiritPayload.TYPE, SummonSpiritPayload.STREAM_CODEC, SummonSpiritPayload::handleData);
            registrar.playToServer(SendPlayerChatPayload.TYPE, SendPlayerChatPayload.STREAM_CODEC, SendPlayerChatPayload::handleData);
            registrar.playToClient(ReceivePlayerChatPayload.TYPE, ReceivePlayerChatPayload.STREAM_CODEC, ReceivePlayerChatPayload::handleData);
            registrar.playToServer(ProcessPlayerChatResponsePayload.TYPE, ProcessPlayerChatResponsePayload.STREAM_CODEC, ProcessPlayerChatResponsePayload::handleData);
            // FIX: this one used to be registered in a second place (DateALiveMod.CommonModEvents). All payloads live here now.
            registrar.playToServer(FabricatorCraftPayload.TYPE, FabricatorCraftPayload.CODEC, FabricatorCraftPayload::handle);
            // Fraxinus advisor (talk window), Spirit Bed window and the journal's home buttons
            registrar.playToServer(AskFraxinusPayload.TYPE, AskFraxinusPayload.STREAM_CODEC, AskFraxinusPayload::handleData);
            registrar.playToClient(FraxinusAdvicePayload.TYPE, FraxinusAdvicePayload.STREAM_CODEC, FraxinusAdvicePayload::handleData);
            registrar.playToClient(OpenBedPayload.TYPE, OpenBedPayload.STREAM_CODEC, OpenBedPayload::handleData);
            registrar.playToServer(BedActionPayload.TYPE, BedActionPayload.STREAM_CODEC, BedActionPayload::handleData);
            registrar.playToServer(JobTogglePayload.TYPE, JobTogglePayload.STREAM_CODEC, JobTogglePayload::handleData);
            registrar.playToServer(SendHomePayload.TYPE, SendHomePayload.STREAM_CODEC, SendHomePayload::handleData);
            registrar.playToServer(ChooseDressPayload.TYPE, ChooseDressPayload.STREAM_CODEC, ChooseDressPayload::handleData);
            registrar.playToClient(OpenDressPickerPayload.TYPE, OpenDressPickerPayload.STREAM_CODEC, OpenDressPickerPayload::handleData);
            registrar.playToClient(ProgressRulesPayload.TYPE, ProgressRulesPayload.STREAM_CODEC, ProgressRulesPayload::handleData);
            registrar.playToServer(SpiritTreeActionPayload.TYPE, SpiritTreeActionPayload.STREAM_CODEC, SpiritTreeActionPayload::handleData);
            // formula research: the minigame starts, what the player did, how it ended
            registrar.playToClient(WaveStartPayload.TYPE, WaveStartPayload.STREAM_CODEC, WaveStartPayload::handleData);
            registrar.playToServer(WaveInputPayload.TYPE, WaveInputPayload.STREAM_CODEC, WaveInputPayload::handleData);
            registrar.playToClient(WaveResultPayload.TYPE, WaveResultPayload.STREAM_CODEC, WaveResultPayload::handleData);
            // Wizards: the rules in force, the Wizard Tree's and the quick wheel's requests, the Reiryoku Scanner
            registrar.playToClient(WizardRulesPayload.TYPE, WizardRulesPayload.STREAM_CODEC, WizardRulesPayload::handleData);
            registrar.playToServer(WizardActionPayload.TYPE, WizardActionPayload.STREAM_CODEC, WizardActionPayload::handleData);
            registrar.playToClient(ScannerPayload.TYPE, ScannerPayload.STREAM_CODEC, ScannerPayload::handleData);
            // the Prototype Workshop's Test and Build buttons
            registrar.playToServer(WorkshopActionPayload.TYPE, WorkshopActionPayload.CODEC, WorkshopActionPayload::handle);
            registrar.playToServer(FoundryActionPayload.TYPE, FoundryActionPayload.CODEC, FoundryActionPayload::handle);
            registrar.playToServer(UplinkActionPayload.TYPE, UplinkActionPayload.CODEC, UplinkActionPayload::handle);
            registrar.playToClient(UplinkScanPayload.TYPE, UplinkScanPayload.STREAM_CODEC, UplinkScanPayload::handleData);
            // DEM Threat: the stars widget
            registrar.playToClient(DemThreatPayload.TYPE, DemThreatPayload.STREAM_CODEC, DemThreatPayload::handleData);
            registrar.playToClient(OpenBunkerKitPayload.TYPE, OpenBunkerKitPayload.STREAM_CODEC, OpenBunkerKitPayload::handleData);
            registrar.playToClient(BunkerDesignsPayload.TYPE, BunkerDesignsPayload.STREAM_CODEC, BunkerDesignsPayload::handleData);
            registrar.playToClient(OpenManualPayload.TYPE, OpenManualPayload.STREAM_CODEC, OpenManualPayload::handleData);      // the Ratatoskr Manual (docs/39)
            registrar.playToClient(OpenSettingsPayload.TYPE, OpenSettingsPayload.STREAM_CODEC, OpenSettingsPayload::handleData);    // the settings screen (docs/40)
            registrar.playToServer(SetSettingPayload.TYPE, SetSettingPayload.STREAM_CODEC, SetSettingPayload::handleData);
            registrar.playToClient(SettingChangedPayload.TYPE, SettingChangedPayload.STREAM_CODEC, SettingChangedPayload::handleData);
            registrar.playToServer(BuildBunkerPayload.TYPE, BuildBunkerPayload.STREAM_CODEC, BuildBunkerPayload::handleData);
            registrar.playToServer(InvertPayload.TYPE, InvertPayload.STREAM_CODEC, InvertPayload::handleData);          // inverting, after the confirm (docs/42)
            registrar.playToServer(SetGenderPayload.TYPE, SetGenderPayload.STREAM_CODEC, SetGenderPayload::handleData);    // your gender and body (docs/43)
            registrar.playToClient(OpenGenderPayload.TYPE, OpenGenderPayload.STREAM_CODEC, OpenGenderPayload::handleData);  // ...and the screen to choose it
            registrar.playToServer(StoryPayload.TYPE, StoryPayload.STREAM_CODEC, StoryPayload::handleData);                // her story (docs/45): the menu's button
            registrar.playToClient(OpenScenePayload.TYPE, OpenScenePayload.STREAM_CODEC, OpenScenePayload::handleData);    // ...a scene of it
            registrar.playToServer(SceneChoicePayload.TYPE, SceneChoicePayload.STREAM_CODEC, SceneChoicePayload::handleData); // ...and your answer
        }
    }
    public static void openDatingMenu(int targetEntityId, int affection, boolean isPlayer, String targetName, String identity, String favoriteItem, boolean sealed, int talkWaitTicks, int giftWaitTicks, int dateState, String dateInfo,
                                      int storyState, String storyInfo, boolean sealOpen) {
        Minecraft.getInstance().setScreen(new DatingMainScreen(targetEntityId, affection, isPlayer, targetName, identity, favoriteItem, sealed, talkWaitTicks, giftWaitTicks, dateState, dateInfo,
                storyState, storyInfo, sealOpen));


    }

    // Helper method to safely open client UIs from the server packets
    public static void openDateScreen(String uuid, String name) {
        Minecraft.getInstance().setScreen(new DateAcceptScreen(uuid, name));
    }
    public static void openPlayerChatReceiveScreen(int shidoId, String shidoName, String message) {
        net.minecraft.client.Minecraft.getInstance().setScreen(new PlayerChatReceiveScreen(shidoId, shidoName, message));
    }

    /**
     * Transform or detransform (the quick wheel's Transform button, and the Transform key if you bound one): the first time,
     * pick your favorite item first.
     */
    public static void transform() {
        net.minecraft.world.entity.player.Player player = Minecraft.getInstance().player;
        if (player == null) return;
        if (WizardProgress.isWizard(player)) {
            // a Wizard doesn't transform: the key opens her CR-Unit's loadout
            PacketDistributor.sendToServer(new WizardActionPayload(WizardProgress.OPEN_LOADOUT, ""));
            return;
        }
        String sealedList = player.getData(DateALiveMod.SEALED_SPIRITS);
        boolean isTransformed = player.getData(DateALiveMod.IS_TRANSFORMED);
        String spiritType = player.getData(DateALiveMod.SPIRIT_TYPE);
        String favItem = player.getData(DateALiveMod.FAVORITE_ITEM);
        if (sealedList.isEmpty() && spiritType.equals("none")) {
            // (the server would ignore it anyway)
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("§7Only a spirit can transform."), true);
            return;
        }
        if (!sealedList.isEmpty() || isTransformed || !favItem.equals("none")) {
            PacketDistributor.sendToServer(new TransformPayload());
        } else {
            Minecraft.getInstance().setScreen(new FavoriteItemScreen());
        }
    }

    // Only the quick wheel (R), the two cast keys (V, B) and dodge (Left Alt) have keys of their own. Transform, the Journal,
    // the Astral Dress and the Spirit Tree are on the wheel's hub; their keys are still here, unbound, for anyone who wants one.
    @EventBusSubscriber(modid = DateALiveMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static class KeybindSetup {
        public static final KeyMapping TRANSFORM_KEY = new KeyMapping("key.datealive.transform", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "category.datealive.keys");
        public static final KeyMapping ABILITY_MENU_KEY = new KeyMapping("key.datealive.ability_menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "category.datealive.keys");
        public static final KeyMapping EXECUTE_KEY = new KeyMapping("key.datealive.execute", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.datealive.keys");
        public static final KeyMapping EXECUTE_SLOT_2_KEY = new KeyMapping("key.datealive.execute2", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "category.datealive.keys");
        public static final KeyMapping DODGE_KEY = new KeyMapping("key.datealive.dodge", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "category.datealive.keys");
        public static final KeyMapping JOURNAL_KEY = new KeyMapping("key.datealive.journal", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "category.datealive.keys");
        public static final KeyMapping DRESS_KEY = new KeyMapping("key.datealive.astral_dress", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "category.datealive.keys");
        public static final KeyMapping TREE_KEY = new KeyMapping("key.datealive.spirit_tree", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "category.datealive.keys");

        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent event) {
            event.register(TRANSFORM_KEY);
            event.register(ABILITY_MENU_KEY);
            event.register(EXECUTE_KEY);
            event.register(EXECUTE_SLOT_2_KEY);
            event.register(DODGE_KEY);
            event.register(JOURNAL_KEY);
            event.register(DRESS_KEY);
            event.register(TREE_KEY);
        }
    }

    @EventBusSubscriber(modid = DateALiveMod.MODID, value = Dist.CLIENT)
    public static class KeyInputHandler {
        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            while (KeybindSetup.TREE_KEY.consumeClick()) {
                net.minecraft.world.entity.player.Player p = Minecraft.getInstance().player;
                if (p != null && Minecraft.getInstance().screen == null) {
                    if (WizardProgress.isWizard(p)) WizardTreeScreen.open();
                    else SpiritTreeScreen.open();
                }
            }
            while (KeybindSetup.DRESS_KEY.consumeClick()) {
                if (Minecraft.getInstance().player != null && Minecraft.getInstance().screen == null) {
                    AstralDressScreen.open(Minecraft.getInstance().player.getData(DateALiveMod.SPIRIT_TYPE), false);
                }
            }
            while (KeybindSetup.JOURNAL_KEY.consumeClick()) {
                if (Minecraft.getInstance().player != null && Minecraft.getInstance().screen == null) {
                    PacketDistributor.sendToServer(new OpenJournalPayload());
                }
            }
            while (KeybindSetup.TRANSFORM_KEY.consumeClick()) {
                transform();
            }

            while (KeybindSetup.ABILITY_MENU_KEY.consumeClick()) {
                // the quick wheel opens for everyone: its hub (Transform, Journal, Spirit Tree, Dress) is for anyone, the skills
                // around it for a spirit user (SpiritAbilities decides which, so the server can check it too)
                if (Minecraft.getInstance().player != null && Minecraft.getInstance().screen == null) AbilityWheelScreen.open();
            }
            while (KeybindSetup.DODGE_KEY.consumeClick()) {
                net.minecraft.world.entity.player.Player player = Minecraft.getInstance().player;

                // NEW: Added player.onGround() so you cannot dodge in mid-air!
                if (player != null && player.onGround() && player.getData(DateALiveMod.DODGE_COOLDOWN) <= 0) {

                    float forward = player.zza; // W = 1, S = -1
                    float strafe = player.xxa;  // A = 1, D = -1

                    if (forward == 0 && strafe == 0) {
                        forward = 1.0F; // Default to dashing forward if standing completely still
                    }

                    // NEW: Invert the strafe! (Minecraft treats Left as positive, which breaks standard right-vector math)
                    strafe = -strafe;

                    net.minecraft.world.phys.Vec3 look = player.getLookAngle();
                    net.minecraft.world.phys.Vec3 forwardVec = new net.minecraft.world.phys.Vec3(look.x, 0, look.z).normalize();
                    net.minecraft.world.phys.Vec3 rightVec = forwardVec.yRot((float) (-Math.PI / 2.0));

                    net.minecraft.world.phys.Vec3 dashVec = forwardVec.scale(forward).add(rightVec.scale(strafe)).normalize().scale(1.5).add(0, 0.2, 0);

                    player.setDeltaMovement(dashVec);
                    PacketDistributor.sendToServer(new DodgePayload());

            }
        }

            while (KeybindSetup.EXECUTE_KEY.consumeClick()) {
                net.minecraft.world.entity.player.Player player = Minecraft.getInstance().player;
                if (player != null && (player.getData(DateALiveMod.IS_TRANSFORMED) || !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty()
                        || WizardProgress.isWizard(player))) {
                    PacketDistributor.sendToServer(new ExecuteAbilityPayload(1));
                }
            }

            while (KeybindSetup.EXECUTE_SLOT_2_KEY.consumeClick()) {
                net.minecraft.world.entity.player.Player player = Minecraft.getInstance().player;
                if (player != null && (player.getData(DateALiveMod.IS_TRANSFORMED) || !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty()
                        || WizardProgress.isWizard(player))) {
                    PacketDistributor.sendToServer(new ExecuteAbilityPayload(2));
                }
            }
        }

        @SubscribeEvent
        public static void onMouseScroll(net.neoforged.neoforge.client.event.InputEvent.MouseScrollingEvent event) {
            if (net.minecraft.client.gui.screens.Screen.hasAltDown()) {
                double delta = event.getScrollDeltaY();
                if (delta != 0) {
                    net.minecraft.world.entity.player.Player player = Minecraft.getInstance().player;
                    if (player != null && (player.getData(DateALiveMod.IS_TRANSFORMED) || !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty())) {
                        PacketDistributor.sendToServer(new ChangePowerPayload(delta > 0 ? 1 : -1));
                        event.setCanceled(true);
                    }
                }
            }
        }
    }
}
