package com.thaumicoptics.registry;

import com.thaumicoptics.ThaumicOptics;
import com.thaumicoptics.content.block.CallMirrorBlock;
import com.thaumicoptics.content.block.FarseerTableBlock;
import com.thaumicoptics.content.block.MirrorEyeBlock;
import com.thaumicoptics.content.block.RevelationDisplayBlock;
import com.thaumicoptics.content.block.SpiderEyeBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** All blocks of the mod. */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ThaumicOptics.MOD_ID);

    public static final DeferredBlock<MirrorEyeBlock> MIRROR_EYE = BLOCKS.register("mirror_eye",
            () -> new MirrorEyeBlock(pane(MapColor.METAL, SoundType.GLASS)));

    public static final DeferredBlock<RevelationDisplayBlock> REVELATION_DISPLAY =
            BLOCKS.register("revelation_display",
                    () -> new RevelationDisplayBlock(pane(MapColor.STONE, SoundType.GLASS)));

    public static final DeferredBlock<CallMirrorBlock> CALL_MIRROR = BLOCKS.register("call_mirror",
            () -> new CallMirrorBlock(pane(MapColor.METAL, SoundType.GLASS)));

    public static final DeferredBlock<SpiderEyeBlock> SPIDER_EYE = BLOCKS.register("spider_eye",
            () -> new SpiderEyeBlock(pane(MapColor.COLOR_RED, SoundType.SLIME_BLOCK)));

    public static final DeferredBlock<FarseerTableBlock> FARSEER_TABLE = BLOCKS.register("farseer_table",
            () -> new FarseerTableBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    private static BlockBehaviour.Properties pane(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(1.5F, 6.0F)
                .sound(sound)
                .noOcclusion()
                .requiresCorrectToolForDrops();
    }

    private ModBlocks() {
    }
}
