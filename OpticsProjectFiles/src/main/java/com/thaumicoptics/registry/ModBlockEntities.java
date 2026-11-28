package com.thaumicoptics.registry;

import com.thaumicoptics.ThaumicOptics;
import com.thaumicoptics.content.blockentity.CameraBlockEntity;
import com.thaumicoptics.content.blockentity.DisplayBlockEntity;
import com.thaumicoptics.content.blockentity.FarseerTableBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Block entity types. */
public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ThaumicOptics.MOD_ID);

    public static final Supplier<BlockEntityType<CameraBlockEntity>> CAMERA =
            BLOCK_ENTITIES.register("camera", ModBlockEntities::cameraType);

    public static final Supplier<BlockEntityType<DisplayBlockEntity>> DISPLAY =
            BLOCK_ENTITIES.register("display", ModBlockEntities::displayType);

    public static final Supplier<BlockEntityType<FarseerTableBlockEntity>> FARSEER_TABLE =
            BLOCK_ENTITIES.register("farseer_table", ModBlockEntities::farseerType);

    private static BlockEntityType<CameraBlockEntity> cameraType() {
        return BlockEntityType.Builder.of(CameraBlockEntity::new,
                ModBlocks.MIRROR_EYE.get(), ModBlocks.SPIDER_EYE.get()).build(null);
    }

    private static BlockEntityType<DisplayBlockEntity> displayType() {
        return BlockEntityType.Builder.of(DisplayBlockEntity::new,
                ModBlocks.REVELATION_DISPLAY.get(), ModBlocks.CALL_MIRROR.get()).build(null);
    }

    private static BlockEntityType<FarseerTableBlockEntity> farseerType() {
        return BlockEntityType.Builder.of(FarseerTableBlockEntity::new,
                ModBlocks.FARSEER_TABLE.get()).build(null);
    }

    private ModBlockEntities() {
    }
}
