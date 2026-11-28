package com.thaumicoptics.content.block;

import com.mojang.serialization.MapCodec;
import com.thaumicoptics.config.TOConfig;
import com.thaumicoptics.content.blockentity.CameraBlockEntity;
import com.thaumicoptics.registry.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The mirror eye: a camera pane. It is attuned with a wand (panorama, tilt, zoom) and introduced to
 * displays by right-clicking the eye while holding one — the canonical "mirrors must meet" gesture.
 */
public class MirrorEyeBlock extends AbstractMirrorPaneBlock {
    public static final MapCodec<MirrorEyeBlock> CODEC = simpleCodec(MirrorEyeBlock::new);

    public MirrorEyeBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends AbstractMirrorPaneBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CameraBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, ModBlockEntities.CAMERA.get(),
                (lvl, pos, st, be) -> be.serverTick());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                             Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CameraBlockEntity camera)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (isWand(stack)) {
            if (!level.isClientSide) {
                if (player.isShiftKeyDown()) {
                    camera.cycleTilt();
                    player.displayClientMessage(Component.translatable("message.thaumicoptics.tilt",
                            (int) camera.tilt()), true);
                } else {
                    camera.cyclePan();
                    player.displayClientMessage(Component.translatable("message.thaumicoptics.pan",
                            (int) camera.pan()), true);
                }
                camera.sync();
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CameraBlockEntity camera)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            camera.cycleZoom(TOConfig.EYE_MAX_ZOOM.get());
            player.displayClientMessage(Component.translatable("message.thaumicoptics.zoom", camera.zoom()), true);
            camera.sync();
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Whether the given pane state is a sight source. */
    public static boolean isCamera(BlockState state) {
        Block block = state.getBlock();
        return block instanceof MirrorEyeBlock || block instanceof SpiderEyeBlock;
    }

    protected static Direction facingOf(BlockState state) {
        return state.getValue(FACING);
    }
}
