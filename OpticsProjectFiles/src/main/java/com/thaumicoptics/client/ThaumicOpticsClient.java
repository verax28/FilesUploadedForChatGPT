package com.thaumicoptics.client;

import com.thaumicoptics.ThaumicOptics;
import com.thaumicoptics.client.render.FarseerTableRenderer;
import com.thaumicoptics.client.render.RevelationDisplayRenderer;
import com.thaumicoptics.registry.ModBlockEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client-side setup: the two block entity renderers that put sight onto silver. */
@Mod(value = ThaumicOptics.MOD_ID, dist = Dist.CLIENT)
public final class ThaumicOpticsClient {
    public ThaumicOpticsClient(IEventBus modBus) {
        modBus.addListener(ThaumicOpticsClient::registerRenderers);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(FarseerGestures::onClientTick);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.DISPLAY.get(), RevelationDisplayRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.FARSEER_TABLE.get(), FarseerTableRenderer::new);
    }
}
