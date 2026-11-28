package com.thaumicoptics.content.link;

import com.thaumicoptics.config.TOConfig;
import com.thaumicoptics.content.block.AbstractMirrorPaneBlock;
import com.thaumicoptics.content.blockentity.DisplayBlockEntity;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stitching. There is no "mirror wall" multiblock: neighbouring panes that share a plane, a facing and
 * an owner simply belong to one sheet. Any rectangle works, so 2x2, 4x4, 5x5, 1x8 and the full-height
 * 2x1 mirror are all the same rule.
 */
public final class MirrorPanels {
    public record Panel(BlockPos origin, Direction facing, Direction right, Direction up, int width, int height) {
        public int area() {
            return width * height;
        }

        public boolean isSingle() {
            return width == 1 && height == 1;
        }

        /** A sheet tall enough to walk through, or wide enough not to be a mere slot. */
        public boolean isDoorway() {
            return height >= 2 || area() >= 4;
        }

        public int column(BlockPos pos) {
            return (pos.getX() - origin.getX()) * right.getStepX()
                    + (pos.getY() - origin.getY()) * right.getStepY()
                    + (pos.getZ() - origin.getZ()) * right.getStepZ();
        }

        public int row(BlockPos pos) {
            return (pos.getX() - origin.getX()) * up.getStepX()
                    + (pos.getY() - origin.getY()) * up.getStepY()
                    + (pos.getZ() - origin.getZ()) * up.getStepZ();
        }
    }

    @Nullable
    public static Panel of(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof AbstractMirrorPaneBlock)) {
            return null;
        }
        Direction facing = state.getValue(AbstractMirrorPaneBlock.FACING);
        Direction right = AbstractMirrorPaneBlock.rightOf(facing);
        Direction up = AbstractMirrorPaneBlock.upOf(facing);
        int max = Math.max(1, TOConfig.MAX_PANEL_SIZE.get());

        int left = 0;
        while (left + 1 < max && matches(level, pos.relative(right, -(left + 1)), state, pos)) {
            left++;
        }
        int rightCount = 0;
        while (left + rightCount + 1 < max && matches(level, pos.relative(right, rightCount + 1), state, pos)) {
            rightCount++;
        }
        int width = left + 1 + rightCount;

        int down = 0;
        while (down + 1 < max && rowMatches(level, pos.relative(up, -(down + 1)), right, width, left, state, pos)) {
            down++;
        }
        int upCount = 0;
        while (down + upCount + 1 < max && rowMatches(level, pos.relative(up, upCount + 1), right, width, left, state, pos)) {
            upCount++;
        }
        int height = down + 1 + upCount;

        BlockPos origin = pos.relative(right, -left).relative(up, -down);
        return new Panel(origin, facing, right, up, width, height);
    }

    private static boolean rowMatches(Level level, BlockPos start, Direction right, int width, int left,
                                      BlockState reference, BlockPos referencePos) {
        for (int i = -left; i < width - left; i++) {
            if (!matches(level, start.relative(right, i), reference, referencePos)) {
                return false;
            }
        }
        return true;
    }

    private static boolean matches(Level level, BlockPos pos, BlockState reference, BlockPos referencePos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() != reference.getBlock()
                || state.getValue(AbstractMirrorPaneBlock.FACING) != reference.getValue(AbstractMirrorPaneBlock.FACING)) {
            return false;
        }
        UUID owner = ownerOf(level, pos);
        UUID referenceOwner = ownerOf(level, referencePos);
        return owner == null || referenceOwner == null || owner.equals(referenceOwner);
    }

    @Nullable
    private static UUID ownerOf(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof DisplayBlockEntity display ? display.owner() : null;
    }

    private MirrorPanels() {
    }
}
