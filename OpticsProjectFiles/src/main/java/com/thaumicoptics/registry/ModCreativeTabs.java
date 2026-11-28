package com.thaumicoptics.registry;

import com.thaumicoptics.ThaumicOptics;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

/** One creative tab for the whole optic bench. */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ThaumicOptics.MOD_ID);

    public static final Supplier<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.thaumicoptics"))
            .icon(() -> new ItemStack(ModItems.MIRROR_EYE.get()))
            .displayItems((parameters, output) -> {
                output.accept(ModItems.MIRROR_EYE.get());
                output.accept(ModItems.SPIDER_EYE.get());
                output.accept(ModItems.REVELATION_DISPLAY.get());
                output.accept(ModItems.CALL_MIRROR.get());
                output.accept(ModItems.FARSEER_TABLE.get());
                output.accept(ModItems.CALL_HAND_MIRROR.get());
                output.accept(ModItems.NAVIGATOR_TABLET.get());
            })
            .build());

    private ModCreativeTabs() {
    }
}
