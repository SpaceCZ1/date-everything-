package datealive;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.List;

/**
 * The bunker preview: a see-through ghost of the picked design where it will be built (turned and moved as the picker set it),
 * its protected space outlined in cyan, and every block in the way boxed in red. You can walk through it.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID, value = Dist.CLIENT)
public final class BunkerPreviewRenderer {
    private BunkerPreviewRenderer() {}

    static final float ALPHA = 0.45F;
    private static String planKey = "";
    private static List<Bunker.Placement> plan = List.of();
    private static List<BlockPos> blocked = List.of();
    private static long checkedAt = -100;
    private static int[] zone;

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || !BunkerClient.previewing()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Bunker.Design d = BunkerClient.selected();
        BlockPos a = BunkerClient.anchor;
        String key = d.id() + "|" + a + "|" + BunkerClient.turns + "|" + BunkerClient.ox + "|" + BunkerClient.oy + "|" + BunkerClient.oz;
        if (!key.equals(planKey)) {
            planKey = key;
            plan = Bunker.plan(d, a.getX(), a.getY() + 1, a.getZ(), BunkerClient.turns, BunkerClient.ox, BunkerClient.oy, BunkerClient.oz);
            zone = Bunker.zoneWorld(d, a.getX(), a.getY() + 1, a.getZ(), BunkerClient.turns, BunkerClient.ox, BunkerClient.oy, BunkerClient.oz, 0);
            checkedAt = -100;
        }
        long now = mc.level.getGameTime();
        if (now - checkedAt >= 10) {                              // what's in the way, twice a second
            checkedAt = now;
            List<BlockPos> in = new ArrayList<>();
            for (BunkerService.Blocked b : BunkerService.blocked(mc.level, plan, DateALiveConfig.buildRules())) in.add(b.pos());
            blocked = in;
        }
        PoseStack pose = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        BlockRenderDispatcher blocks = mc.getBlockRenderer();
        MultiBufferSource ghost = new MultiBufferSource() {
            @Override
            public VertexConsumer getBuffer(RenderType rt) {
                return new Ghost(buffers.getBuffer(RenderType.translucent()), ALPHA);
            }
        };
        for (Bunker.Placement p : plan) {
            if (p.state().equals(Bunker.AIR_STATE)) continue;
            BlockState st = BunkerService.parseState(p.state());
            if (st == null) continue;
            pose.pushPose();
            pose.translate(p.x() - cam.x, p.y() - cam.y, p.z() - cam.z);
            blocks.renderSingleBlock(st, pose, ghost, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, RenderType.translucent());
            pose.popPose();
        }
        buffers.endBatch(RenderType.translucent());
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        LevelRenderer.renderLineBox(pose, lines, new AABB(zone[0], zone[1], zone[2], zone[3] + 1, zone[4] + 1, zone[5] + 1), 0.3F, 0.9F, 1.0F, 1.0F);
        for (BlockPos b : blocked) LevelRenderer.renderLineBox(pose, lines, new AABB(b).inflate(0.01), 1.0F, 0.2F, 0.2F, 1.0F);
        pose.popPose();
        buffers.endBatch(RenderType.lines());
    }

    /** A vertex consumer that makes everything see-through. */
    record Ghost(VertexConsumer to, float alpha) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            to.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            to.setColor(r, g, b, Math.round(a * alpha));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            to.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            to.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            to.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            to.setNormal(x, y, z);
            return this;
        }
    }
}
