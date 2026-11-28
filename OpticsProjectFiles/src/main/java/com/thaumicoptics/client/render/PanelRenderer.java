package com.thaumicoptics.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.thaumicoptics.content.link.MirrorPanels;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * Draws one block's cell of a stitched sheet. The UV rectangle comes from the block's position inside
 * the panel, which is why 4x4, 5x5, 1x8 and any other rectangle need no special code.
 */
public final class PanelRenderer {
    public static void drawFace(PoseStack pose, MultiBufferSource buffers, MirrorPanels.Panel panel,
                                BlockPos blockPos, int light, ResourceLocation texture) {
        int width = panel.width();
        int height = panel.height();
        int column = panel.column(blockPos);
        int row = panel.row(blockPos);
        float u0 = column / (float) width;
        float u1 = (column + 1) / (float) width;
        float vBottom = 1.0F - (row + 1) / (float) height;
        float vTop = 1.0F - row / (float) height;

        Vec3 normal = Vec3.atLowerCornerOf(panel.facing().getNormal());
        Vec3 right = Vec3.atLowerCornerOf(panel.right().getNormal());
        Vec3 up = Vec3.atLowerCornerOf(panel.up().getNormal());
        Vec3 centre = new Vec3(0.5D, 0.5D, 0.5D).add(normal.scale(0.502D));
        Vec3 halfRight = right.scale(0.5D);
        Vec3 halfUp = up.scale(0.5D);

        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        var matrix = pose.last().pose();
        vertex(consumer, matrix, centre.subtract(halfRight).subtract(halfUp), u0, vBottom, light, normal);
        vertex(consumer, matrix, centre.add(halfRight).subtract(halfUp), u1, vBottom, light, normal);
        vertex(consumer, matrix, centre.add(halfRight).add(halfUp), u1, vTop, light, normal);
        vertex(consumer, matrix, centre.subtract(halfRight).add(halfUp), u0, vTop, light, normal);
    }

    private static void vertex(VertexConsumer consumer, org.joml.Matrix4f matrix, Vec3 at, float u, float v,
                               int light, Vec3 normal) {
        consumer.addVertex(matrix, (float) at.x, (float) at.y, (float) at.z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal((float) normal.x, (float) normal.y, (float) normal.z);
    }

    private PanelRenderer() {
    }
}
