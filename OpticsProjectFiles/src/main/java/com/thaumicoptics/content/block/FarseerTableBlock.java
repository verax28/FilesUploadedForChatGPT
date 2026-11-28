package com.thaumicoptics.content.block;

import com.mojang.serialization.MapCodec;
import com.thaumicoptics.content.blockentity.FarseerTableBlockEntity;
import com.thaumicoptics.registry.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The farseer table: a tactical table whose bowl carries the view from above. */
public class FarseerTableBlock extends BaseEntityBlock {
    public static final MapCodec<FarseerTableBlock> CODEC = simpleCodec(FarseerTableBlock::new);
    private static final VoxelShape SHAPE = Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, 0.875D, 1.0D);

    public FarseerTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FarseerTableBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, ModBlockEntities.FARSEER_TABLE.get(),
                (lvl, pos, st, be) -> be.serverTick());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                             Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FarseerTableBlockEntity table)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!stack.is(com.thaumicoptics.registry.ModTags.WANDS)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            if (com.thaumicoptics.client.FarseerGestures.ctrlHeld()) {
                com.thaumicoptics.client.FarseerGestures.send(pos, com.thaumicoptics.client.FarseerGestures
                        .shiftHeld() ? com.thaumicoptics.network.FarseerGesture.CLUSTER
                        : com.thaumicoptics.network.FarseerGesture.HOLOGRAM);
                return ItemInteractionResult.SUCCESS;
            }
            return stack.is(com.thaumicoptics.registry.ModTags.WANDS) ? ItemInteractionResult.SUCCESS
                    : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!stack.is(com.thaumicoptics.registry.ModTags.WANDS)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        // Sneak-use belongs to Thaumaturge's wand, so the table only keeps the plain tap for the radius:
        // Ctrl gestures (hologram, linking) arrive as a packet, see FarseerGesture.
        // A sneak-click is a gesture click: do not touch the radius and say nothing, or the zoom echo
        // fills the action bar on every gesture.
        if (player.isShiftKeyDown()) {
            return ItemInteractionResult.CONSUME;
        }
        // A tap on the wand turns the view one notch; say how far it now looks, since the bowl alone does not
        // tell 128 from 160.
        int radius = table.cycleRadius();
        player.displayClientMessage(Component.translatable("message.thaumicoptics.radius", radius), true);
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                              BlockHitResult hit) {
        if (level.isClientSide) {
            if (com.thaumicoptics.client.FarseerGestures.ctrlHeld()) {
                com.thaumicoptics.client.FarseerGestures.send(pos, com.thaumicoptics.client.FarseerGestures
                        .shiftHeld() ? com.thaumicoptics.network.FarseerGesture.CLUSTER
                        : com.thaumicoptics.network.FarseerGesture.HOLOGRAM);
            }
            return InteractionResult.SUCCESS;
        }
        // No status line here: Minecraft repeats this handler while the button is held and the action bar
        // would fill with it, hiding the Alt gesture messages. The table speaks only when it changes.
        return InteractionResult.SUCCESS;
    }
}
