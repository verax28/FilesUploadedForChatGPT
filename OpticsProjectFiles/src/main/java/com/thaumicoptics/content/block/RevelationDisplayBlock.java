package com.thaumicoptics.content.block;

import com.mojang.serialization.MapCodec;
import com.thaumicoptics.config.TOConfig;
import com.thaumicoptics.content.blockentity.CameraBlockEntity;
import com.thaumicoptics.content.blockentity.DisplayBlockEntity;
import com.thaumicoptics.content.link.ChannelKey;
import com.thaumicoptics.content.link.MirrorPanels;
import com.thaumicoptics.content.link.MirrorTransport;
import com.thaumicoptics.registry.ModBlockEntities;
import com.thaumicoptics.registry.ModDataComponents;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The revelation display: the receiving mirror. Right-click cycles its channels; sneak-right-click
 * with a wand switches between one whole picture and a mosaic; a lever silences it.
 */
public class RevelationDisplayBlock extends AbstractMirrorPaneBlock {
    public static final MapCodec<RevelationDisplayBlock> CODEC = simpleCodec(RevelationDisplayBlock::new);

    private final boolean callMirror;

    public RevelationDisplayBlock(Properties properties) {
        this(properties, false);
    }

    public RevelationDisplayBlock(Properties properties, boolean callMirror) {
        super(properties);
        this.callMirror = callMirror;
    }

    public boolean isCallMirror() {
        return callMirror;
    }

    @Override
    protected MapCodec<? extends AbstractMirrorPaneBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        DisplayBlockEntity display = new DisplayBlockEntity(pos, state);
        display.setCallMirror(callMirror);
        return display;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, ModBlockEntities.DISPLAY.get(),
                (lvl, pos, st, be) -> DisplayTicker.serverTick(lvl, pos, st, be));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof DisplayBlockEntity display)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (isWand(stack) && player.isShiftKeyDown()) {
            display.toggleMosaic();
            player.displayClientMessage(Component.translatable(display.mosaic()
                    ? "message.thaumicoptics.mosaic" : "message.thaumicoptics.single"), true);
            return ItemInteractionResult.CONSUME;
        }
        if (MirrorTransport.isLinkingToken(stack)) {
            return MirrorTransport.bindPanel(level, pos, display, player, stack);
        }
        if (stack.has(ModDataComponents.CHANNEL_BINDING.get()) && player.isShiftKeyDown()) {
            ChannelKey key = stack.get(ModDataComponents.CHANNEL_BINDING.get());
            if (key != null && display.addChannel(new DisplayBlockEntity.ChannelView(key))) {
                player.displayClientMessage(Component.translatable("message.thaumicoptics.channel_added"), true);
                return ItemInteractionResult.CONSUME;
            }
            player.displayClientMessage(Component.translatable("message.thaumicoptics.channel_full"), true);
            return ItemInteractionResult.CONSUME;
        }
        if (!stack.isEmpty() && display.pair() != null) {
            return MirrorTransport.sendItem(level, pos, display, player, stack);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof DisplayBlockEntity display)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (display.isCallMirror()) {
            return MirrorTransport.useCallMirror(level, pos, display, player);
        }
        if (display.pair() != null && TOConfig.ALLOW_PASSAGE.get()) {
            return MirrorTransport.pass(level, pos, display, player);
        }
        if (display.channels().isEmpty()) {
            player.displayClientMessage(Component.translatable("message.thaumicoptics.no_channel"), true);
            return InteractionResult.CONSUME;
        }
        display.cycleChannel();
        player.displayClientMessage(Component.translatable("message.thaumicoptics.channel",
                display.active() + 1, display.channels().size()), true);
        return InteractionResult.CONSUME;
    }

    /** Remembers the owner so strangers' displays never stitch into one sheet. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof DisplayBlockEntity display) {
            if (placer instanceof Player player) {
                UUID owner = player.getUUID();
                ChannelKey key = stack.get(ModDataComponents.CHANNEL_BINDING.get());
                if (display.owner() == null) {
                    display.setOwner(owner);
                }
                if (key != null && display.channels().isEmpty()) {
                    display.addChannel(new DisplayBlockEntity.ChannelView(key));
                }
                if (display.isCallMirror() && display.network() == null) {
                    display.setNetwork(UUID.randomUUID());
                }
            }
            display.sync();
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof DisplayBlockEntity display) {
            return display.enabled() ? 15 : 0;
        }
        return 0;
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, net.minecraft.world.level.block.Block neighbor,
                                BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, movedByPiston);
        if (level.getBlockEntity(pos) instanceof DisplayBlockEntity display) {
            boolean powered = level.hasNeighborSignal(pos);
            if (display.enabled() == powered) {
                display.toggleEnabled();
            }
            display.invalidatePanel();
        }
    }

    /** Keeps the sheet recipe and panel cache honest; also drives channel and call refreshes. */
    public static final class DisplayTicker {
        private static void serverTick(Level level, BlockPos pos, BlockState state, DisplayBlockEntity display) {
            display.setCallMirror(((RevelationDisplayBlock) state.getBlock()).isCallMirror());
            if (level.getGameTime() % 20L == 0L) {
                display.refreshChannels();
                if (display.isCallMirror()) {
                    MirrorTransport.tickCall(level, pos, display);
                }
            }
        }
    }

    /** Utility for item placement: the GlobalPos of a panel centre. */
    public static GlobalPos centre(Level level, BlockPos pos) {
        MirrorPanels.Panel panel = MirrorPanels.of(level, pos);
        if (panel == null) {
            return GlobalPos.of(level.dimension(), pos);
        }
        BlockPos origin = panel.origin();
        BlockPos centre = origin
                .relative(panel.right(), (panel.width() - 1) / 2)
                .relative(panel.up(), (panel.height() - 1) / 2);
        return GlobalPos.of(level.dimension(), centre);
    }

    protected static boolean isDisplayItem(ItemStack stack) {
        return stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof RevelationDisplayBlock;
    }
}
