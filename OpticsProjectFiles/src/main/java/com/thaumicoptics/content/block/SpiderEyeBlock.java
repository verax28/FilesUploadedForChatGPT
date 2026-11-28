package com.thaumicoptics.content.block;

import com.mojang.serialization.MapCodec;
import com.thaumicoptics.config.TOConfig;
import com.thaumicoptics.content.blockentity.CameraBlockEntity;
import com.thaumicoptics.registry.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The spider eye: the cheap, early camera. It has no zoom and no tilt — it looks where it was placed —
 * but it sees wider and stranger than silver, and it must be fed with spider eyes.
 */
public class SpiderEyeBlock extends AbstractMirrorPaneBlock {
    public static final MapCodec<SpiderEyeBlock> CODEC = simpleCodec(SpiderEyeBlock::new);

    public SpiderEyeBlock(Properties properties) {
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
        return createTickerHelper(type, ModBlockEntities.CAMERA.get(), (lvl, pos, st, be) -> be.serverTick());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                             Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CameraBlockEntity camera)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.is(Items.SPIDER_EYE)) {
            if (level.isClientSide) {
                return ItemInteractionResult.SUCCESS;
            }
            if (camera.feed(TOConfig.SPIDER_EYE_STOCK.get())) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                level.playSound(null, pos, SoundEvents.SPIDER_HURT, SoundSource.BLOCKS, 0.6F, 1.4F);
                player.displayClientMessage(Component.translatable("message.thaumicoptics.fed", camera.stock()), true);
            } else {
                player.displayClientMessage(Component.translatable("message.thaumicoptics.full"), true);
            }
            camera.sync();
            return ItemInteractionResult.CONSUME;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
