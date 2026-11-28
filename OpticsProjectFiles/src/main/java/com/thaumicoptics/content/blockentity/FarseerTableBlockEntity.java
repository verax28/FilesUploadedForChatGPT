package com.thaumicoptics.content.blockentity;

import com.thaumicoptics.compat.ThaumaturgeCompat;
import com.thaumicoptics.config.TOConfig;
import com.thaumicoptics.registry.ModBlockEntities;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The farseer table: a bowl that holds a bird's-eye view of the land. Wider views cost more vis;
 * without vis the picture simply freezes.
 */
public class FarseerTableBlockEntity extends SyncedBlockEntity {
    private int radius = TOConfig.FARSEER_DEFAULT_RADIUS.get();
    private boolean hologram;
    private boolean powered = true;

    /** Connected tables in this staff-room cluster; the left/top-most table is the leader that renders the shared hologram. */
    private final List<BlockPos> bridges = new ArrayList<>();

    public FarseerTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FARSEER_TABLE.get(), pos, state);
    }

    public int radius() {
        return radius;
    }

    public boolean hologram() {
        return hologram;
    }

    public boolean powered() {
        return powered;
    }

    public java.util.List<net.minecraft.core.BlockPos> bridges() {
        return bridges;
    }

    /** Leader table of a connected cluster, or this table if it is the anchor. */
    public net.minecraft.core.BlockPos leader() {
        if (bridges.isEmpty()) {
            return worldPosition;
        }
        return bridges.get(0);
    }

    /**
     * Steps the view one notch wider and returns the new radius. A cluster has one view, so a tap on any
     * of its tables turns the radius of the anchor and hands it to every member.
     */
    public int cycleRadius() {
        FarseerTableBlockEntity owner = leaderTable();
        if (owner != this) {
            return owner.cycleRadius();
        }
        int min = TOConfig.FARSEER_MIN_RADIUS.get();
        int max = TOConfig.FARSEER_MAX_RADIUS.get();
        int step = TOConfig.FARSEER_RADIUS_STEP.get();
        radius += step;
        if (radius > max) {
            radius = min;
        }
        if (hologram && radius > forHologramRange()) {
            hologram = false;
        }
        sync();
        shareViewWithCluster();
        return radius;
    }

    /** Copies the anchor's radius and link list to the rest of the cluster, so all its tables stay in step. */
    private void shareViewWithCluster() {
        if (bridges.isEmpty() || level == null || level.isClientSide) {
            return;
        }
        for (BlockPos p : bridges) {
            if (p.equals(worldPosition)) {
                continue;
            }
            if (level.getBlockEntity(p) instanceof FarseerTableBlockEntity member) {
                member.radius = radius;
                member.hologram = false;
                member.bridges.clear();
                member.bridges.addAll(bridges);
                member.sync();
            }
        }
    }

    public boolean toggleHologram() {
        if (!hologram && radius > forHologramRange()) {
            radius = forHologramRange();
        }
        hologram = !hologram;
        sync();
        return hologram;
    }

    /** Anchor of the shared hologram when this table sits in a cluster. */
    public boolean isAnchor() {
        return !bridges.isEmpty() && leader().equals(worldPosition);
    }

    /** Whether this table is linked to at least one other table. */
    public boolean inCluster() {
        return !bridges.isEmpty();
    }

    /** Tables in this cluster, or 1 for a table on its own. */
    public int clusterSize() {
        return Math.max(1, bridges.size());
    }

    /** The table holding the shared view: the leader of the cluster, or this table when it stands alone. */
    public FarseerTableBlockEntity leaderTable() {
        if (bridges.isEmpty() || leader().equals(worldPosition)) {
            return this;
        }
        if (level != null && level.getBlockEntity(leader()) instanceof FarseerTableBlockEntity anchor) {
            return anchor;
        }
        return this;
    }

    /** Link a neighbour into this cluster: the leader keeps the member list, the newcomer mirrors it. */
    public void joinTable(FarseerTableBlockEntity other) {
        if (other == this || other.blockPos().equals(worldPosition)) {
            return;
        }
        if (bridges.isEmpty()) {
            bridges.add(worldPosition);
        }
        if (!bridges.contains(other.blockPos())) {
            bridges.add(other.blockPos());
        }
        other.bridges.clear();
        other.bridges.addAll(bridges);
        hologram = true;
        radius = Math.min(radius, forHologramRange());
        other.hologram = false;
        other.radius = radius;
        sync();
        other.sync();
    }

    /** Cut this table out of its cluster; whoever is left keeps the rest of the link. */
    public void leaveCluster() {
        if (bridges.isEmpty()) {
            return;
        }
        Level lvl = level;
        for (BlockPos p : new ArrayList<>(bridges)) {
            if (p.equals(worldPosition) || lvl == null) {
                continue;
            }
            if (lvl.getBlockEntity(p) instanceof FarseerTableBlockEntity member) {
                member.bridges.remove(worldPosition);
                if (member.bridges.size() <= 1) {
                    member.bridges.clear();
                    member.hologram = false;
                } else if (member.isAnchor()) {
                    member.hologram = true;
                }
                member.sync();
            }
        }
        bridges.clear();
        hologram = false;
        sync();
    }

    /** Nearest other farseer table within range, used when linking tables by hand. */
    @Nullable
    public static FarseerTableBlockEntity nearestTable(Level lvl, BlockPos pos, int range) {
        FarseerTableBlockEntity best = null;
        double bestDistance = (double) range * range;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-range, -range, -range), pos.offset(range, range, range))) {
            if (p.getX() == pos.getX() && p.getY() == pos.getY() && p.getZ() == pos.getZ()) {
                continue;
            }
            double distance = p.distSqr(pos);
            if (distance <= bestDistance && lvl.getBlockEntity(p) instanceof FarseerTableBlockEntity other) {
                bestDistance = distance;
                best = other;
            }
        }
        return best;
    }

    private int forHologramRange() {
        int base = TOConfig.FARSEER_HOLOGRAM_MAX_RADIUS.get();
        int extra = TOConfig.HOLOGRAM_CLUSTER_EXTRA_RADIUS.get() * Math.max(0, bridges.size());
        return Math.min(TOConfig.FARSEER_MAX_RADIUS.get(), base + extra);
    }

    public Level level() {
        return level;
    }

    public BlockPos blockPos() {
        return worldPosition;
    }

    public void serverTick() {
        if (level == null || level.isClientSide) {
            return;
        }
        if (level.getGameTime() % 20L != 0L) {
            return;
        }
        double cost = TOConfig.FARSEER_VIS_PER_SECOND.get() * (radius / 128.0D);
        boolean ok = ThaumaturgeCompat.drainVis(level, worldPosition, cost);
        if (ok != powered) {
            powered = ok;
            sync();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("radius", radius);
        tag.putBoolean("hologram", hologram);
        tag.putBoolean("powered", powered);
        ListTag bridgeTag = new ListTag();
        for (BlockPos b : bridges) {
            CompoundTag entry = new CompoundTag();
            entry.putLong("x", b.getX());
            entry.putLong("y", b.getY());
            entry.putLong("z", b.getZ());
            bridgeTag.add(entry);
        }
        tag.put("bridges", bridgeTag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        radius = tag.contains("radius") ? tag.getInt("radius") : TOConfig.FARSEER_DEFAULT_RADIUS.get();
        hologram = tag.getBoolean("hologram");
        powered = !tag.contains("powered") || tag.getBoolean("powered");
        bridges.clear();
        if (tag.contains("bridges")) {
            for (Tag t : tag.getList("bridges", Tag.TAG_COMPOUND)) {
                CompoundTag entry = ((CompoundTag) t);
                bridges.add(new BlockPos(entry.getInt("x"), entry.getInt("y"), entry.getInt("z")));
            }
        }
    }
}
