package datealive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.Map;

public class HanielMagicSystem {

    // FIX: one list for the menus AND for the server check (the server used to accept any text from any player)
    public static final String[] MIMIC_CHOICES = {"sandalphon", "zafkiel", "camael", "zadkiel", "raphael", "gabriel", "metatron", "rasiel", "michael"};
    public static final String[] MORPH_CHOICES = {"minecraft:zombie", "minecraft:skeleton", "minecraft:creeper", "minecraft:villager", "datealive:ast_soldier", "none"};
    public static final String[] MORPH_NAMES = {"Zombie", "Skeleton", "Creeper", "Villager", "AST Soldier", "Human Form (Remove)"};

    // ===============================================================
    // ================== NETWORK PAYLOADS ===========================
    // ===============================================================

    public record OpenHanielMenuPayload(int menuType) implements CustomPacketPayload {
        public static final Type<OpenHanielMenuPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "open_haniel_menu"));
        public static final StreamCodec<FriendlyByteBuf, OpenHanielMenuPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.INT, OpenHanielMenuPayload::menuType, OpenHanielMenuPayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
        public static void handleData(OpenHanielMenuPayload payload, IPayloadContext context) {
            // FIX: only a static call with a plain number, so a dedicated server never has to load the client's Screen classes
            context.enqueueWork(() -> HanielClient.openMenu(payload.menuType()));
        }
    }

    public record HanielActionPayload(int actionType, String selection) implements CustomPacketPayload {
        public static final Type<HanielActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "haniel_action"));
        public static final StreamCodec<FriendlyByteBuf, HanielActionPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.INT, HanielActionPayload::actionType, ByteBufCodecs.STRING_UTF8, HanielActionPayload::selection, HanielActionPayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
        public static void handleData(HanielActionPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                ServerPlayer player = (ServerPlayer) context.player();

                // FIX: the server used to accept any text from any player (any entity as a disguise, any name as a mimic target).
                // Now you need the matching ability, and the choice has to be one the menus really offer.
                if (payload.actionType() != 0 && payload.actionType() != 1) return;
                String neededAbility = payload.actionType() == 0 ? "Kaleidoscope (Mimic)" : "Thousand-Pen (Morph)";
                if (!SpiritAbilities.isSpiritUser(player) || !SpiritAbilities.getAvailableAbilities(player).contains(neededAbility)) return;
                if (!java.util.Arrays.asList(payload.actionType() == 0 ? MIMIC_CHOICES : MORPH_CHOICES).contains(payload.selection())) return;
                AngelEntity.act(player, Angels.Kind.BROOM, "shine");   // her broom's mirror flashes as she copies or changes
                if (payload.actionType() == 0) {
                    player.setData(DateALiveMod.HANIEL_MIMIC_TARGET, payload.selection());
                    player.displayClientMessage(Component.literal("§d[Kaleidoscope] Now mimicking: " + payload.selection().toUpperCase() + " (20% Power)"), true);
                } else if (payload.actionType() == 1) {
                    player.setData(DateALiveMod.MORPH_IDENTITY, payload.selection());

                    if (payload.selection().equals("none")) {
                        player.displayClientMessage(Component.literal("§e[Thousand-Pen] Returned to normal form."), true);
                    } else {
                        player.displayClientMessage(Component.literal("§d[Thousand-Pen] Morphed into: " + payload.selection().toUpperCase() + "!"), true);

                        // === NEW: INSTANTLY DROP AGGRO FROM NEARBY MOBS ===
                        java.util.List<net.minecraft.world.entity.monster.Monster> nearbyMobs = player.level().getEntitiesOfClass(
                                net.minecraft.world.entity.monster.Monster.class,
                                player.getBoundingBox().inflate(32.0D)
                        );
                        for (net.minecraft.world.entity.monster.Monster mob : nearbyMobs) {
                            if (mob.getTarget() == player && !(mob instanceof AstSoldierEntity) && !(mob instanceof SpiritEntity)) {
                                mob.setTarget(null); // Force them to forget they saw you!
                            }
                        }
                    }
                }
            });
        }
    }

// ===============================================================
    // ================== SERVER-SIDE EVENT LOGIC ====================
    // ===============================================================

    @EventBusSubscriber(modid = DateALiveMod.MODID, bus = EventBusSubscriber.Bus.GAME)
    public static class HanielServerEvents {
        @SubscribeEvent
        public static void onTargetChange(LivingChangeTargetEvent event) {
            if (event.getNewAboutToBeSetTarget() instanceof Player player) {
                String morph = player.getData(DateALiveMod.MORPH_IDENTITY);

                // If the player is actively disguised as a mob
                if (!morph.equals("none")) {
                    Entity entity = event.getEntity();

                    // If a hostile mob tries to look at them, and it's NOT an AST Soldier or a Spirit
                    if (entity instanceof Monster &&
                            !(entity instanceof AstSoldierEntity) &&
                            !(entity instanceof SpiritEntity)) {

                        // Cancel the targeting event! They think you are one of them.
                        event.setCanceled(true);
                    }
                }
            }
        }
    }

    // ===============================================================
    // ================== CLIENT-SIDE RENDERING ======================
    // ===============================================================

    @EventBusSubscriber(modid = DateALiveMod.MODID, value = Dist.CLIENT)
    public static class MorphRenderer {
        private static final Map<String, Entity> dummyCache = new HashMap<>();

        // FIX: these disguise entities belong to the world they were created in, so they are forgotten when you leave it
        @SubscribeEvent
        public static void onLogout(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
            dummyCache.clear();
        }

        @SubscribeEvent
        public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
            Player player = event.getEntity();
            String morph = player.getData(DateALiveMod.MORPH_IDENTITY);

            if (!morph.equals("none")) {
                event.setCanceled(true);

                Entity dummy = dummyCache.computeIfAbsent(morph, id -> {
                    EntityType<?> type = EntityType.byString(id).orElse(EntityType.ZOMBIE);
                    return type.create(player.level());
                });

                if (dummy != null) {
                    dummy.setPos(player.getX(), player.getY(), player.getZ());
                    dummy.setYRot(player.getYRot());
                    dummy.setXRot(player.getXRot());
                    dummy.yRotO = player.yRotO;
                    dummy.xRotO = player.xRotO;
                    if (dummy instanceof net.minecraft.world.entity.LivingEntity livingDummy) {
                        livingDummy.yHeadRot = player.yHeadRot;
                        livingDummy.yHeadRotO = player.yHeadRotO;
                        livingDummy.yBodyRot = player.yBodyRot;
                        livingDummy.yBodyRotO = player.yBodyRotO;
                        livingDummy.walkAnimation.update(player.walkAnimation.speed(), 1.0F);
                    }

                    Minecraft.getInstance().getEntityRenderDispatcher().render(
                            dummy, 0, 0, 0, 0, event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight()
                    );
                }
            }
        }
    }

    // ===============================================================
    // ================== GUI SCREENS ================================
    // ===============================================================

    public static class HanielMimicScreen extends Screen {
        private final String[] angels = MIMIC_CHOICES;
        public HanielMimicScreen() { super(Component.literal("Kaleidoscope Mimicry")); }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            this.renderBackground(graphics, mouseX, mouseY, partialTick);
            int centerX = this.width / 2;
            int centerY = this.height / 2;
            graphics.drawCenteredString(this.font, "Kaleidoscope: Select an Angel to Mimic", centerX, centerY - 80, 0xFF55FF);
            graphics.drawCenteredString(this.font, "(Mimicked abilities operate at 20% power)", centerX, centerY - 65, 0xAAAAAA);

            for (int i = 0; i < angels.length; i++) {
                int col = i % 3;
                int row = i / 3;
                int x = centerX - 160 + (col * 110);
                int y = centerY - 40 + (row * 30);
                boolean hovered = mouseX >= x && mouseX <= x + 100 && mouseY >= y && mouseY <= y + 20;
                graphics.fill(x, y, x + 100, y + 20, hovered ? 0xFFAA00AA : 0xFF550055);
                graphics.drawCenteredString(this.font, angels[i].toUpperCase(), x + 50, y + 6, 0xFFFFFF);
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            int centerX = this.width / 2;
            int centerY = this.height / 2;
            for (int i = 0; i < angels.length; i++) {
                int col = i % 3;
                int row = i / 3;
                int x = centerX - 160 + (col * 110);
                int y = centerY - 40 + (row * 30);
                if (mouseX >= x && mouseX <= x + 100 && mouseY >= y && mouseY <= y + 20) {
                    PacketDistributor.sendToServer(new HanielActionPayload(0, angels[i]));
                    this.minecraft.setScreen(null);
                    return true;
                }
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }
    }

    public static class HanielMorphScreen extends Screen {
        private final String[] mobs = MORPH_CHOICES;
        private final String[] names = MORPH_NAMES;
        public HanielMorphScreen() { super(Component.literal("Thousand-Pen Morph")); }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            this.renderBackground(graphics, mouseX, mouseY, partialTick);
            int centerX = this.width / 2;
            int centerY = this.height / 2;
            graphics.drawCenteredString(this.font, "Thousand-Pen Changer: Select Disguise", centerX, centerY - 60, 0xFF55FF);

            for (int i = 0; i < mobs.length; i++) {
                int col = i % 2;
                int row = i / 2;
                int x = centerX - 110 + (col * 120);
                int y = centerY - 30 + (row * 30);
                boolean hovered = mouseX >= x && mouseX <= x + 100 && mouseY >= y && mouseY <= y + 20;
                graphics.fill(x, y, x + 100, y + 20, hovered ? 0xFF00AA00 : 0xFF005500);
                graphics.drawCenteredString(this.font, names[i], x + 50, y + 6, 0xFFFFFF);
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            int centerX = this.width / 2;
            int centerY = this.height / 2;
            for (int i = 0; i < mobs.length; i++) {
                int col = i % 2;
                int row = i / 2;
                int x = centerX - 110 + (col * 120);
                int y = centerY - 30 + (row * 30);
                if (mouseX >= x && mouseX <= x + 100 && mouseY >= y && mouseY <= y + 20) {
                    PacketDistributor.sendToServer(new HanielActionPayload(1, mobs[i]));
                    this.minecraft.setScreen(null);
                    return true;
                }
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }
    }
}