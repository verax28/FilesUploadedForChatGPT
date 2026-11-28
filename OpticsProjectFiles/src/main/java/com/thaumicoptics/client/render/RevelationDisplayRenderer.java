package com.thaumicoptics.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumicoptics.client.vision.ChannelTextures;
import com.thaumicoptics.content.blockentity.DisplayBlockEntity;
import com.thaumicoptics.content.link.MirrorPanels;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Draws the picture on a revelation display, one cell of its stitched sheet at a time. */
public class RevelationDisplayRenderer implements BlockEntityRenderer<DisplayBlockEntity> {
    public RevelationDisplayRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(DisplayBlockEntity display, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int packedLight, int packedOverlay) {
        if (!display.enabled() || !(display.getLevel() instanceof ClientLevel)) {
            return;
        }
        MirrorPanels.Panel panel = display.panel();
        if (panel == null) {
            return;
        }
        ResourceLocation texture;
        int state = display.callState();
        if (state == 1) {
            texture = ChannelTextures.ripple(display.getBlockPos().hashCode());
        } else if (state == 2 && display.callPartner() != null) {
            texture = ChannelTextures.partner(display.callPartner());
        } else {
            DisplayBlockEntity.ChannelView view = display.activeChannel();
            if (view == null) {
                return;
            }
            texture = ChannelTextures.channel(view);
        }
        PanelRenderer.drawFace(pose, buffers, panel, display.getBlockPos(), packedLight, texture);
    }

    @Override
    public boolean shouldRenderOffScreen(DisplayBlockEntity display) {
        return false;
    }

    @Override
    public int getViewDistance() {
        return 64;
    }
}
