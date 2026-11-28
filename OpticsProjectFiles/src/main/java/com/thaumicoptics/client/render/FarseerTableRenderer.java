package com.thaumicoptics.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.thaumicoptics.client.vision.ChannelTextures;
import com.thaumicoptics.content.blockentity.FarseerTableBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import java.util.List;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** Renders the farseer table's bowl texture, and, in hologram mode, the floating pillar of the shared staff-room view. */
public class FarseerTableRenderer implements BlockEntityRenderer<FarseerTableBlockEntity> {
    /**
     * The relief is a grid of little columns: 16 × 16 of them stand on one table, and a cluster spreads the
     * same grid over all of its tables.
     */
    private static final int CELLS = 16;
    /** Height of the relief over a lone table, and of every extra step a linked table adds. */
    private static final float BASE_HEIGHT = 1.0F;
    private static final float LINK_HEIGHT = 0.4F;
    /** The table's own top: the columns stand right on it. */
    private static final float BASE_Y = 0.875F;
    /**
     * How much hologram height one block of land is worth. Everything is drawn at this one scale, so a cottage
     * a few blocks tall barely lifts its cells while a mountain fills the relief.
     */
    private static final float HEIGHT_PER_BLOCK = 0.03F;
    /** Columns never quite vanish, so flat ground still shows the grid. */
    private static final float MIN_HEIGHT = 0.08F;

    public FarseerTableRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(FarseerTableBlockEntity table, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int packedLight, int packedOverlay) {
        drawBowl(table, pose, buffers, packedLight);
        drawHologramPillar(table, pose, buffers);
    }

    private static void drawBowl(FarseerTableBlockEntity table, PoseStack pose, MultiBufferSource buffers, int light) {
        ResourceLocation texture = ChannelTextures.table(table);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        var matrix = pose.last().pose();
        float y = 0.885F;
        float lo = 0.06F;
        float hi = 0.94F;
        vertex(consumer, matrix, lo, y, hi, 0.0F, 1.0F, light);
        vertex(consumer, matrix, hi, y, hi, 1.0F, 1.0F, light);
        vertex(consumer, matrix, hi, y, lo, 1.0F, 0.0F, light);
        vertex(consumer, matrix, lo, y, lo, 0.0F, 0.0F, light);
    }

    /**
     * The shared view as a relief of little columns standing on the cluster's tables. A cluster carries a single
     * relief: every table draws the 16 × 16 slice that stands on itself, so two tables side by side hold a
     * 32 × 16 relief and four in a square a 32 × 32 one, with no seam between the slices. Each linked table adds
     * one step to the relief's height.
     */
    private static final int HOLOGRAM_LIGHT = 0xF000F000 | (15 << 16) | (15 << 8) | 15;

    private static void drawHologramPillar(FarseerTableBlockEntity from, PoseStack pose, MultiBufferSource buffers) {
        FarseerTableBlockEntity anchor = anchorOf(from);
        // A cluster has one hologram switch — the anchor's; every member draws the slice that stands on itself.
        if (anchor == null || !anchor.hologram()) {
            return;
        }
        BlockPos self = from.blockPos();
        List<BlockPos> members = from.inCluster() ? from.bridges() : List.of(self);
        int minX = self.getX();
        int maxX = self.getX();
        int minZ = self.getZ();
        int maxZ = self.getZ();
        for (BlockPos p : members) {
            minX = Math.min(minX, p.getX());
            maxX = Math.max(maxX, p.getX());
            minZ = Math.min(minZ, p.getZ());
            maxZ = Math.max(maxZ, p.getZ());
        }
        int nx = (maxX - minX + 1) * CELLS;
        int nz = (maxZ - minZ + 1) * CELLS;
        int[] heights = ChannelTextures.heights(anchor.blockPos(), anchor.radius(), nx, nz);
        int startX = (self.getX() - minX) * CELLS;
        int startZ = (self.getZ() - minZ) * CELLS;
        ResourceLocation texture = ChannelTextures.table(anchor);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(texture));
        var matrix = pose.last().pose();
        float tallest = BASE_HEIGHT + LINK_HEIGHT * Math.max(0, from.clusterSize() - 1);
        float cell = 1.0F / CELLS;
        float column = cell * 0.9F;
        float bottom = BASE_Y;
        for (int gz = 0; gz < CELLS; gz++) {
            for (int gx = 0; gx < CELLS; gx++) {
                int level = heights[(startZ + gz) * nx + startX + gx];
                if (level <= 0) {
                    continue;
                }
                // The heightmap is in blocks above the lowest cell; one scale for plain and mountain alike.
                float blocks = level - 1;
                float top = bottom + MIN_HEIGHT
                        + Math.min(tallest - MIN_HEIGHT, blocks * HEIGHT_PER_BLOCK);
                float x0 = gx * cell + (cell - column) * 0.5F;
                float z0 = gz * cell + (cell - column) * 0.5F;
                // One sample of the shared picture per column, so the relief carries the map's own colours.
                float u = (startX + gx + 0.5F) / nx;
                float v = (startZ + gz + 0.5F) / nz;
                column(consumer, matrix, x0, z0, x0 + column, z0 + column, bottom, top, u, v);
            }
        }
    }

    /** One little column of the relief: four walls tinted by its cell of the picture, and a brighter lid. */
    private static void column(VertexConsumer consumer, org.joml.Matrix4f matrix,
                               float x0, float z0, float x1, float z1,
                               float bottom, float top, float u, float v) {
        int wall = 200;
        int lid = 240;
        quad(consumer, matrix, x0, bottom, z1, x1, bottom, z1, x1, top, z1, x0, top, z1, u, v, wall);
        quad(consumer, matrix, x1, bottom, z0, x0, bottom, z0, x0, top, z0, x1, top, z0, u, v, wall);
        quad(consumer, matrix, x1, bottom, z1, x1, bottom, z0, x1, top, z0, x1, top, z1, u, v, wall);
        quad(consumer, matrix, x0, bottom, z0, x0, bottom, z1, x0, top, z1, x0, top, z0, u, v, wall);
        quad(consumer, matrix, x0, top, z1, x1, top, z1, x1, top, z0, x0, top, z0, u, v, lid);
    }

    private static void quad(VertexConsumer consumer, org.joml.Matrix4f matrix,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             float u, float v, int alpha) {
        vertex(consumer, matrix, ax, ay, az, u, v, alpha);
        vertex(consumer, matrix, bx, by, bz, u, v, alpha);
        vertex(consumer, matrix, cx, cy, cz, u, v, alpha);
        vertex(consumer, matrix, dx, dy, dz, u, v, alpha);
    }

    private static FarseerTableBlockEntity anchorOf(FarseerTableBlockEntity table) {
        Level level = table.level();
        if (level == null) {
            return null;
        }
        if (table.inCluster()) {
            return table.leaderTable();
        }
        return table;
    }

    private static void vertex(VertexConsumer consumer, org.joml.Matrix4f matrix, float x, float y, float z,
                               float u, float v, int alpha) {
        consumer.addVertex(matrix, x, y, z)
                .setColor(255, 255, 255, alpha)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(HOLOGRAM_LIGHT)
                .setNormal(0.0F, 0.0F, 1.0F);
    }

    private static void vertex(VertexConsumer consumer, org.joml.Matrix4f matrix, float x, float y, float z,
                               float u, float v) {
        consumer.addVertex(matrix, x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(HOLOGRAM_LIGHT)
                .setNormal(0.0F, 1.0F, 0.0F);
    }
}
