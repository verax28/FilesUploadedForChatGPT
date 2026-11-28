package com.thaumicoptics.content.block;

import com.mojang.serialization.MapCodec;
import com.thaumicoptics.registry.ModTags;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A mirror pane: a thin silver plate mounted on any face of a block. Everything optical in the mod
 * (camera eyes, displays, spider eyes, call mirrors) is a pane, which is what lets neighbouring
 * panes stitch into a single sheet.
 */
public abstract class AbstractMirrorPaneBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        double t = 2.0D / 16.0D;
        SHAPES.put(Direction.NORTH, Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, t));
        SHAPES.put(Direction.SOUTH, Shapes.box(0.0D, 0.0D, 1.0D - t, 1.0D, 1.0D, 1.0D));
        SHAPES.put(Direction.WEST, Shapes.box(0.0D, 0.0D, 0.0D, t, 1.0D, 1.0D));
        SHAPES.put(Direction.EAST, Shapes.box(1.0D - t, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D));
        SHAPES.put(Direction.UP, Shapes.box(0.0D, 1.0D - t, 0.0D, 1.0D, 1.0D, 1.0D));
        SHAPES.put(Direction.DOWN, Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, t, 1.0D));
    }

    protected AbstractMirrorPaneBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected abstract MapCodec<? extends AbstractMirrorPaneBlock> codec();

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state, level, pos, context);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getClickedFace();
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction support = state.getValue(FACING).getOpposite();
        BlockPos supportPos = pos.relative(support);
        return level.getBlockState(supportPos).isFaceSturdy(level, supportPos, state.getValue(FACING));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (!canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    /** Right vector of the pane plane. Cross(right, up) always equals the facing normal. */
    public static Direction rightOf(Direction facing) {
        return switch (facing) {
            case UP, DOWN -> Direction.EAST;
            default -> facing.getCounterClockWise();
        };
    }

    /** Up vector of the pane plane. Cross(right, up) always equals the facing normal. */
    public static Direction upOf(Direction facing) {
        return switch (facing) {
            case UP -> Direction.NORTH;
            case DOWN -> Direction.SOUTH;
            default -> Direction.UP;
        };
    }

    protected static boolean isWand(ItemStack stack) {
        return stack.is(ModTags.WANDS);
    }

    /** Called on both sides when a pane needs its neighbours re-checked (stitching). */
    public static void notifyPanelChanged(Level level, BlockPos pos, BlockState state) {
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        level.updateNeighbourForOutputSignal(pos, state.getBlock());
    }
}
