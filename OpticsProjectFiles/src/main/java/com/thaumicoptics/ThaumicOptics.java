package com.thaumicoptics;

import com.thaumicoptics.config.TOConfig;
import com.thaumicoptics.content.link.CallRegistry;
import com.thaumicoptics.registry.ModBlockEntities;
import com.thaumicoptics.registry.ModBlocks;
import com.thaumicoptics.registry.ModCreativeTabs;
import com.thaumicoptics.registry.ModDataComponents;
import com.thaumicoptics.registry.ModItems;
import com.thaumicoptics.registry.ModPayloads;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Thaumic Optics — mirror optics for Thaumaturge.
 *
 * <p>Camera eyes stream their sight into revelation displays, neighbouring displays stitch into a
 * single mirror wall, farseer tables read the land from above and the silver call network links
 * mirrors (and pocket mirrors) into a speaking web.</p>
 */
@Mod(ThaumicOptics.MOD_ID)
public final class ThaumicOptics {
    public static final String MOD_ID = "thaumicoptics";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public ThaumicOptics(IEventBus modBus, ModContainer container) {
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModDataComponents.COMPONENTS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        modBus.addListener(ModPayloads::register);
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.COMMON, TOConfig.SPEC);

        NeoForge.EVENT_BUS.addListener(ThaumicOptics::onLevelTick);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            CallRegistry.get(serverLevel).tick(serverLevel);
        }
    }
}
