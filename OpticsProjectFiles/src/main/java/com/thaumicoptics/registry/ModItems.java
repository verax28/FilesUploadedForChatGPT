package com.thaumicoptics.registry;

import com.thaumicoptics.ThaumicOptics;
import com.thaumicoptics.content.item.CallHandMirrorItem;
import com.thaumicoptics.content.item.NavigatorTabletItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** All items of the mod. */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ThaumicOptics.MOD_ID);

    public static final DeferredItem<BlockItem> MIRROR_EYE = ITEMS.registerSimpleBlockItem(ModBlocks.MIRROR_EYE);
    public static final DeferredItem<BlockItem> REVELATION_DISPLAY = ITEMS.registerSimpleBlockItem(ModBlocks.REVELATION_DISPLAY);
    public static final DeferredItem<BlockItem> CALL_MIRROR = ITEMS.registerSimpleBlockItem(ModBlocks.CALL_MIRROR);
    public static final DeferredItem<BlockItem> SPIDER_EYE = ITEMS.registerSimpleBlockItem(ModBlocks.SPIDER_EYE);
    public static final DeferredItem<BlockItem> FARSEER_TABLE = ITEMS.registerSimpleBlockItem(ModBlocks.FARSEER_TABLE);

    public static final DeferredItem<CallHandMirrorItem> CALL_HAND_MIRROR = ITEMS.register("call_hand_mirror",
            () -> new CallHandMirrorItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<NavigatorTabletItem> NAVIGATOR_TABLET = ITEMS.register("navigator_tablet",
            () -> new NavigatorTabletItem(new Item.Properties().stacksTo(1)));

    private ModItems() {
    }
}
